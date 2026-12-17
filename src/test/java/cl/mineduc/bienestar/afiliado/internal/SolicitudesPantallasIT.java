package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Pantallas de Beneficios para la solicitud de incorporación (RF-AFI-001; E2-P2.3). Solo datos inventados. */
@PruebaIntegracion
class SolicitudesPantallasIT {

    private static final String BASE = "/afiliados/solicitudes";

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private Cookie beneficios;
    private Rut rut;

    @BeforeEach
    void preparar() throws Exception {
        datos = new FichasDePrueba(jdbc);
        int anio = LocalDate.now(ValidadorFicha.ZONA).getYear();
        jdbc.update("insert into catalogo.proceso_anual (anio, abierto_en, creado_en) values (?, current_date, now()) "
                + "on conflict (anio) do nothing", anio);
        jdbc.update("insert into catalogo.folio_secuencia (proceso, anio) values (?, ?) on conflict do nothing",
                ProcesoFolio.SOLICITUD_INCORPORACION.name(), anio);
        beneficios = UsuariosDePrueba.ingresarComo(contexto, mvc, "Beneficios");
        rut = RutsDePrueba.nuevo();
    }

    private Map<String, String> formulario() {
        Map<String, String> campos = new HashMap<>();
        campos.put("nombres", "Ana");
        campos.put("apellido_paterno", "Solicitante");
        campos.put("apellido_materno", "Inventada");
        campos.put("fecha_nacimiento", "1980-03-12");
        campos.put("sexo", "F");
        campos.put("calidad_juridica", "CONTRATA");
        campos.put("institucion_id", String.valueOf(datos.institucion()));
        return campos;
    }

    private String html(Cookie sesion, String ruta) throws Exception {
        return cuerpo(mvc.perform(get(ruta).cookie(sesion)).andExpect(status().isOk()));
    }

    private static String cuerpo(ResultActions resultado) throws Exception {
        return resultado.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private ResultActions enviar(Cookie sesion, String ruta, Map<String, String> campos) throws Exception {
        MockHttpServletRequestBuilder peticion = post(ruta).cookie(sesion).with(csrf());
        campos.forEach(peticion::param);
        return mvc.perform(peticion);
    }

    /** Ingresa una solicitud desde la pantalla y devuelve su dirección. */
    private String ingresar(Map<String, String> campos) throws Exception {
        campos.put("rut", rut.valor());
        return enviar(beneficios, BASE, campos).andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
    }

    private int version(String ruta) {
        return jdbc.queryForObject("select version from afiliado.solicitud_incorporacion where id = ?", Integer.class,
                Long.valueOf(ruta.substring(ruta.lastIndexOf('/') + 1)));
    }

    private ResultActions adjuntar(Cookie sesion, String ruta, int version, Adjunto clase, String contenido)
            throws Exception {
        return mvc.perform(multipart(ruta + "/adjuntos/" + clase.name())
                .file(new MockMultipartFile("archivo", clase.name().toLowerCase() + ".pdf", "application/pdf",
                        contenido.getBytes(StandardCharsets.US_ASCII)))
                .param("version", String.valueOf(version)).cookie(sesion).with(csrf()));
    }

    private void adjuntar(String ruta, Adjunto clase) throws Exception {
        adjuntar(beneficios, ruta, version(ruta), clase, "%PDF-1.7\n% inventado\n%%EOF")
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("mensaje", "Documento adjuntado"));
    }

    @Test
    @DisplayName("El menú y la lista ofrecen las solicitudes, y «Nueva solicitud» solo a quien puede crear")
    void menuYLista() throws Exception {
        assertThat(html(beneficios, "/")).contains("href=\"" + BASE + "\"");
        assertThat(html(beneficios, BASE)).contains("Nueva solicitud");

        Cookie finanzas = UsuariosDePrueba.ingresarComo(contexto, mvc, "Finanzas");
        assertThat(html(finanzas, BASE)).doesNotContain("Nueva solicitud");
        mvc.perform(get(BASE + "/nueva").cookie(finanzas)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("S-5: la Coordinación regional no ve la entrada del menú, la lista ni una solicitud")
    void coordinacion() throws Exception {
        String ruta = ingresar(formulario());
        String login = UsuariosDePrueba.crearLogin(contexto, "Coordinación regional");
        jdbc.update("update acceso.usuario set region_id = ? where login = ?", datos.region("05"), login);
        Cookie coordinacion = UsuariosDePrueba.ingresar(mvc, login, UsuariosDePrueba.CLAVE);

        assertThat(html(coordinacion, "/afiliados")).doesNotContain("Solicitudes de incorporación");
        mvc.perform(get(BASE).cookie(coordinacion)).andExpect(status().isNotFound());
        mvc.perform(get(ruta).cookie(coordinacion)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("El ingreso pide primero el RUT y después muestra el formulario")
    void primerPaso() throws Exception {
        assertThat(html(beneficios, BASE + "/nueva")).contains("Escriba el RUT");
        assertThat(cuerpo(enviar(beneficios, BASE + "/nueva", Map.of("rut", "123")).andExpect(status().isOk())))
                .contains("El RUT no es válido");
        assertThat(cuerpo(enviar(beneficios, BASE + "/nueva", Map.of("rut", rut.valor())).andExpect(status().isOk())))
                .contains("Ingresar solicitud", rut.formateado());
    }

    @Test
    @DisplayName("S-4: con una solicitud abierta, se avisa en el paso del RUT, antes de llenar nada")
    void yaTieneUna() throws Exception {
        ingresar(formulario());

        assertThat(cuerpo(enviar(beneficios, BASE + "/nueva", Map.of("rut", rut.valor())).andExpect(status().isOk())))
                .contains(SolicitudesServicio.YA_ABIERTA).doesNotContain("Ingresar solicitud");
    }

    @Test
    @DisplayName("Sin nombres no se guarda, y lo escrito se conserva")
    void sinNombres() throws Exception {
        Map<String, String> campos = formulario();
        campos.remove("nombres");
        campos.put("rut", rut.valor());

        assertThat(cuerpo(enviar(beneficios, BASE, campos).andExpect(status().isOk())))
                .contains("Debe ingresar los nombres", "value=\"Solicitante\"");
    }

    @Test
    @DisplayName("Con un RUT alterado en el envío, vuelve al paso del RUT")
    void rutAlterado() throws Exception {
        Map<String, String> campos = formulario();
        campos.put("rut", "no es un rut");

        assertThat(cuerpo(enviar(beneficios, BASE, campos).andExpect(status().isOk()))).contains("Escriba el RUT");
    }

    @Test
    @DisplayName("Se corrige mientras está en preparación; una fecha ilegible se avisa")
    void corregir() throws Exception {
        String ruta = ingresar(formulario());
        Map<String, String> campos = formulario();
        campos.put("version", String.valueOf(version(ruta)));
        campos.put("apellido_materno", "Corregida");

        enviar(beneficios, ruta, campos).andExpect(flash().attribute("mensaje", "Solicitud guardada"));
        assertThat(html(beneficios, ruta)).contains("value=\"Corregida\"");

        campos.put("version", String.valueOf(version(ruta)));
        campos.put("fecha_nacimiento", "ayer");
        assertThat(cuerpo(enviar(beneficios, ruta, campos).andExpect(status().isOk()))).contains("La fecha no es válida");
    }

    @Test
    @DisplayName("D-E2-P2-2: sin documentos no se envía, y la pantalla dice cuáles faltan")
    void enviarSinAdjuntos() throws Exception {
        String ruta = ingresar(formulario());

        assertThat(cuerpo(enviar(beneficios, ruta + "/enviar", Map.of("version", "0")).andExpect(status().isOk())))
                .contains("Falta adjuntar: Formulario firmado, Última liquidación de sueldo, Designación de beneficiario");
    }

    @Test
    @DisplayName("Un antecedente inválido detiene el envío y se muestra")
    void enviarConCorreoMalo() throws Exception {
        Map<String, String> campos = formulario();
        campos.put("correo_personal", "sin-arroba");
        String ruta = ingresar(campos);
        for (Adjunto clase : Adjunto.values()) {
            adjuntar(ruta, clase);
        }

        assertThat(cuerpo(enviar(beneficios, ruta + "/enviar", Map.of("version", String.valueOf(version(ruta))))
                .andExpect(status().isOk()))).contains("El correo personal no es válido");
    }

    @Test
    @DisplayName("Con los datos y los tres documentos se envía, y la pantalla queda en solo lectura")
    void enviarCompleta() throws Exception {
        String ruta = ingresar(formulario());
        adjuntar(ruta, Adjunto.FORMULARIO_AFILIACION);
        adjuntar(ruta, Adjunto.LIQUIDACION_SUELDO);
        adjuntar(ruta, Adjunto.DESIGNACION_BENEFICIARIO);
        assertThat(html(beneficios, ruta)).contains("formulario_afiliacion.pdf", "Reemplazar", "Enviar a la Jefatura");

        enviar(beneficios, ruta + "/enviar", Map.of("version", String.valueOf(version(ruta))))
                .andExpect(flash().attribute("mensaje", "Solicitud enviada a la Jefatura"));

        assertThat(html(beneficios, ruta)).contains("En revisión", "Descargar")
                .doesNotContain("Guardar datos", "Reemplazar", "Enviar a la Jefatura");
    }

    @Test
    @DisplayName("Un documento se puede quitar; un archivo que no es PDF, JPEG ni PNG se rechaza con su mensaje")
    void quitarYRechazar() throws Exception {
        String ruta = ingresar(formulario());
        adjuntar(ruta, Adjunto.REX_CARGAS);

        enviar(beneficios, ruta + "/adjuntos/REX_CARGAS/quitar", Map.of("version", String.valueOf(version(ruta))))
                .andExpect(flash().attribute("mensaje", "Documento quitado"));
        assertThat(html(beneficios, ruta)).doesNotContain("rex_cargas.pdf");

        adjuntar(beneficios, ruta, version(ruta), Adjunto.REX_CARGAS, "esto no es un pdf")
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("errorAdjunto"));
        enviar(beneficios, ruta + "/adjuntos/REX_CARGAS/quitar", Map.of("version", "999"))
                .andExpect(flash().attribute("errorAdjunto", SolicitudesServicio.CAMBIADA));
    }

    @Test
    @DisplayName("Quien solo consulta ve la solicitud en solo lectura y no puede cambiarla por ninguna vía")
    void soloConsulta() throws Exception {
        String ruta = ingresar(formulario());
        Cookie finanzas = UsuariosDePrueba.ingresarComo(contexto, mvc, "Finanzas");

        assertThat(html(finanzas, ruta)).contains("En preparación")
                .doesNotContain("Guardar datos", "Adjuntar", "Enviar a la Jefatura");
        Map<String, String> correccion = formulario();
        correccion.put("version", "0");
        enviar(finanzas, ruta, correccion).andExpect(status().isForbidden());
        enviar(finanzas, ruta + "/enviar", Map.of("version", "0")).andExpect(status().isForbidden());
        adjuntar(finanzas, ruta, 0, Adjunto.REX_CARGAS, "%PDF-1.7\n%%EOF").andExpect(status().isForbidden());
        enviar(finanzas, ruta + "/adjuntos/REX_CARGAS/quitar", Map.of("version", "0")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Sin token CSRF no se ingresa nada")
    void sinCsrf() throws Exception {
        MockHttpServletRequestBuilder peticion = post(BASE).cookie(beneficios).param("rut", rut.valor());
        formulario().forEach(peticion::param);
        mvc.perform(peticion);

        assertThat(jdbc.queryForObject("select count(*) from afiliado.solicitud_incorporacion where rut = ?",
                Integer.class, rut.valor())).isZero();
    }

    @Test
    @DisplayName("La lista se filtra por estado, por RUT y por nombre sin tildes, por POST")
    void buscar() throws Exception {
        String apellido = "Ñúñez" + System.nanoTime();
        Map<String, String> campos = formulario();
        campos.put("apellido_paterno", apellido);
        ingresar(campos);
        String sinTildes = apellido.replace("Ñúñez", "nunez");

        assertThat(cuerpo(enviar(beneficios, BASE + "/buscar", Map.of("texto", sinTildes)).andExpect(status().isOk())))
                .contains(rut.formateado(), "0 de 3", "de 1");
        assertThat(cuerpo(enviar(beneficios, BASE + "/buscar", Map.of("texto", rut.formateado()))
                .andExpect(status().isOk()))).contains(apellido);
        assertThat(cuerpo(enviar(beneficios, BASE + "/buscar", Map.of("texto", sinTildes, "estado", "APROBADA"))
                .andExpect(status().isOk()))).contains("No hay resultados para los filtros");
        assertThat(cuerpo(enviar(beneficios, BASE + "/buscar", Map.of("texto", "%_")).andExpect(status().isOk())))
                .contains("No hay resultados para los filtros");
    }
}
