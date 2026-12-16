package cl.mineduc.bienestar.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.catalogo.internal.ParametrosServicio.DatosParametro;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** PT-05, Parámetros (RF-CAT-004, RN-056; permisos de P-02). */
@PruebaIntegracion
class ParametrosPantallasIT {

    private static final int FUTURO = Formatos.hoy().getYear() + 1;

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    CatalogosServicio catalogos;

    @Autowired
    ParametrosServicio servicio;

    private ReglasDePrueba datos;

    @BeforeEach
    void preparar() {
        datos = new ReglasDePrueba(jdbc, catalogos);
    }

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, perfil);
    }

    private String html(Cookie sesion, String ruta) throws Exception {
        return mvc.perform(get(ruta).cookie(sesion)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    private static String codigo() {
        return "PANTALLA_" + ReglasDePrueba.siguiente();
    }

    @Test
    @DisplayName("RF-CAT-004: el Administrador crea un parámetro y la ficha muestra lo guardado")
    void administradorCrea() throws Exception {
        Cookie administrador = ingresar("Administrador");
        long acuerdo = datos.acuerdo("Plazos pantalla");
        String codigo = codigo();
        assertThat(html(administrador, "/catalogos")).contains("href=\"/catalogos/parametros\"");
        assertThat(html(administrador, "/catalogos/parametros/nuevo")).contains("Nuevo parámetro",
                "TOPE_ANUAL_AFILIADO");

        String error = mvc.perform(post("/catalogos/parametros").cookie(administrador).with(csrf())
                        .param("codigo", codigo).param("valor", "quince").param("vigente_desde", FUTURO + "-01-01")
                        .param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(error).contains("El valor debe ser un número", "value=\"quince\"");

        String ficha = mvc.perform(post("/catalogos/parametros").cookie(administrador).with(csrf())
                        .param("codigo", codigo.toLowerCase()).param("valor", "1.500,25")
                        .param("vigente_desde", FUTURO + "-01-01").param("definido_por", "Consejo")
                        .param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("mensaje", "Parámetro guardado"))
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(html(administrador, ficha)).contains("value=\"" + codigo + "\"", "value=\"1500,25\"",
                        "value=\"Consejo\"", "Guardar")
                .containsPattern("<option value=\"" + acuerdo + "\" selected=\"selected\">");
        assertThat(html(administrador, "/catalogos/parametros?texto=" + codigo)).contains(codigo, "1500,25",
                "01-01-" + FUTURO + " a —", "5");
    }

    @Test
    @DisplayName("S-2, RF-CSJ-002: un parámetro vigente se cambia con nueva versión; el acuerdo lo muestra")
    void nuevaVersion() throws Exception {
        Cookie administrador = ingresar("Administrador");
        int pasado = Formatos.hoy().getYear() - 1;
        long acuerdo = datos.acuerdo("Plazos versión");
        String codigo = codigo();
        long id = servicio.crear(new DatosParametro(codigo, new BigDecimal("15"), LocalDate.of(pasado, 1, 1), null,
                "Consejo", acuerdo));

        assertThat(html(administrador, "/catalogos/parametros/" + id)).contains("Nueva versión desde",
                "Crear nueva versión", "/catalogos/parametros/" + id + "/version");
        mvc.perform(post("/catalogos/parametros/" + id).cookie(administrador).with(csrf())
                        .param("valor", "16").param("vigente_desde", pasado + "-01-01")
                        .param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().isOk());
        String error = mvc.perform(post("/catalogos/parametros/" + id + "/version").cookie(administrador)
                        .with(csrf()).param("valor", "16").param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(error).contains("Debe ingresar la fecha de inicio de la nueva versión", "value=\"" + codigo + "\"");

        String nueva = mvc.perform(post("/catalogos/parametros/" + id + "/version").cookie(administrador)
                        .with(csrf()).param("valor", "20").param("vigente_desde", "01-07-" + pasado)
                        .param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Nueva versión creada"))
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(html(administrador, "/catalogos/parametros/" + id)).contains("01-01-" + pasado + " a 30-06-"
                + pasado);
        assertThat(html(administrador, "/consejo/acuerdos/" + acuerdo)).contains("Parámetro",
                codigo + " = 20, desde 01-07-" + pasado, "href=\"" + nueva + "\"");
    }

    @Test
    @DisplayName("P-02, RN-030: la Jefatura consulta y exporta; Beneficios solo consulta; el Jefe de Finanzas no entra")
    void permisos() throws Exception {
        long acuerdo = datos.acuerdo("Plazos permisos");
        String codigo = codigo();
        long id = servicio.crear(new DatosParametro(codigo, new BigDecimal("3"), LocalDate.of(FUTURO, 1, 1), null,
                null, acuerdo));

        Cookie jefatura = ingresar("Jefatura de Bienestar");
        assertThat(html(jefatura, "/catalogos/parametros")).contains("Exportar").doesNotContain("Nuevo parámetro");
        byte[] archivo = mvc.perform(get("/catalogos/parametros/exportar").cookie(jefatura).param("texto", codigo)
                        .param("formato", "csv"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(archivo, StandardCharsets.UTF_8)).contains("\"Código\";\"Valor\"",
                "\"" + codigo + "\";\"3\"");
        mvc.perform(post("/catalogos/parametros").cookie(jefatura).with(csrf())).andExpect(status().isForbidden());

        Cookie beneficios = ingresar("Beneficios");
        assertThat(html(beneficios, "/catalogos/parametros/" + id))
                .contains("Puede ver este parámetro, pero no modificarlo");
        mvc.perform(get("/catalogos/parametros/exportar").cookie(beneficios)).andExpect(status().isForbidden());
        mvc.perform(post("/catalogos/parametros/" + id + "/version").cookie(beneficios).with(csrf()))
                .andExpect(status().isForbidden());

        Cookie jefeFinanzas = ingresar("Jefe de Finanzas");
        mvc.perform(get("/catalogos/parametros").cookie(jefeFinanzas)).andExpect(status().isForbidden());
    }
}
