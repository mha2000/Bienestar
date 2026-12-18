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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/** Pantalla PT-08 «Cargas» (RF-CAR-001 y 002; RN-033; E2-P5.3). Datos inventados. */
@PruebaIntegracion
class CargasPantallasIT {

    private static final byte[] PDF = "%PDF-1.7\n% inventado\n%%EOF".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AfiliadosServicio afiliados;

    private Cookie jefatura;
    private Cookie beneficios;
    private long id;
    private long parentesco;
    private String ruta;

    @BeforeEach
    void preparar() throws Exception {
        FichasDePrueba datos = new FichasDePrueba(jdbc);
        UsuariosDePrueba.comenzarSesion(contexto, null, "Jefatura de Bienestar");
        id = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        SecurityContextHolder.clearContext();
        jefatura = UsuariosDePrueba.ingresarComo(contexto, mvc, "Jefatura de Bienestar");
        beneficios = UsuariosDePrueba.ingresarComo(contexto, mvc, "Beneficios");
        parentesco = jdbc.queryForObject("insert into catalogo.parentesco (nombre, creado_en) values (?, now()) "
                + "returning id", Long.class, "Hijo(a) " + UUID.randomUUID().toString().substring(0, 8));
        ruta = "/afiliados/" + id + "/cargas";
    }

    private String html(Cookie sesion, String direccion) throws Exception {
        return cuerpo(mvc.perform(get(direccion).cookie(sesion)).andExpect(status().isOk()));
    }

    private static String cuerpo(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private ResultActions enviar(Cookie sesion, String direccion, String... campos) throws Exception {
        var peticion = post(direccion).cookie(sesion).with(csrf());
        for (int i = 0; i < campos.length; i += 2) {
            peticion.param(campos[i], campos[i + 1]);
        }
        return mvc.perform(peticion);
    }

    private ResultActions subir(Cookie sesion, String direccion, byte[] archivo, String... campos) throws Exception {
        MockMultipartHttpServletRequestBuilder peticion = multipart(direccion).file(new MockMultipartFile("archivo",
                "rex.pdf", "application/pdf", archivo)).cookie(sesion).with(csrf());
        for (int i = 0; i < campos.length; i += 2) {
            peticion.param(campos[i], campos[i + 1]);
        }
        return mvc.perform(peticion);
    }

    private ResultActions registrar(Cookie sesion, String rut, byte[] archivo) throws Exception {
        LocalDate hoy = LocalDate.now(ValidadorFicha.ZONA);
        return subir(sesion, ruta, archivo, "rut", rut, "nombres", "Niña", "apellido_paterno", "Inventada",
                "sexo", "F", "fecha_nacimiento", hoy.minusYears(7).toString(), "parentesco_id", String.valueOf(parentesco),
                "rex", "REX 5/2026", "fecha_inicio", hoy.minusMonths(1).toString(), "fecha_termino",
                hoy.plusYears(1).toString());
    }

    private long carga() {
        return jdbc.queryForObject("select id from afiliado.beneficiario where afiliado_id = ? order by id desc limit 1",
                Long.class, id);
    }

    private int version(String tabla, long fila) {
        return jdbc.queryForObject("select version from afiliado." + tabla + " where id = ?", Integer.class, fila);
    }

    @Test
    @DisplayName("La ficha ofrece «Cargas»; Beneficios registra con respaldo y la Jefatura aprueba")
    void registraYAprueba() throws Exception {
        assertThat(html(jefatura, "/afiliados/" + id)).contains("Cargas");
        assertThat(html(beneficios, ruta)).contains("Registrar una carga", "No hay cargas con estos filtros");

        assertThat(cuerpo(registrar(beneficios, "123", PDF))).contains("El RUT no es válido");
        assertThat(cuerpo(registrar(beneficios, RutsDePrueba.nuevo().valor(), new byte[0])))
                .contains("Debe adjuntar la resolución (REX)");
        registrar(beneficios, RutsDePrueba.nuevo().valor(), PDF).andExpect(flash().attributeExists("mensaje"));

        long carga = carga();
        String detalle = "/cargas/" + carga;
        assertThat(html(beneficios, detalle)).contains("Pendiente de aprobación", "REX 5/2026", "Descargar respaldo")
                .doesNotContain("Rechazar");
        assertThat(html(jefatura, ruta)).contains("Pendiente de aprobación", "No vigente");
        mvc.perform(get(detalle + "/respaldo").cookie(beneficios)).andExpect(status().isOk());

        String aprobar = detalle + "/aprobar";
        String version = String.valueOf(version("beneficiario", carga));
        enviar(beneficios, aprobar, "version", version).andExpect(status().isForbidden());
        enviar(jefatura, aprobar, "version", version).andExpect(flash().attribute("mensaje", "Carga aprobada"));

        assertThat(html(jefatura, ruta + "?estado=APROBADA&vigencia=SI")).contains("Aprobada", "Vigente");
        assertThat(html(jefatura, ruta + "?vigencia=NO")).contains("No hay cargas con estos filtros");
    }

    @Test
    @DisplayName("Rechazar exige motivo; una prórroga se registra, se aprueba y amplía el término")
    void rechazaYProrroga() throws Exception {
        registrar(beneficios, RutsDePrueba.nuevo().valor(), PDF);
        long carga = carga();
        String detalle = "/cargas/" + carga;
        String version = String.valueOf(version("beneficiario", carga));

        assertThat(cuerpo(enviar(jefatura, detalle + "/rechazar", "version", version, "motivo", " ")))
                .contains("Debe ingresar el motivo");
        enviar(jefatura, detalle + "/aprobar", "version", version);

        LocalDate nuevo = LocalDate.now(ValidadorFicha.ZONA).plusYears(2);
        assertThat(html(beneficios, detalle)).contains("Registrar una prórroga");
        assertThat(cuerpo(subir(beneficios, detalle + "/prorrogas", PDF, "rex", "REX 9", "fecha_termino",
                LocalDate.now(ValidadorFicha.ZONA).toString()))).contains("posterior al término vigente");
        subir(beneficios, detalle + "/prorrogas", PDF, "rex", "REX 9", "fecha_termino", nuevo.toString())
                .andExpect(flash().attributeExists("mensaje"));

        long prorroga = jdbc.queryForObject("select id from afiliado.prorroga where beneficiario_id = ?", Long.class,
                carga);
        String base = detalle + "/prorrogas/" + prorroga;
        assertThat(html(jefatura, detalle)).contains("REX 9", "Aprobar").doesNotContain("Registrar una prórroga");
        mvc.perform(get(base + "/respaldo").cookie(jefatura)).andExpect(status().isOk());
        enviar(beneficios, base + "/aprobar", "version", String.valueOf(version("prorroga", prorroga)))
                .andExpect(status().isForbidden());
        enviar(jefatura, base + "/aprobar", "version", String.valueOf(version("prorroga", prorroga)))
                .andExpect(flash().attribute("mensaje", "Prórroga aprobada"));

        assertThat(html(jefatura, detalle)).contains("vigente hasta");
        enviar(jefatura, "/cargas/" + carga + "/prorrogas/999999999/aprobar", "version", "0")
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Finanzas ve las cargas pero no registra ni aprueba")
    void soloVer() throws Exception {
        Cookie finanzas = UsuariosDePrueba.ingresarComo(contexto, mvc, "Finanzas");
        assertThat(html(finanzas, ruta)).doesNotContain("Registrar una carga");
        registrar(finanzas, RutsDePrueba.nuevo().valor(), PDF).andExpect(status().isForbidden());
    }
}
