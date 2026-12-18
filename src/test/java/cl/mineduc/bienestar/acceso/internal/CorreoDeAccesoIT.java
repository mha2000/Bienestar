package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * D-E2-P1-3: el correo que recibe las contraseñas temporales solo se cambia desde Usuarios. Reproduce la falla
 * encontrada en la revisión de seguridad de E2-P1: editar el correo institucional en la ficha de afiliado de una
 * persona que también es usuaria permitía recibir su contraseña temporal.
 */
@PruebaIntegracion
class CorreoDeAccesoIT {

    private static final String AJENO = "atacante@otro-dominio.example";

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    CorreoCapturado correo;

    @Autowired
    Personas personas;

    @Autowired
    UsuarioRepositorio usuarios;

    private Cookie administrador;
    private Rut rut;
    private String login;
    private String correoOriginal;
    private long id;

    @BeforeEach
    void preparar() throws Exception {
        administrador = ingresar("Administrador");
        rut = RutsDePrueba.nuevo();
        login = "victima." + ThreadLocalRandom.current().nextInt(1_000_000, 9_999_999);
        correoOriginal = login + "@ejemplo.cl";
        mvc.perform(post("/usuarios").cookie(administrador).with(csrf())
                        .param("rut", rut.formateado()).param("nombres", "Persona").param("apellidoPaterno", "Inventada")
                        .param("correoInstitucional", correoOriginal).param("login", login)
                        .param("perfiles", String.valueOf(perfil("Administrador"))))
                .andExpect(status().is3xxRedirection());
        id = usuarios.findByLogin(login).orElseThrow().getId();
    }

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, perfil);
    }

    private long perfil(String nombre) {
        return jdbc.queryForObject("select id from acceso.perfil where nombre = ?", Long.class, nombre);
    }

    private MockHttpServletRequestBuilder ficha(String ruta, Cookie sesion, String correoInstitucional) {
        return post(ruta).cookie(sesion).with(csrf())
                .param("rut", rut.valor()).param("nombres", "Persona").param("apellido_paterno", "Inventada")
                .param("correo_institucional", correoInstitucional)
                .param("fecha_nacimiento", "1980-03-12").param("sexo", "F")
                .param("situacion_laboral", "ACTIVO").param("calidad_juridica", "PLANTA")
                .param("institucion_id", String.valueOf(jdbc.queryForObject(
                        "select min(id) from catalogo.institucion where activo", Long.class)))
                .param("fecha_afiliacion", "2015-04-01");
    }

    private String registrarComoAfiliado(String correoInstitucional) throws Exception {
        return mvc.perform(ficha("/afiliados", ingresar("Jefatura de Bienestar"), correoInstitucional))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
    }

    private String pedirClaveYVerDestinatario() throws Exception {
        long antes = correo.enviadosA(login);
        mvc.perform(post("/usuarios/" + id + "/clave-temporal").cookie(administrador).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(correo.enviadosA(login)).isEqualTo(antes + 1);
        return correo.ultimoPara(login).destinatario();
    }

    private String correoInstitucionalGuardado() {
        return personas.buscarPorRut(rut).orElseThrow().datos().correoInstitucional();
    }

    @Test
    @DisplayName("D-E2-P1-3: Beneficios cambia el correo en la ficha de un Administrador y la clave sigue llegando a él")
    void cambioDesdeLaFicha() throws Exception {
        String ruta = registrarComoAfiliado(correoOriginal);

        mvc.perform(ficha(ruta, ingresar("Beneficios"), AJENO).param("version", "0"))
                .andExpect(status().is3xxRedirection());

        assertThat(correoInstitucionalGuardado()).as("la ficha sí cambió").isEqualTo(AJENO);
        assertThat(pedirClaveYVerDestinatario()).isEqualTo(correoOriginal);
    }

    @Test
    @DisplayName("D-E2-P1-3: registrar como afiliado a un Administrador con otro correo tampoco desvía su clave")
    void cambioAlRegistrar() throws Exception {
        registrarComoAfiliado(AJENO);

        assertThat(correoInstitucionalGuardado()).isEqualTo(AJENO);
        assertThat(pedirClaveYVerDestinatario()).isEqualTo(correoOriginal);
    }

    @Test
    @DisplayName("D-E2-P1-3: el correo se cambia desde Usuarios, sin tocar el institucional de la persona")
    void cambioDesdeUsuarios() throws Exception {
        mvc.perform(post("/usuarios/" + id).cookie(administrador).with(csrf()).param("nombres", "Persona")
                        .param("apellidoPaterno", "Inventada").param("correoInstitucional", "nuevo@ejemplo.cl")
                        .param("perfiles", String.valueOf(perfil("Administrador"))))
                .andExpect(status().is3xxRedirection());

        assertThat(correoInstitucionalGuardado()).isEqualTo(correoOriginal);
        assertThat(pedirClaveYVerDestinatario()).isEqualTo("nuevo@ejemplo.cl");
    }

    @Test
    @DisplayName("D-E2-P1-3: la confirmación del reseteo muestra a qué dirección se enviará")
    void confirmacionConDestinatario() throws Exception {
        String html = mvc.perform(get("/usuarios/" + id).cookie(administrador)).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(html).contains("Se enviará una nueva contraseña temporal a " + correoOriginal);
    }

    @Test
    @DisplayName("D-E2-P1-3: al escribir el RUT de una persona conocida, el formulario no recibe ningún correo")
    void sinAutocompletado() throws Exception {
        String respuesta = mvc.perform(get("/usuarios/persona").cookie(administrador).param("rut", rut.valor()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(respuesta).contains("\"existe\":true").doesNotContain("correo", correoOriginal);
    }
}
