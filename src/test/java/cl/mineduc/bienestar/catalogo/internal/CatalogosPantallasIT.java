package cl.mineduc.bienestar.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@PruebaIntegracion
class CatalogosPantallasIT {

    private static final AtomicInteger SECUENCIA = new AtomicInteger();

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, perfil);
    }

    private String html(Cookie sesion, String ruta) throws Exception {
        return mvc.perform(get(ruta).cookie(sesion)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    private long id(String tabla, String codigo) {
        return jdbc.queryForObject("select id from catalogo." + tabla + " where codigo = ?", Long.class, codigo);
    }

    private static String nombreNuevo() {
        return "Parentesco Pantalla " + SECUENCIA.incrementAndGet() + "-" + System.nanoTime() % 100_000;
    }

    @Test
    @DisplayName("P-02, RF-ACC-001: el menú muestra Catálogos a ADM, JBI, BNF, FIN y COO; el Jefe de Finanzas no entra (403)")
    void menuYAcceso() throws Exception {
        for (String perfil : new String[] {"Administrador", "Jefatura de Bienestar", "Beneficios", "Finanzas",
                "Coordinación regional"}) {
            assertThat(html(ingresar(perfil), "/")).as(perfil).contains("href=\"/catalogos\"");
        }
        Cookie jefeFinanzas = ingresar("Jefe de Finanzas");
        assertThat(html(jefeFinanzas, "/")).doesNotContain("href=\"/catalogos\"");
        mvc.perform(get("/catalogos").cookie(jefeFinanzas)).andExpect(status().isForbidden());
        mvc.perform(get("/catalogos/comunas").cookie(jefeFinanzas)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("D-P6-4: la lista agrupa los catálogos y la grilla filtra comunas por región y provincia")
    void listaYGrilla() throws Exception {
        Cookie finanzas = ingresar("Finanzas");

        assertThat(html(finanzas, "/catalogos")).contains("Territorio", "Previsión y salud", "href=\"/catalogos/comunas\"",
                "Fonasa e Isapres");
        long region = id("region", "13");
        long provincia = id("provincia", "131");
        String comunas = html(finanzas, "/catalogos/comunas?abuelo=" + region + "&padre=" + provincia
                + "&orden=codigo");
        assertThat(comunas).contains("13101", "Cerrillos", "Metropolitana de Santiago", "Mostrando 1 a 20 de 32")
                .doesNotContain("Nueva comuna", "Exportar", "Valparaíso</span>");
        assertThat(mvc.perform(get("/catalogos/comunas").param("texto", "ñuñoa").cookie(finanzas)).andReturn()
                .getResponse().getContentAsString(StandardCharsets.UTF_8)).contains("Ñuñoa", "13120",
                        "Mostrando 1 a 1 de 1");
        assertThat(html(finanzas, "/catalogos/salud")).contains("Isapre", "Banmédica");
        mvc.perform(get("/catalogos/no-existe").cookie(finanzas)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("RF-CAT-002, RN-004: el Administrador crea un nemónico y un beneficio; la ficha muestra lo guardado")
    void nemonicoYBeneficio() throws Exception {
        Cookie administrador = ingresar("Administrador");
        String codigo = "pn" + SECUENCIA.incrementAndGet();
        assertThat(html(administrador, "/catalogos")).contains("Beneficios", "href=\"/catalogos/nemonicos\"",
                "href=\"/catalogos/codigos-contables\"");

        String nemonico = mvc.perform(post("/catalogos/nemonicos").cookie(administrador).with(csrf())
                        .param("codigo", codigo).param("nombre", "Nemónico de pantalla"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        String nemonicoId = nemonico.substring(nemonico.lastIndexOf('/') + 1);
        assertThat(html(administrador, nemonico)).contains("value=\"" + codigo.toUpperCase() + "\"",
                "Beneficios del nemónico", "El nemónico todavía no agrupa beneficios.");

        String nuevo = html(administrador, "/catalogos/beneficios/nuevo");
        assertThat(nuevo).contains("type=\"checkbox\"", "type=\"number\"", "RN-004", codigo.toUpperCase());

        String beneficio = mvc.perform(post("/catalogos/beneficios").cookie(administrador).with(csrf())
                        .param("nemonico_id", nemonicoId).param("nombre", "Beneficio de pantalla")
                        .param("tipo", "SUBSIDIO").param("es_catastrofe", "true").param("carencia_meses", ""))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("mensaje", "Valor guardado"))
                .andReturn().getResponse().getRedirectedUrl();
        String ficha = html(administrador, beneficio);
        assertThat(ficha).containsPattern("value=\"true\"\\s+checked=\"checked\"").contains("name=\"carencia_meses\" value=\"1\"");
        assertThat(ficha).containsPattern("<option value=\"SUBSIDIO\" selected=\"selected\">Subsidio</option>");

        assertThat(html(administrador, nemonico)).contains("Beneficio de pantalla", "Subsidio", "1 mes");
        assertThat(html(administrador, "/catalogos/beneficios?padre=" + nemonicoId))
                .contains("Beneficio de pantalla", "Sí");

        String error = mvc.perform(post("/catalogos/beneficios").cookie(administrador).with(csrf())
                        .param("nemonico_id", nemonicoId).param("nombre", "Otro de pantalla").param("tipo", "MEDICO")
                        .param("carencia_meses", "200"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(error).contains("La carencia en meses debe ser un número entero entre 0 y 120", "value=\"200\"");
    }

    @Test
    @DisplayName("RF-CAT-001: el Administrador crea, corrige, desactiva y reactiva un valor desde la pantalla")
    void administradorMantiene() throws Exception {
        Cookie administrador = ingresar("Administrador");
        String nombre = nombreNuevo();
        assertThat(html(administrador, "/catalogos/parentescos/nuevo")).contains("Nuevo parentesco");

        String ficha = mvc.perform(post("/catalogos/parentescos").cookie(administrador).with(csrf())
                        .param("nombre", nombre))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("mensaje", "Valor guardado"))
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(html(administrador, ficha)).contains(nombre, "Desactivar");

        String repetido = mvc.perform(post("/catalogos/parentescos").cookie(administrador).with(csrf())
                        .param("nombre", nombre.toUpperCase()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(repetido).contains("El nombre ya existe", "value=\"" + nombre.toUpperCase() + "\"");

        mvc.perform(post(ficha + "/desactivar").cookie(administrador).with(csrf()))
                .andExpect(flash().attribute("mensaje", "Valor desactivado"));
        assertThat(html(administrador, "/catalogos/parentescos?estado=inactivos&texto=" + nombre.substring(20)))
                .contains(nombre, "Inactivo");
        assertThat(html(administrador, "/catalogos/parentescos?texto=" + nombre.substring(20)))
                .doesNotContain(nombre);
        mvc.perform(post(ficha + "/reactivar").cookie(administrador).with(csrf()))
                .andExpect(flash().attribute("mensaje", "Valor reactivado"));

        mvc.perform(post("/catalogos/regiones/" + id("region", "13") + "/desactivar").cookie(administrador)
                        .with(csrf()))
                .andExpect(flash().attribute("error", "Primero desactive los valores que dependen de este"));
        String unidad = html(administrador, "/catalogos/unidades/nuevo");
        assertThat(unidad).contains("Sin valor", "Subsecretaría de Educación", "Providencia");
    }

    @Test
    @DisplayName("P-02, RN-030: la Jefatura consulta y exporta, con auditoría; no crea ni desactiva")
    void jefaturaExporta() throws Exception {
        Cookie jefatura = ingresar("Jefatura de Bienestar");
        long region = id("region", "05");
        long antes = jdbc.queryForObject(
                "select count(*) from auditoria.evento where modulo = 'catalogo' and accion = 'EXPORTAR'", Long.class);

        assertThat(html(jefatura, "/catalogos/comunas")).contains("Exportar").doesNotContain("Nueva comuna");
        String csv = new String(mvc.perform(get("/catalogos/comunas/exportar").cookie(jefatura)
                        .param("abuelo", String.valueOf(region)).param("orden", "codigo"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿\"Provincia\";\"Código\";\"Nombre\";\"Región\";\"Estado\"")
                .contains("\"Valparaíso\";\"05101\";\"Valparaíso\";\"Valparaíso\";\"Activo\"")
                .doesNotContain("13101");
        assertThat(jdbc.queryForObject(
                "select count(*) from auditoria.evento where modulo = 'catalogo' and accion = 'EXPORTAR'", Long.class))
                .isEqualTo(antes + 1);

        mvc.perform(post("/catalogos/parentescos").cookie(jefatura).with(csrf()).param("nombre", nombreNuevo()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/catalogos/regiones/" + region + "/desactivar").cookie(jefatura).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("P-02: Beneficios solo consulta: ficha sin edición, sin exportar ni desactivar")
    void beneficiosConsulta() throws Exception {
        Cookie beneficios = ingresar("Beneficios");
        String ficha = html(beneficios, "/catalogos/regiones/" + id("region", "16"));

        assertThat(ficha).contains("Ñuble", "Puede ver este valor, pero no modificarlo").doesNotContain("Desactivar",
                "Guardar");
        mvc.perform(get("/catalogos/regiones/exportar").cookie(beneficios)).andExpect(status().isForbidden());
        mvc.perform(get("/catalogos/regiones/nuevo").cookie(beneficios)).andExpect(status().isForbidden());
        mvc.perform(post("/catalogos/regiones/" + id("region", "16")).cookie(beneficios).with(csrf())
                        .param("codigo", "16").param("nombre", "Otro"))
                .andExpect(status().isForbidden());
    }
}
