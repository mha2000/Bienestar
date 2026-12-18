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

    /** Ingresa una solicitud completa y la envía, como Beneficios. */
    private String enRevision(Map<String, String> campos) throws Exception {
        String ruta = ingresar(campos);
        adjuntar(ruta, Adjunto.FORMULARIO_AFILIACION);
        adjuntar(ruta, Adjunto.LIQUIDACION_SUELDO);
        adjuntar(ruta, Adjunto.DESIGNACION_BENEFICIARIO);
        enviar(beneficios, ruta + "/enviar", conVersion(ruta)).andExpect(status().is3xxRedirection());
        return ruta;
    }

    private Map<String, String> conVersion(String ruta, String... pares) {
        Map<String, String> campos = new HashMap<>();
        campos.put("version", String.valueOf(version(ruta)));
        for (int i = 0; i < pares.length; i += 2) {
            campos.put(pares[i], pares[i + 1]);
        }
        return campos;
    }

    private String aprobada(Map<String, String> campos) throws Exception {
        String ruta = enRevision(campos);
        enviar(jefatura(), ruta + "/aprobar", conVersion(ruta))
                .andExpect(flash().attribute("mensaje", "Solicitud aprobada"));
        return ruta;
    }

    private Cookie jefatura() throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, "Jefatura de Bienestar");
    }

    private static String hoy() {
        return LocalDate.now(ValidadorFicha.ZONA).toString();
    }

    @Test
    @DisplayName("S-3: aprobar, devolver y rechazar se ofrece solo a la Jefatura, y solo ella puede")
    void soloLaJefaturaResuelve() throws Exception {
        String ruta = enRevision(formulario());

        assertThat(html(jefatura(), ruta)).contains("Resolver la solicitud", "Aprobar", "Devolver", "Rechazar");
        assertThat(html(beneficios, ruta)).doesNotContain("Resolver la solicitud");
        for (String accion : new String[] {"/aprobar", "/devolver", "/rechazar"}) {
            enviar(beneficios, ruta + accion, conVersion(ruta, "motivo", "Motivo")).andExpect(status().isForbidden());
        }
        Cookie jefeFinanzas = UsuariosDePrueba.ingresarComo(contexto, mvc, "Jefe de Finanzas");
        for (String accion : new String[] {"/aprobar", "/devolver", "/rechazar"}) {
            enviar(jefeFinanzas, ruta + accion, conVersion(ruta, "motivo", "Motivo")).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("S-2: a quien ingresó la solicitud no se le ofrece aprobarla, y si lo intenta se le explica")
    void propia() throws Exception {
        Cookie jefatura = jefatura();
        beneficios = jefatura;
        String ruta = enRevision(formulario());

        assertThat(html(jefatura, ruta)).contains("la debe aprobar otra persona").doesNotContain(ruta + "/aprobar");
        assertThat(cuerpo(enviar(jefatura, ruta + "/aprobar", conVersion(ruta)).andExpect(status().isOk())))
                .contains("No puede aprobar una solicitud que usted ingresó o envió");
    }

    @Test
    @DisplayName("S-1: se devuelve con un motivo, que Beneficios ve al abrirla")
    void devolver() throws Exception {
        String ruta = enRevision(formulario());
        Cookie jefatura = jefatura();

        assertThat(cuerpo(enviar(jefatura, ruta + "/devolver", conVersion(ruta)).andExpect(status().isOk())))
                .contains("Debe ingresar el motivo");
        enviar(jefatura, ruta + "/devolver", conVersion(ruta, "motivo", "La liquidación no se lee"))
                .andExpect(flash().attribute("mensaje", "Solicitud devuelta para corregir"));

        assertThat(html(beneficios, ruta)).contains("La Jefatura devolvió esta solicitud", "La liquidación no se lee");
    }

    @Test
    @DisplayName("Se rechaza con un motivo, que queda a la vista")
    void rechazar() throws Exception {
        String ruta = enRevision(formulario());
        Cookie jefatura = jefatura();

        assertThat(cuerpo(enviar(jefatura, ruta + "/rechazar", conVersion(ruta)).andExpect(status().isOk())))
                .contains("Debe ingresar el motivo");
        enviar(jefatura, ruta + "/rechazar", conVersion(ruta, "motivo", "No es funcionaria"))
                .andExpect(flash().attribute("mensaje", "Solicitud rechazada"));

        assertThat(html(beneficios, ruta)).contains("Rechazada", "Motivo del rechazo", "No es funcionaria");
    }

    @Test
    @DisplayName("Un antecedente que dejó de ser válido detiene la aprobación y se muestra")
    void aprobarConAntecedenteMalo() throws Exception {
        String ruta = enRevision(formulario());
        jdbc.update("update afiliado.solicitud_incorporacion set datos = jsonb_set(datos, "
                + "'{antecedentes,correoPersonal}', '\"sin-arroba\"') where rut = ?", rut.valor());

        assertThat(cuerpo(enviar(jefatura(), ruta + "/aprobar", conVersion(ruta)).andExpect(status().isOk())))
                .contains("El correo personal no es válido");
    }

    @Test
    @DisplayName("RN-050, D-E2-P2-3: Beneficios registra la afiliación y nace la ficha, con la fecha de la aprobación")
    void registrar() throws Exception {
        String ruta = aprobada(formulario());
        assertThat(html(beneficios, ruta)).contains("Registrar la afiliación");

        enviar(beneficios, ruta + "/registrar", conVersion(ruta, "fecha_primer_descuento", hoy()))
                .andExpect(flash().attribute("mensaje", "Afiliación registrada"));

        assertThat(html(beneficios, ruta)).contains("Afiliación registrada", "Ver la ficha");
        Map<String, Object> ficha = jdbc.queryForMap("select estado_afiliacion, situacion_laboral, fecha_afiliacion "
                + "from afiliado.afiliado where rut = ?", rut.valor());
        assertThat(ficha).containsEntry("estado_afiliacion", "VIGENTE").containsEntry("situacion_laboral", "ACTIVO");
        assertThat(ficha.get("fecha_afiliacion")).hasToString(hoy());
    }

    @Test
    @DisplayName("No se registra lo que no está aprobado, ni sin fecha del primer descuento o con una anterior")
    void registrarProhibido() throws Exception {
        String ruta = enRevision(formulario());
        assertThat(cuerpo(enviar(beneficios, ruta + "/registrar", conVersion(ruta, "fecha_primer_descuento", hoy()))
                .andExpect(status().isOk()))).contains("Solo se registra la afiliación de una solicitud aprobada");

        enviar(jefatura(), ruta + "/aprobar", conVersion(ruta));
        assertThat(cuerpo(enviar(beneficios, ruta + "/registrar", conVersion(ruta)).andExpect(status().isOk())))
                .contains("Debe ingresar la fecha del primer descuento");
        assertThat(cuerpo(enviar(beneficios, ruta + "/registrar", conVersion(ruta, "fecha_primer_descuento", "ayer"))
                .andExpect(status().isOk()))).contains("La fecha no es válida");
        assertThat(cuerpo(enviar(beneficios, ruta + "/registrar", conVersion(ruta, "fecha_primer_descuento", "2000-01-01"))
                .andExpect(status().isOk()))).contains("El primer descuento no puede ser anterior a la aprobación");
        assertThat(cuerpo(enviar(beneficios, ruta + "/registrar", Map.of("version", "999", "fecha_primer_descuento", hoy()))
                .andExpect(status().isOk()))).contains(SolicitudesServicio.CAMBIADA);

        Cookie finanzas = UsuariosDePrueba.ingresarComo(contexto, mvc, "Finanzas");
        enviar(finanzas, ruta + "/registrar", conVersion(ruta, "fecha_primer_descuento", hoy()))
                .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("select count(*) from afiliado.afiliado where rut = ?", Integer.class,
                rut.valor())).isZero();
    }

    @Test
    @DisplayName("Con una persona que ya estaba, lo que la solicitud trae en blanco no borra lo que tenía")
    void registrarPersonaExistente() throws Exception {
        long persona = jdbc.queryForObject("insert into persona.persona (rut, nombres, apellido_paterno, "
                + "apellido_materno, correo_institucional, correo_personal, creado_en) values (?, 'Ana', 'Anterior', "
                + "'Conservada', 'anterior@ejemplo.cl', 'personal@ejemplo.cl', now()) returning id", Long.class,
                rut.valor());
        jdbc.update("insert into persona.direccion (persona_id, tipo, calle, telefono, creado_en) "
                + "values (?, 'PARTICULAR', 'Calle Antigua 1', '900000001', now())", persona);
        jdbc.update("insert into persona.contacto (persona_id, nombre, creado_en) values (?, 'Contacto Inventado', now())",
                persona);
        Map<String, String> campos = formulario();
        campos.remove("apellido_materno");
        campos.put("particular_telefono", "900000002");

        String ruta = aprobada(campos);
        enviar(beneficios, ruta + "/registrar", conVersion(ruta, "fecha_primer_descuento", hoy()))
                .andExpect(flash().attribute("mensaje", "Afiliación registrada"));

        assertThat(jdbc.queryForMap("select apellido_paterno, apellido_materno, correo_institucional, correo_personal "
                + "from persona.persona where id = ?", persona))
                .containsEntry("apellido_paterno", "Solicitante").containsEntry("apellido_materno", "Conservada")
                .containsEntry("correo_institucional", "anterior@ejemplo.cl")
                .containsEntry("correo_personal", "personal@ejemplo.cl");
        assertThat(jdbc.queryForMap("select calle, telefono from persona.direccion where persona_id = ? "
                + "and tipo = 'PARTICULAR' and eliminado_en is null", persona))
                .containsEntry("calle", "Calle Antigua 1").containsEntry("telefono", "900000002");
        assertThat(jdbc.queryForObject("select count(*) from persona.contacto where persona_id = ? "
                + "and eliminado_en is null", Integer.class, persona)).isOne();
    }

    @Test
    @DisplayName("Si la persona quedó afiliada por otra vía después de la aprobación, no se registra dos veces")
    void registrarYaAfiliada() throws Exception {
        String ruta = aprobada(formulario());
        long persona = jdbc.queryForObject("insert into persona.persona (rut, nombres, creado_en) "
                + "values (?, 'Ana', now()) returning id", Long.class, rut.valor());
        jdbc.update("insert into afiliado.afiliado (persona_id, rut, nombres, estado_afiliacion, creado_en) "
                + "values (?, ?, 'Ana', 'VIGENTE', now())", persona, rut.valor());

        assertThat(cuerpo(enviar(beneficios, ruta + "/registrar", conVersion(ruta, "fecha_primer_descuento", hoy()))
                .andExpect(status().isOk()))).contains(AfiliadosServicio.YA_VIGENTE);
    }

    @Test
    @DisplayName("Si un dato dejó de ser válido después de la aprobación, el registro lo dice y no crea nada")
    void registrarConAntecedenteMalo() throws Exception {
        String ruta = aprobada(formulario());
        jdbc.update("update afiliado.solicitud_incorporacion set datos = jsonb_set(datos, "
                + "'{antecedentes,correoPersonal}', '\"sin-arroba\"') where rut = ?", rut.valor());

        assertThat(cuerpo(enviar(beneficios, ruta + "/registrar", conVersion(ruta, "fecha_primer_descuento", hoy()))
                .andExpect(status().isOk()))).contains("El correo personal no es válido");
        assertThat(jdbc.queryForObject("select count(*) from persona.persona where rut = ?", Integer.class,
                rut.valor())).isZero();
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
