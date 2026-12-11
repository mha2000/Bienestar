package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.VerificadorRecaptcha.Resultado;
import cl.mineduc.bienestar.auditoria.Auditoria;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

/** RF-ACC-001 con Google simulado: ninguna prueba llama a Google. */
@PruebaIntegracion
class RecaptchaIngresoIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    RecaptchaControlable google;

    @Autowired
    Auditoria auditoria;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    UsuarioRepositorio usuarioRepositorio;

    @Autowired
    PerfilRepositorio perfilRepositorio;

    @Autowired
    PasswordEncoder codificador;

    @Autowired
    TransactionTemplate transaccion;

    UsuariosDePrueba usuarios;

    @BeforeEach
    void preparar() {
        usuarios = new UsuariosDePrueba(usuarioRepositorio, perfilRepositorio, codificador, transaccion, jdbc);
    }

    @AfterEach
    void restaurar() {
        google.restaurar();
    }

    private MvcResult intentar(String login, String clave) throws Exception {
        return mvc.perform(post("/ingreso").param("usuario", login).param("clave", clave)
                .param("recaptcha", "token-inventado").with(csrf())).andReturn();
    }

    private long alertas() {
        return jdbc.queryForObject("select count(*) from auditoria.evento where accion = 'ALERTA_RECAPTCHA'", Long.class);
    }

    @Test
    @DisplayName("RF-ACC-001: con respuesta válida de reCAPTCHA ingresa y se envía el token a verificar")
    void valido() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();

        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", UsuariosDePrueba.CLAVE)
                        .param("recaptcha", "token-inventado").with(csrf()))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated());
        assertThat(google.ultimoToken()).isEqualTo("token-inventado");
    }

    @Test
    @DisplayName("RF-ACC-001: respuesta inválida o ausente rechaza, aun con la clave correcta, sin sumar intentos")
    void invalido() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        google.responder(Resultado.INVALIDO);

        MvcResult intento = intentar(usuario.getLogin(), UsuariosDePrueba.CLAVE);

        assertThat(intento.getResponse().getRedirectedUrl()).isEqualTo("/ingreso");
        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", UsuariosDePrueba.CLAVE)
                .with(csrf())).andExpect(unauthenticated());
        assertThat(usuarios.intentos(usuario)).isZero();
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId()))
                .anySatisfy(e -> assertThat(e.despues()).containsEntry("motivo", "RECAPTCHA_RECHAZADO"));
    }

    @Test
    @DisplayName("RF-ACC-001: con puntaje bajo rechaza y pide esperar 30 segundos")
    void puntajeBajo() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        google.responder(Resultado.PUNTAJE_BAJO);

        MvcResult intento = intentar(usuario.getLogin(), UsuariosDePrueba.CLAVE);
        Cookie sesion = intento.getResponse().getCookie(UsuariosDePrueba.SESION);

        String html = mvc.perform(get("/ingreso").cookie(sesion)).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("No fue posible ingresar. Intente nuevamente en 30 segundos.");

        google.responder(Resultado.VALIDO);
        mvc.perform(post("/ingreso").cookie(sesion).param("usuario", usuario.getLogin())
                        .param("clave", UsuariosDePrueba.CLAVE).param("recaptcha", "token-inventado").with(csrf()))
                .andExpect(redirectedUrl("/ingreso"))
                .andExpect(unauthenticated());
        assertThat(usuarios.intentos(usuario)).isZero();
    }

    @Test
    @DisplayName("RF-ACC-001: si Google no responde, ingresa con la clave correcta y genera la alerta")
    void googleCaido() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        google.responder(Resultado.NO_DISPONIBLE);
        long antes = alertas();

        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", UsuariosDePrueba.CLAVE)
                        .with(csrf()))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated());

        assertThat(alertas()).isEqualTo(antes + 1);
    }

    @Test
    @DisplayName("RN-039: con Google caído se mantiene el límite de intentos")
    void googleCaidoMantieneLimite() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        google.responder(Resultado.NO_DISPONIBLE);

        for (int i = 0; i < 3; i++) {
            intentar(usuario.getLogin(), "Clave-Incorrecta-" + i);
        }

        assertThat(usuarios.bloqueadoHasta(usuario)).isNotNull();
        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", UsuariosDePrueba.CLAVE)
                .with(csrf())).andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Sin claves configuradas, PT-01 no carga el script de Google")
    void sinClavesNoCargaGoogle() throws Exception {
        String html = mvc.perform(get("/ingreso")).andReturn().getResponse().getContentAsString();

        assertThat(html).doesNotContain("recaptcha/api.js").contains("name=\"recaptcha\"");
    }
}
