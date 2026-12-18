package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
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

/** Estado e historial de un afiliado: morosidad, desafiliación y respaldo (RF-AFI-003 y 004; E2-P3.3). */
@PruebaIntegracion
class EstadosPantallasIT {

    private static final AtomicInteger SESIONES = new AtomicInteger(500);

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AfiliadosServicio afiliados;

    private FichasDePrueba datos;
    private Cookie jefatura;
    private long id;
    private String ruta;

    @BeforeEach
    void preparar() throws Exception {
        datos = new FichasDePrueba(jdbc);
        int anio = LocalDate.now(ValidadorFicha.ZONA).getYear();
        jdbc.update("insert into catalogo.proceso_anual (anio, abierto_en, creado_en) values (?, current_date, now()) "
                + "on conflict (anio) do nothing", anio);
        jdbc.update("insert into catalogo.folio_secuencia (proceso, anio) values (?, ?) on conflict do nothing",
                ProcesoFolio.DESAFILIACION.name(), anio);
        UsuariosDePrueba.comenzarSesion(contexto, null, "Jefatura de Bienestar");
        id = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        // Sin sesión de prueba: cada petición usa la cookie de su perfil
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        jefatura = UsuariosDePrueba.ingresarComo(contexto, mvc, "Jefatura de Bienestar");
        ruta = "/afiliados/" + id + "/estado";
    }

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, perfil);
    }

    private String html(Cookie sesion, String direccion) throws Exception {
        return cuerpo(mvc.perform(get(direccion).cookie(sesion)).andExpect(status().isOk()));
    }

    private static String cuerpo(ResultActions resultado) throws Exception {
        return resultado.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private ResultActions enviar(Cookie sesion, String direccion, Map<String, String> campos) throws Exception {
        MockHttpServletRequestBuilder peticion = post(direccion).cookie(sesion).with(csrf());
        campos.forEach(peticion::param);
        return mvc.perform(peticion);
    }

    private int version() {
        return jdbc.queryForObject("select version from afiliado.afiliado where id = ?", Integer.class, id);
    }

    private static String hoy() {
        return LocalDate.now(ValidadorFicha.ZONA).toString();
    }

    private ResultActions solicitar(Cookie sesion, String fecha, String contenido) throws Exception {
        return mvc.perform(multipart(ruta + "/renuncia")
                .file(new MockMultipartFile("archivo", "renuncia.pdf", "application/pdf",
                        contenido.getBytes(StandardCharsets.US_ASCII)))
                .param("fecha_solicitud", fecha).cookie(sesion).with(csrf()));
    }

    private long desafiliacion() {
        return jdbc.queryForObject("select id from afiliado.desafiliacion where afiliado_id = ? order by id desc limit 1",
                Long.class, id);
    }

    private long acuerdo() {
        int numero = SESIONES.getAndIncrement();
        LocalDate fecha = LocalDate.now(ValidadorFicha.ZONA);
        Long sesion = jdbc.queryForObject("insert into consejo.sesion (anio, numero, fecha, tipo, integrantes, "
                + "asistentes, creado_en) values (?, ?, ?, 'ORDINARIA', 3, 2, now()) returning id", Long.class,
                fecha.getYear(), numero, fecha);
        return jdbc.queryForObject("insert into consejo.acuerdo (sesion_id, numero, materia, texto, creado_en) "
                + "values (?, 1, 'Renuncia', 'Texto inventado.', now()) returning id", Long.class, sesion);
    }

    @Test
    @DisplayName("La ficha ofrece «Estado e historial»; la pantalla muestra estado, habilitación y un historial vacío")
    void abrir() throws Exception {
        assertThat(html(jefatura, "/afiliados/" + id)).contains("Estado e historial");

        assertThat(html(jefatura, ruta)).contains("Vigente", "Habilitado", "Al día", "Todavía no hay cambios",
                "Marcar como moroso", "Registrar la solicitud de renuncia", "Dar de baja por otro motivo");
    }

    @Test
    @DisplayName("RF-AFI-003: la Jefatura marca y quita la morosidad con motivo, y el historial dice quién y por qué")
    void morosidad() throws Exception {
        assertThat(cuerpo(enviar(jefatura, ruta + "/morosidad",
                Map.of("version", String.valueOf(version()), "moroso", "true", "motivo", "")).andExpect(status().isOk())))
                .contains("Debe ingresar el motivo");

        enviar(jefatura, ruta + "/morosidad",
                Map.of("version", String.valueOf(version()), "moroso", "true", "motivo", "Cuota social impaga"))
                .andExpect(flash().attribute("mensaje", "Afiliado marcado como moroso"));
        String moroso = html(jefatura, ruta);
        assertThat(moroso).contains("No habilitado", "Con morosidad", "Quitar morosidad", "Cuota social impaga",
                "Morosidad", "No → Sí");

        enviar(jefatura, ruta + "/morosidad",
                Map.of("version", String.valueOf(version()), "moroso", "false", "motivo", "Regularizó"))
                .andExpect(flash().attribute("mensaje", "Morosidad quitada"));
        assertThat(html(jefatura, ruta)).contains("Habilitado", "Al día", "Regularizó");
    }

    @Test
    @DisplayName("Solo la Jefatura ve y puede usar las acciones de estado; el resto solo mira")
    void soloLaJefaturaCambia() throws Exception {
        for (String perfil : new String[] {"Beneficios", "Finanzas", "Jefe de Finanzas"}) {
            Cookie sesion = ingresar(perfil);
            String pantalla = html(sesion, ruta);
            assertThat(pantalla).as(perfil).contains("Vigente").doesNotContain("Marcar como moroso")
                    .doesNotContain("Dar de baja por otro motivo");
            enviar(sesion, ruta + "/morosidad", Map.of("version", "0", "moroso", "true", "motivo", "x"))
                    .andExpect(status().isForbidden());
            enviar(sesion, ruta + "/baja", Map.of("version", "0", "motivo", "FALLECIMIENTO", "fecha", hoy()))
                    .andExpect(status().isForbidden());
        }
        assertThat(html(ingresar("Beneficios"), ruta)).contains("Registrar la solicitud de renuncia");
        assertThat(html(ingresar("Finanzas"), ruta)).doesNotContain("Registrar la solicitud de renuncia");
    }

    @Test
    @DisplayName("RF-AFI-004: la solicitud de renuncia deja al afiliado vigente y su respaldo se descarga como archivo")
    void solicitudYRespaldo() throws Exception {
        assertThat(cuerpo(solicitar(jefatura, hoy(), "no es un pdf").andExpect(status().isOk())))
                .contains("class=\"alert alert-danger\"");

        solicitar(jefatura, hoy(), "%PDF-1.7\n% inventado\n%%EOF")
                .andExpect(flash().attributeExists("mensaje"));

        String pantalla = html(jefatura, ruta);
        assertThat(pantalla).contains("Pendiente de sesión del Consejo", "Vigente", "Resolución del Consejo")
                .doesNotContain("Registrar la solicitud de renuncia");
        mvc.perform(get(ruta + "/renuncia/" + desafiliacion() + "/respaldo").cookie(jefatura))
                .andExpect(status().isOk()).andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")));
    }

    @Test
    @DisplayName("RN-034: se resuelve con el acuerdo del Consejo; «acepta» deja Renunciado y se ve en el historial")
    void resolverAceptando() throws Exception {
        solicitar(jefatura, hoy(), "%PDF-1.7\n% inventado\n%%EOF");
        long desafiliacion = desafiliacion();
        int version = jdbc.queryForObject("select version from afiliado.desafiliacion where id = ?", Integer.class,
                desafiliacion);
        String direccion = ruta + "/renuncia/" + desafiliacion + "/resolver";

        assertThat(cuerpo(enviar(jefatura, direccion, Map.of("version", String.valueOf(version), "resolucion", "ACEPTA",
                "fecha", hoy())).andExpect(status().isOk()))).contains("La renuncia requiere la resolución del Consejo");
        assertThat(cuerpo(enviar(jefatura, direccion, Map.of("version", String.valueOf(version)))
                .andExpect(status().isOk()))).contains("Debe elegir la resolución del Consejo");

        enviar(jefatura, direccion, Map.of("version", String.valueOf(version), "acuerdo", String.valueOf(acuerdo()),
                "resolucion", "ACEPTA", "fecha", hoy()))
                .andExpect(flash().attribute("mensaje", "Renuncia aceptada: el afiliado quedó Renunciado"));

        assertThat(html(jefatura, ruta)).contains("Renunciado", "No habilitado", "Aceptada", "Acuerdo N.º 1",
                "Vigente → Renunciado", "Renuncia aceptada por el Consejo")
                .doesNotContain("Dar de baja por otro motivo");
    }

    @Test
    @DisplayName("«Rechaza» no cambia al afiliado, y la desafiliación de otro afiliado no se alcanza por esta dirección")
    void resolverRechazando() throws Exception {
        solicitar(jefatura, hoy(), "%PDF-1.7\n% inventado\n%%EOF");
        long desafiliacion = desafiliacion();
        int version = jdbc.queryForObject("select version from afiliado.desafiliacion where id = ?", Integer.class,
                desafiliacion);

        enviar(jefatura, ruta + "/renuncia/" + desafiliacion + "/resolver", Map.of("version", String.valueOf(version),
                "acuerdo", String.valueOf(acuerdo()), "resolucion", "RECHAZA"))
                .andExpect(flash().attribute("mensaje", "Renuncia rechazada: el afiliado sigue vigente"));
        assertThat(html(jefatura, ruta)).contains("Vigente", "Rechazada");

        UsuariosDePrueba.comenzarSesion(contexto, null, "Jefatura de Bienestar");
        long otro = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        mvc.perform(get("/afiliados/" + otro + "/estado/renuncia/" + desafiliacion + "/respaldo").cookie(jefatura))
                .andExpect(status().isNotFound());
        enviar(jefatura, "/afiliados/" + otro + "/estado/renuncia/" + desafiliacion + "/resolver",
                Map.of("version", "0")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Baja por otro motivo: «otro» sin detalle se rechaza; fallecimiento deja Fallecido")
    void baja() throws Exception {
        assertThat(cuerpo(enviar(jefatura, ruta + "/baja", Map.of("version", String.valueOf(version()), "motivo", "OTRO",
                "fecha", hoy())).andExpect(status().isOk()))).contains("Debe detallar el motivo");
        assertThat(cuerpo(enviar(jefatura, ruta + "/baja", Map.of("version", String.valueOf(version()),
                "motivo", "FALLECIMIENTO", "fecha", "ayer")).andExpect(status().isOk())))
                .contains("La fecha no es válida");

        enviar(jefatura, ruta + "/baja", Map.of("version", String.valueOf(version()), "motivo", "FALLECIMIENTO",
                "fecha", hoy())).andExpect(flash().attribute("mensaje", "Baja registrada"));

        assertThat(html(jefatura, ruta)).contains("Fallecido", "No habilitado", "Fallecimiento")
                .doesNotContain("Dar de baja por otro motivo");
    }

    @Test
    @DisplayName("La Coordinación regional ve el estado de su región, sin acciones; fuera de su región no existe")
    void coordinacion() throws Exception {
        enviar(jefatura, ruta + "/morosidad",
                Map.of("version", String.valueOf(version()), "moroso", "true", "motivo", "Cuota impaga"));
        Cookie propia = coordinacion("05");
        assertThat(html(propia, ruta)).contains("Con morosidad", "Cuota impaga")
                .doesNotContain("Quitar morosidad").doesNotContain("Registrar la solicitud de renuncia");
        enviar(propia, ruta + "/morosidad", Map.of("version", "0", "moroso", "false", "motivo", "x"))
                .andExpect(status().isForbidden());

        mvc.perform(get(ruta).cookie(coordinacion("13"))).andExpect(status().isNotFound());
    }

    private Cookie coordinacion(String codigoRegion) throws Exception {
        String login = UsuariosDePrueba.crearLogin(contexto, "Coordinación regional");
        jdbc.update("update acceso.usuario set region_id = ? where login = ?", datos.region(codigoRegion), login);
        return UsuariosDePrueba.ingresar(mvc, login, UsuariosDePrueba.CLAVE);
    }
}
