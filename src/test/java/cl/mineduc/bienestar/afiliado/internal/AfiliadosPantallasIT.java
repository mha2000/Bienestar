package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

/** PT-06 Búsqueda de afiliados (RF-AFI-005; P-04; E2-P1.5). Solo RUT y nombres inventados. */
@PruebaIntegracion
class AfiliadosPantallasIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AfiliadosServicio servicio;

    private FichasDePrueba datos;
    private String marca;
    private long ana;
    private long jose;

    @BeforeEach
    void preparar() {
        datos = new FichasDePrueba(jdbc);
        marca = "P" + UUID.randomUUID().toString().replaceAll("[^a-f]", "") + "w";
        UsuariosDePrueba.comenzarSesion(contexto, null, "Jefatura de Bienestar");
        try {
            ana = registrar("Ana", "05101");
            jose = registrar("José", "13101");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private long registrar(String nombres, String comuna) {
        DatosFicha base = datos.ficha(datos.unidad(comuna));
        return servicio.registrarExistente(RutsDePrueba.nuevo(), new DatosFicha(nombres, "Inventada", marca, null,
                new Antecedentes(LocalDate.of(1980, 3, 12), "F", null, null, null, null), base.afiliacion()));
    }

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, perfil);
    }

    private Cookie ingresarCoordinacion(String codigoRegion) throws Exception {
        String login = UsuariosDePrueba.crearLogin(contexto, "Coordinación regional");
        jdbc.update("update acceso.usuario set region_id = ? where login = ?", datos.region(codigoRegion), login);
        return UsuariosDePrueba.ingresar(mvc, login, UsuariosDePrueba.CLAVE);
    }

    private String buscar(Cookie sesion, String... parametros) throws Exception {
        var solicitud = post("/afiliados/buscar").cookie(sesion).with(csrf()).param("texto", marca);
        for (int i = 0; i < parametros.length; i += 2) {
            solicitud.param(parametros[i], parametros[i + 1]);
        }
        return mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    private static String enlace(long id) {
        return "href=\"/afiliados/" + id + "\"";
    }

    @Test
    @DisplayName("P-04: cada perfil con V en AFI entra y encuentra afiliados de todo el país")
    void perfilesConAlcanceTotal() throws Exception {
        for (String perfil : new String[] {"Administrador", "Jefatura de Bienestar", "Beneficios", "Finanzas",
                "Jefe de Finanzas"}) {
            assertThat(buscar(ingresar(perfil))).as(perfil).contains(enlace(ana), enlace(jose), "name=\"region\"");
        }
    }

    @Test
    @DisplayName("RF-AFI-005, RN-028: la Coordinación regional solo encuentra a los de su región y no elige región")
    void coordinacion() throws Exception {
        Cookie coordinacion = ingresarCoordinacion("05");

        assertThat(buscar(coordinacion)).contains(enlace(ana)).doesNotContain(enlace(jose), "name=\"region\"");
        assertThat(buscar(coordinacion, "region", String.valueOf(datos.region("13"))))
                .contains("No hay resultados para los filtros").doesNotContain(enlace(jose));
    }

    @Test
    @DisplayName("RF-AFI-005: la búsqueda conserva los filtros en pantalla y avisa cuando no hay resultados")
    void filtros() throws Exception {
        Cookie beneficios = ingresar("Beneficios");

        assertThat(buscar(beneficios, "estado", "RENUNCIADO", "situacion", "ACTIVO"))
                .contains("value=\"" + marca + "\"", "No hay resultados para los filtros",
                        "<option value=\"RENUNCIADO\" selected=\"selected\">Renunciado</option>",
                        "<option value=\"ACTIVO\" selected=\"selected\">Activo</option>");
    }

    @Test
    @DisplayName("RF-AFI-005: el botón de orden cambia el sentido")
    void orden() throws Exception {
        Cookie beneficios = ingresar("Beneficios");

        String ascendente = buscar(beneficios);
        assertThat(ascendente.indexOf(enlace(ana))).isLessThan(ascendente.indexOf(enlace(jose)));
        String descendente = buscar(beneficios, "ordenar", "desc");
        assertThat(descendente.indexOf(enlace(jose))).isLessThan(descendente.indexOf(enlace(ana)));
    }

    @Test
    @DisplayName("S-4: al entrar, el filtro de estado está en Vigente")
    void entrada() throws Exception {
        String html = mvc.perform(get("/afiliados").cookie(ingresar("Beneficios"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(html).contains("<option value=\"VIGENTE\" selected=\"selected\">Vigente</option>", "Mostrando");
    }

    @Test
    @DisplayName("Datos personales: la búsqueda es por POST, así el RUT o el nombre no quedan en la dirección")
    void soloPost() throws Exception {
        Cookie beneficios = ingresar("Beneficios");

        String html = mvc.perform(get("/afiliados").cookie(beneficios)).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("action=\"/afiliados/buscar\" method=\"post\"");
        mvc.perform(get("/afiliados/buscar").param("texto", marca).cookie(beneficios))
                .andExpect(status().is4xxClientError());
        mvc.perform(post("/afiliados/buscar").cookie(beneficios).param("texto", marca))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RN-030: las jefaturas ven los botones y exportan a Excel y CSV")
    void exportan() throws Exception {
        for (String perfil : new String[] {"Jefatura de Bienestar", "Jefe de Finanzas"}) {
            Cookie sesion = ingresar(perfil);
            assertThat(buscar(sesion)).as(perfil).contains("Exportar a Excel", "Exportar a CSV");
            mvc.perform(post("/afiliados/exportar").cookie(sesion).with(csrf()).param("texto", marca)
                            .param("formato", "xlsx"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")));
            String csv = mvc.perform(post("/afiliados/exportar").cookie(sesion).with(csrf()).param("texto", marca)
                            .param("formato", "csv"))
                    .andExpect(status().isOk()).andReturn().getResponse()
                    .getContentAsString(StandardCharsets.UTF_8);
            assertThat(csv).as(perfil).contains("Inventada " + marca + ", Ana", "Inventada " + marca + ", José");
        }
    }

    @Test
    @DisplayName("P-04: quien no tiene E no ve los botones ni puede exportar")
    void noExportan() throws Exception {
        for (String perfil : new String[] {"Administrador", "Beneficios", "Finanzas"}) {
            Cookie sesion = ingresar(perfil);
            assertThat(buscar(sesion)).as(perfil).doesNotContain("Exportar a Excel", "Exportar a CSV");
            mvc.perform(post("/afiliados/exportar").cookie(sesion).with(csrf()).param("formato", "csv"))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(post("/afiliados/exportar").cookie(ingresarCoordinacion("05")).with(csrf()))
                .andExpect(status().isForbidden());
    }
}
