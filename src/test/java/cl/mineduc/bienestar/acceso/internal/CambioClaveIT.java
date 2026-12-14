package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

@PruebaIntegracion
class CambioClaveIT {

    private static final String TEMPORAL = "Temporal-Inventada-99";
    private static final String NUEVA = "Nueva-Clave-Inventada-7";

    @Autowired
    MockMvc mvc;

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

    private String cambiar(Cookie sesion, String nueva, String confirmacion) throws Exception {
        return mvc.perform(post("/clave").cookie(sesion).param("nueva", nueva).param("confirmacion", confirmacion)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("acceso/clave"))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    @DisplayName("RF-ACC-006: con contraseña temporal no accede a ningún módulo hasta cambiarla")
    void obligaACambiar() throws Exception {
        UsuarioEntidad usuario = usuarios.crearConClaveTemporal(TEMPORAL);

        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", TEMPORAL).with(csrf()))
                .andExpect(redirectedUrl("/clave"));
        Cookie sesion = UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), TEMPORAL);

        mvc.perform(get("/").cookie(sesion)).andExpect(redirectedUrl("/clave"));
        mvc.perform(get("/cualquier/otra").cookie(sesion)).andExpect(redirectedUrl("/clave"));
        mvc.perform(get("/clave").cookie(sesion)).andExpect(status().isOk()).andExpect(view().name("acceso/clave"));
        mvc.perform(get("/css/bienestar.css").cookie(sesion)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("RF-ACC-006: valida largo, que sea distinta de la temporal y la confirmación")
    void validaciones() throws Exception {
        UsuarioEntidad usuario = usuarios.crearConClaveTemporal(TEMPORAL);
        Cookie sesion = UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), TEMPORAL);

        assertThat(cambiar(sesion, "Corta-11-ch", "Corta-11-ch"))
                .contains("La contraseña debe tener al menos 12 caracteres");
        assertThat(cambiar(sesion, "x".repeat(65), "x".repeat(65))).contains("La contraseña admite hasta 64 caracteres");
        assertThat(cambiar(sesion, TEMPORAL, TEMPORAL)).contains("La nueva contraseña debe ser distinta de la temporal");
        assertThat(cambiar(sesion, NUEVA, NUEVA + "x")).contains("Las contraseñas no coinciden")
                .doesNotContain(NUEVA);
        mvc.perform(get("/").cookie(sesion)).andExpect(redirectedUrl("/clave"));
    }

    @Test
    @DisplayName("RF-ACC-006: el cambio correcto da acceso, queda auditado y la nueva contraseña sirve para ingresar")
    void cambioCorrecto() throws Exception {
        UsuarioEntidad usuario = usuarios.crearConClaveTemporal(TEMPORAL);
        Cookie sesion = UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), TEMPORAL);

        mvc.perform(post("/clave").cookie(sesion).param("nueva", NUEVA).param("confirmacion", NUEVA).with(csrf()))
                .andExpect(redirectedUrl("/"));

        mvc.perform(get("/").cookie(sesion)).andExpect(status().isOk()).andExpect(view().name("inicio"));
        mvc.perform(get("/clave").cookie(sesion)).andExpect(redirectedUrl("/"));
        Boolean debeCambiar = jdbc.queryForObject("select debe_cambiar_clave from acceso.usuario where id = ?",
                Boolean.class, usuario.getId());
        assertThat(debeCambiar).isFalse();
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId()))
                .filteredOn(e -> e.accion().equals("CAMBIAR_CLAVE"))
                .singleElement()
                .satisfies(e -> {
                    assertThat(e.usuarioId()).isEqualTo(usuario.getId());
                    assertThat(e.despues()).containsOnlyKeys("debeCambiarClave");
                });

        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", NUEVA).with(csrf()))
                .andExpect(redirectedUrl("/"));
        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", TEMPORAL).with(csrf()))
                .andExpect(redirectedUrl("/ingreso"));
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId())).extracting(EventoAuditoria::accion)
                .containsSubsequence("INGRESAR", "CAMBIAR_CLAVE", "INGRESAR");
    }

    @Test
    @DisplayName("El cambio de contraseña exige CSRF y sesión")
    void exigeCsrfYSesion() throws Exception {
        UsuarioEntidad usuario = usuarios.crearConClaveTemporal(TEMPORAL);
        Cookie sesion = UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), TEMPORAL);

        mvc.perform(post("/clave").cookie(sesion).param("nueva", NUEVA).param("confirmacion", NUEVA))
                .andExpect(status().is3xxRedirection());
        Boolean debeCambiar = jdbc.queryForObject("select debe_cambiar_clave from acceso.usuario where id = ?",
                Boolean.class, usuario.getId());
        assertThat(debeCambiar).isTrue();
        mvc.perform(get("/clave")).andExpect(redirectedUrl("/ingreso"));
    }
}
