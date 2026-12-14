package cl.mineduc.bienestar.consejo.internal;

import static cl.mineduc.bienestar.consejo.internal.SesionesDePrueba.anioNuevo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.consejo.EnlaceAcuerdo;
import cl.mineduc.bienestar.consejo.EnlacesDePrueba;
import cl.mineduc.bienestar.documento.internal.ArchivosDePrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@PruebaIntegracion
class ConsejoPantallasIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    SesionesServicio sesiones;

    @Autowired
    AcuerdosServicio acuerdos;

    @Autowired
    EnlacesDePrueba enlacesDePrueba;

    @Autowired
    JdbcTemplate jdbc;

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, perfil);
    }

    private String html(Cookie sesion, String ruta) throws Exception {
        return mvc.perform(get(ruta).cookie(sesion)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
    }

    /** Sesión con cinco integrantes, de los que asisten los primeros {@code asistentes}. */
    private static MockHttpServletRequestBuilder sesion(String ruta, Cookie cookie, int anio, int asistentes) {
        return sesion(ruta, cookie, anio + "-04-15", "ORDINARIA", asistentes);
    }

    private static MockHttpServletRequestBuilder sesion(String ruta, Cookie cookie, String fecha, String tipo,
            int asistentes) {
        MockHttpServletRequestBuilder solicitud = post(ruta).cookie(cookie).with(csrf())
                .param("fecha", fecha).param("numero", "").param("tipo", tipo);
        for (int i = 0; i < 5; i++) {
            solicitud.param("integrantes[" + i + "].nombre", "Integrante Inventado " + (i + 1))
                    .param("integrantes[" + i + "].representacion", "Representación " + (i + 1));
            if (i < asistentes) {
                solicitud.param("integrantes[" + i + "].asistio", "si");
            }
        }
        return solicitud.param("integrantes[5].nombre", "").param("integrantes[5].representacion", "");
    }

    private long idDe(String redireccion) {
        return Long.parseLong(redireccion.substring(redireccion.lastIndexOf('/') + 1));
    }

    @Test
    @DisplayName("P-03, RF-ACC-001: el menú muestra Consejo a ADM, JBI, BNF y FIN; el Jefe de Finanzas no entra (403)")
    void menuYAcceso() throws Exception {
        for (String perfil : new String[] {"Administrador", "Jefatura de Bienestar", "Beneficios", "Finanzas"}) {
            assertThat(html(ingresar(perfil), "/")).as(perfil).contains("href=\"/consejo/sesiones\"");
        }
        Cookie jefeFinanzas = ingresar("Jefe de Finanzas");
        assertThat(html(jefeFinanzas, "/")).doesNotContain("href=\"/consejo/sesiones\"");
        mvc.perform(get("/consejo/sesiones").cookie(jefeFinanzas)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RF-CSJ-001, S-4: Beneficios crea la sesión y sus acuerdos, pero no la modifica ni adjunta el acta")
    void beneficiosCrea() throws Exception {
        Cookie beneficios = ingresar("Beneficios");
        int anio = anioNuevo();
        assertThat(html(beneficios, "/consejo/sesiones")).contains("Nueva sesión").doesNotContain("Exportar");
        assertThat(html(beneficios, "/consejo/sesiones/nueva")).contains("Nueva sesión", "integrantes[0].nombre");

        String destino = mvc.perform(sesion("/consejo/sesiones", beneficios, anio, 3))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("mensaje", "Sesión guardada"))
                .andReturn().getResponse().getRedirectedUrl();
        long id = idDe(destino);
        String ficha = html(beneficios, destino);
        assertThat(ficha).contains("Sesión N.º 1 de " + anio, "Integrante Inventado 5", "3 de 5", "Con quórum",
                "Puede ver esta sesión, pero no modificarla", "Nuevo acuerdo").doesNotContain("Adjuntar acta");

        mvc.perform(sesion("/consejo/sesiones/" + id, beneficios, anio, 4)).andExpect(status().isForbidden());
        mvc.perform(multipart("/consejo/sesiones/" + id + "/acta")
                        .file(new MockMultipartFile("archivo", "acta.pdf", "application/pdf", ArchivosDePrueba.pdf("Acta")))
                        .cookie(beneficios).with(csrf()))
                .andExpect(status().isForbidden());

        assertThat(html(beneficios, "/consejo/sesiones/" + id + "/acuerdos/nuevo")).contains("Nuevo acuerdo",
                "value=\"1\"");
        String acuerdo = mvc.perform(post("/consejo/sesiones/" + id + "/acuerdos").cookie(beneficios).with(csrf())
                        .param("numero", "").param("materia", "Parámetros").param("texto", "Se fija el aporte."))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertThat(html(beneficios, acuerdo)).contains("Acuerdo N.º 1", "Se fija el aporte.", "Sin enlaces registrados",
                "Puede ver este acuerdo, pero no modificarlo");
        mvc.perform(post(acuerdo).cookie(beneficios).with(csrf()).param("materia", "X").param("texto", "Y"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RF-CSJ-001: la Jefatura modifica la sesión, adjunta y descarga el acta y registra su aprobación")
    void jefaturaCompleta() throws Exception {
        Cookie jefatura = ingresar("Jefatura de Bienestar");
        int anio = anioNuevo();
        long primera = idDe(mvc.perform(sesion("/consejo/sesiones", jefatura, anio, 3)).andReturn().getResponse()
                .getRedirectedUrl());
        long segunda = sesiones.crear(new SesionesServicio.FormularioSesion(java.time.LocalDate.of(anio, 5, 20),
                null, cl.mineduc.bienestar.consejo.TipoSesion.ORDINARIA, SesionesDePrueba.integrantes(3, 2)));

        mvc.perform(sesion("/consejo/sesiones/" + primera, jefatura, anio, 4))
                .andExpect(status().is3xxRedirection());
        assertThat(sesiones.buscar(primera).asistentes()).isEqualTo(4);
        assertThat(html(jefatura, "/consejo/sesiones?anio=" + anio)).contains("Exportar", "1/" + anio, "4 de 5");

        mvc.perform(multipart("/consejo/sesiones/" + primera + "/acta")
                        .file(new MockMultipartFile("archivo", "acta-1.pdf", "application/pdf",
                                ArchivosDePrueba.pdf("Acta firmada")))
                        .cookie(jefatura).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("mensaje", "Acta adjuntada"));
        byte[] descarga = mvc.perform(get("/consejo/sesiones/" + primera + "/acta").cookie(jefatura))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(descarga).isEqualTo(ArchivosDePrueba.pdf("Acta firmada"));
        mvc.perform(multipart("/consejo/sesiones/" + primera + "/acta")
                        .file(new MockMultipartFile("archivo", "acta.txt", "text/plain", ArchivosDePrueba.texto()))
                        .cookie(jefatura).with(csrf()))
                .andExpect(flash().attributeExists("errorActa"));

        String ficha = html(jefatura, "/consejo/sesiones/" + primera);
        assertThat(ficha).contains("acta-1.pdf", "Reemplazar acta", "Registrar aprobación", "Sesión 2/" + anio);

        mvc.perform(post("/consejo/sesiones/" + primera + "/aprobacion").cookie(jefatura).with(csrf())
                        .param("aprobadaEn", String.valueOf(segunda)))
                .andExpect(flash().attribute("mensaje", "Aprobación del acta registrada"));
        mvc.perform(post("/consejo/sesiones/" + primera + "/aprobacion").cookie(jefatura).with(csrf()))
                .andExpect(flash().attribute("errorActa", "El acta se aprueba en una sesión posterior con quórum"));
        assertThat(html(jefatura, "/consejo/sesiones/" + primera)).contains("Acta: Aprobada", "Acta aprobada en la");
        assertThat(html(jefatura, "/consejo/sesiones?anio=" + anio + "&acta=APROBADA")).contains("1/" + anio)
                .doesNotContain(">2/" + anio + "<");
    }

    @Test
    @DisplayName("RF-CSJ-001: errores junto al campo, conservando lo escrito; sin quórum no se agregan acuerdos")
    void validacionesYQuorum() throws Exception {
        Cookie jefatura = ingresar("Jefatura de Bienestar");
        int anio = anioNuevo();

        String error = mvc.perform(sesion("/consejo/sesiones", jefatura, "", "OTRO", 2))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(error).contains("Debe ingresar la fecha de la sesión", "Integrante Inventado 3");
        assertThat(mvc.perform(sesion("/consejo/sesiones", jefatura, "15/04/2026", "ORDINARIA", 2))
                .andReturn().getResponse().getContentAsString()).contains("La fecha no es válida");

        long id = idDe(mvc.perform(sesion("/consejo/sesiones", jefatura, anio, 2)).andReturn().getResponse()
                .getRedirectedUrl());
        assertThat(html(jefatura, "/consejo/sesiones/" + id)).contains("2 de 5", "Sin quórum",
                "La sesión no tiene quórum");
        mvc.perform(get("/consejo/sesiones/" + id + "/acuerdos/nuevo").cookie(jefatura))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("error", "La sesión no tiene quórum"));
        assertThat(mvc.perform(post("/consejo/sesiones/" + id + "/acuerdos").cookie(jefatura).with(csrf())
                        .param("materia", "M").param("texto", "T"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .contains("La sesión no tiene quórum");
        mvc.perform(get("/consejo/sesiones/999999999").cookie(jefatura)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("RN-030: la Jefatura exporta la lista de sesiones filtrada y queda auditado; Beneficios no exporta")
    void exportar() throws Exception {
        int anio = anioNuevo();
        sesiones.crear(SesionesDePrueba.formulario(anio, 1, 5, 3));
        sesiones.crear(SesionesDePrueba.formulario(anio, 2, 4, 2));
        Cookie jefatura = ingresar("Jefatura de Bienestar");
        long antes = exportaciones();

        String csv = new String(mvc.perform(get("/consejo/sesiones/exportar").cookie(jefatura)
                        .param("anio", String.valueOf(anio)).param("orden", "numero").param("direccion", "asc"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray(),
                StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\uFEFF\"Sesión\";\"Fecha\"")
                .contains("\"1/" + anio + "\";\"10-03-" + anio + "\";\"Ordinaria\";\"5\";\"3\";\"Sí\";\"Sin acta\";\"0\"",
                        "\"2/" + anio + "\";\"10-03-" + anio + "\";\"Ordinaria\";\"4\";\"2\";\"No\"");
        assertThat(csv.lines()).hasSize(3);
        assertThat(exportaciones()).isEqualTo(antes + 1);
        mvc.perform(get("/consejo/sesiones/exportar").cookie(jefatura).param("formato", "xlsx"))
                .andExpect(status().isOk());
        mvc.perform(get("/consejo/sesiones/exportar").cookie(ingresar("Beneficios")))
                .andExpect(status().isForbidden());
    }

    private long exportaciones() {
        return jdbc.queryForObject(
                "select count(*) from auditoria.evento where modulo = 'consejo' and accion = 'EXPORTAR'", Long.class);
    }

    @Test
    @DisplayName("RF-CSJ-002: la ficha del acuerdo muestra los registros que lo citan; Finanzas solo consulta")
    void acuerdoConEnlaces() throws Exception {
        long sesion = sesiones.crear(SesionesDePrueba.formulario(anioNuevo(), 1, 3, 2));
        long id = acuerdos.crear(sesion, new AcuerdosServicio.FormularioAcuerdo(null, "Reglas de beneficio",
                "Se aprueban los topes."));
        enlacesDePrueba.citar(id, new EnlaceAcuerdo("Regla de beneficio", "Tope anual: $ 340.000", "/inicio"));
        Cookie finanzas = ingresar("Finanzas");

        assertThat(html(finanzas, "/consejo/acuerdos/" + id)).contains("Regla de beneficio", "Tope anual: $ 340.000",
                "href=\"/inicio\"", "Puede ver este acuerdo, pero no modificarlo");
        assertThat(html(finanzas, "/consejo/sesiones/" + sesion)).contains("Reglas de beneficio")
                .doesNotContain("Nuevo acuerdo", "Adjuntar acta");
        mvc.perform(get("/consejo/sesiones/nueva").cookie(finanzas)).andExpect(status().isForbidden());

        Cookie jefatura = ingresar("Jefatura de Bienestar");
        assertThat(mvc.perform(post("/consejo/acuerdos/" + id).cookie(jefatura).with(csrf()).param("numero", "abc")
                        .param("materia", "Reglas").param("texto", "Texto"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .contains("El número de acuerdo debe estar entre 1 y 999");
        mvc.perform(post("/consejo/acuerdos/" + id).cookie(jefatura).with(csrf()).param("numero", "1")
                        .param("materia", "Reglas").param("texto", "Texto corregido"))
                .andExpect(flash().attribute("mensaje", "Acuerdo guardado"));
    }
}
