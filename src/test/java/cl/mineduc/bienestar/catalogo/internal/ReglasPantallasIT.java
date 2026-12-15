package cl.mineduc.bienestar.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Cuenta;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** PT-05, Reglas y topes (RF-CAT-002, RF-CAT-004; permisos de P-02). */
@PruebaIntegracion
class ReglasPantallasIT {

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
    ReglasServicio servicio;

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

    @Test
    @DisplayName("RF-CAT-004: el Administrador crea una regla desde la pantalla y la ficha muestra lo guardado")
    void administradorCrea() throws Exception {
        Cookie administrador = ingresar("Administrador");
        long nemonico = datos.nemonico();
        long beneficio = datos.beneficio(nemonico, "MEDICO");
        long cuenta = datos.codigo();
        long acuerdo = datos.acuerdo("Topes pantalla");
        assertThat(html(administrador, "/catalogos")).contains("href=\"/catalogos/reglas\"", "Reglas y topes");
        assertThat(html(administrador, "/catalogos/reglas/nuevo")).contains("Nueva regla", "Sin código",
                "Beneficio de reglas");

        String error = mvc.perform(post("/catalogos/reglas").cookie(administrador).with(csrf())
                        .param("beneficio_id", String.valueOf(beneficio)).param("sistema_salud", "FONASA")
                        .param("porcentaje", "150").param("tope_beneficio", "$ 5.000")
                        .param("vigente_desde", FUTURO + "-01-01").param("acuerdo_id", String.valueOf(acuerdo))
                        .param("cuenta", String.valueOf(cuenta), "", ""))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(error).contains("El porcentaje debe estar entre 0 y 100", "value=\"150\"", "value=\"$ 5.000\"");

        String ficha = mvc.perform(post("/catalogos/reglas").cookie(administrador).with(csrf())
                        .param("beneficio_id", String.valueOf(beneficio)).param("sistema_salud", "FONASA")
                        .param("porcentaje", "50,5").param("tope_beneficio", "$ 5.000").param("tope_anual", "340.000")
                        .param("tope_por_valor_pagado", "true").param("vigente_desde", FUTURO + "-01-01")
                        .param("acuerdo_id", String.valueOf(acuerdo)).param("cuenta", "", String.valueOf(cuenta), ""))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("mensaje", "Regla guardada"))
                .andReturn().getResponse().getRedirectedUrl();
        String vista = html(administrador, ficha);
        assertThat(vista).contains("value=\"50,5\"", "value=\"5.000\"", "value=\"340.000\"", "Guardar")
                .containsPattern("value=\"true\"\\s+checked=\"checked\"")
                .containsPattern("<option value=\"" + cuenta + "\" selected=\"selected\">")
                .containsPattern("<option value=\"" + acuerdo + "\" selected=\"selected\">")
                .containsPattern("name=\"predeterminada\" value=\"0\"\\s+aria-label=\"Predeterminado 1\" checked=\"checked\"");

        assertThat(html(administrador, "/catalogos/reglas?anio=" + FUTURO + "&nemonico=" + nemonico))
                .contains("Beneficio de reglas", "50,5", "$ 5.000", "$ 340.000", "01-01-" + FUTURO + " a —");
    }

    @Test
    @DisplayName("S-2, RF-CSJ-002: una regla vigente se cambia con nueva versión; el acuerdo la muestra")
    void nuevaVersionYAcuerdo() throws Exception {
        Cookie administrador = ingresar("Administrador");
        int pasado = Formatos.hoy().getYear() - 1;
        long nemonico = datos.nemonico();
        long beneficio = datos.beneficio(nemonico, "SUBSIDIO");
        long acuerdo = datos.acuerdo("Topes versión");
        long id = servicio.crear(ReglasDePrueba.datos(beneficio, null, LocalDate.of(pasado, 1, 1), acuerdo,
                List.of()));

        String ficha = html(administrador, "/catalogos/reglas/" + id);
        assertThat(ficha).contains("Nueva versión desde", "Crear nueva versión", "/catalogos/reglas/" + id + "/version")
                .doesNotContain("> Guardar</button>");
        mvc.perform(post("/catalogos/reglas/" + id).cookie(administrador).with(csrf())
                        .param("vigente_desde", pasado + "-01-01").param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().isOk());

        String nueva = mvc.perform(post("/catalogos/reglas/" + id + "/version").cookie(administrador).with(csrf())
                        .param("porcentaje", "40").param("tope_beneficio", "8000")
                        .param("vigente_desde", "01-07-" + pasado).param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Nueva versión creada"))
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(nueva).isNotEqualTo("/catalogos/reglas/" + id);
        assertThat(html(administrador, "/catalogos/reglas/" + id)).contains("01-01-" + pasado + " a 30-06-" + pasado);

        String error = mvc.perform(post("/catalogos/reglas/" + id + "/version").cookie(administrador).with(csrf())
                        .param("vigente_desde", "no es fecha").param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(error).contains("La fecha no es válida");

        assertThat(html(administrador, "/consejo/acuerdos/" + acuerdo)).contains("Regla de beneficio",
                "Sin sistema · " + pasado + ": 40 %, tope $ 8.000", "href=\"" + nueva + "\"");
    }

    @Test
    @DisplayName("RF-CAT-002: la ficha del nemónico muestra las reglas de hoy y avisa lo que falta para solicitar")
    void avisosDelNemonico() throws Exception {
        Cookie administrador = ingresar("Administrador");
        int actual = Formatos.hoy().getYear();
        long nemonico = datos.nemonico();
        long medico = datos.beneficio(nemonico, "MEDICO");
        long subsidio = datos.beneficio(nemonico, "SUBSIDIO");
        long acuerdo = datos.acuerdo("Topes avisos");
        long cuenta = datos.codigo();
        servicio.crear(ReglasDePrueba.datos(medico, "FONASA", LocalDate.of(actual, 1, 1), acuerdo, List.of()));
        servicio.crear(ReglasDePrueba.datos(subsidio, null, LocalDate.of(actual, 1, 1), acuerdo,
                List.of(new Cuenta(cuenta, true))));
        String nombreMedico = (String) catalogos.leer(cl.mineduc.bienestar.catalogo.Catalogo.BENEFICIO, medico)
                .valores().get("nombre");

        String ficha = html(administrador, "/catalogos/nemonicos/" + nemonico);
        assertThat(ficha).contains("Reglas vigentes hoy (" + actual + ")", "Fonasa (sin código)",
                "Sin sistema (R", nombreMedico + ": falta el código contable para Fonasa",
                nombreMedico + ": falta la regla vigente para Isapre");
        assertThat(ficha).doesNotContain(": falta la regla vigente</li>");
    }

    @Test
    @DisplayName("P-02, RN-030: la Jefatura consulta y exporta; Beneficios solo consulta; el Jefe de Finanzas no entra")
    void permisos() throws Exception {
        long nemonico = datos.nemonico();
        long beneficio = datos.beneficio(nemonico, "SUBSIDIO");
        long acuerdo = datos.acuerdo("Topes permisos");
        long id = servicio.crear(ReglasDePrueba.datos(beneficio, null, LocalDate.of(FUTURO, 1, 1), acuerdo,
                List.of()));

        Cookie jefatura = ingresar("Jefatura de Bienestar");
        assertThat(html(jefatura, "/catalogos/reglas")).contains("Exportar").doesNotContain("Nueva regla",
                "Copiar año");
        byte[] archivo = mvc.perform(get("/catalogos/reglas/exportar").cookie(jefatura)
                        .param("anio", String.valueOf(FUTURO)).param("nemonico", String.valueOf(nemonico))
                        .param("formato", "csv"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(archivo, StandardCharsets.UTF_8)).contains("\"Nemónico\";\"Beneficio\"", "\"Sin sistema\";\"50\";\"5.000\"");
        mvc.perform(post("/catalogos/reglas").cookie(jefatura).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/catalogos/reglas/copiar").cookie(jefatura).with(csrf())).andExpect(status().isForbidden());

        Cookie beneficios = ingresar("Beneficios");
        assertThat(html(beneficios, "/catalogos/reglas/" + id))
                .contains("Puede ver esta regla, pero no modificarla").doesNotContain("Crear nueva versión");
        mvc.perform(get("/catalogos/reglas/exportar").cookie(beneficios)).andExpect(status().isForbidden());
        mvc.perform(post("/catalogos/reglas/" + id).cookie(beneficios).with(csrf()))
                .andExpect(status().isForbidden());

        Cookie jefeFinanzas = ingresar("Jefe de Finanzas");
        mvc.perform(get("/catalogos/reglas").cookie(jefeFinanzas)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("S-3: copiar año desde la pantalla, con validación de los años")
    void copiarDesdeLaPantalla() throws Exception {
        Cookie administrador = ingresar("Administrador");
        long acuerdo = datos.acuerdo("Copia pantalla");
        assertThat(html(administrador, "/catalogos/reglas/copiar")).contains("Copiar reglas de un año",
                "value=\"" + Formatos.hoy().getYear() + "\"");

        String error = mvc.perform(post("/catalogos/reglas/copiar").cookie(administrador).with(csrf())
                        .param("origen", "2080").param("destino", "2079").param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(error).contains("El año de destino debe ser posterior al de origen");
        String anioMalo = mvc.perform(post("/catalogos/reglas/copiar").cookie(administrador).with(csrf())
                        .param("origen", "1999").param("destino", "2079").param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(anioMalo).contains("Ingrese un año entre 2000 y 2100");

        mvc.perform(post("/catalogos/reglas/copiar").cookie(administrador).with(csrf())
                        .param("origen", "2080").param("destino", "2081").param("acuerdo_id", String.valueOf(acuerdo)))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Se copiaron 0 reglas a 2081"));
    }

    @Test
    @DisplayName("Tabla de cuentas sin JavaScript: las filas vacías se ignoran y una sola cuenta es la predeterminada")
    void cuentasDelFormulario() {
        assertThat(ReglasControlador.cuentas(null, null)).isEmpty();
        assertThat(ReglasControlador.cuentas(Arrays.asList("", "7", " "), null)).containsExactly(new Cuenta(7, true));
        assertThat(ReglasControlador.cuentas(List.of("7", "8", ""), "1"))
                .containsExactly(new Cuenta(7, false), new Cuenta(8, true));
        assertThat(ReglasControlador.cuentas(List.of("7", "8"), null))
                .containsExactly(new Cuenta(7, false), new Cuenta(8, false));
    }
}
