package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import jakarta.servlet.http.Cookie;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

@PruebaIntegracion
class SesionIT {

    @Autowired
    MockMvc mvc;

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

    @Test
    @DisplayName("La sesión expira tras 30 minutos sin actividad")
    void treintaMinutos() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();

        UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), UsuariosDePrueba.CLAVE);

        Integer segundos = jdbc.queryForObject(
                "select max_inactive_interval from sesion.spring_session where principal_name = ?", Integer.class,
                usuario.getLogin());
        assertThat(segundos).isEqualTo(1800);
    }

    @Test
    @DisplayName("Las pantallas con sesión traen el aviso de expiración con la duración de la sesión")
    void avisoEnPantallas() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        Cookie sesion = UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), UsuariosDePrueba.CLAVE);

        mvc.perform(get("/").cookie(sesion))
                .andExpect(content().string(Matchers.containsString("id=\"aviso-sesion\"")))
                .andExpect(content().string(Matchers.containsString("data-segundos=\"1800\"")))
                .andExpect(content().string(Matchers.containsString("Su sesión está por expirar")));
    }

    @Test
    @DisplayName("«Continuar» renueva la sesión; sin sesión no responde 204")
    void continuar() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        Cookie sesion = UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), UsuariosDePrueba.CLAVE);
        Long antes = jdbc.queryForObject("select last_access_time from sesion.spring_session where principal_name = ?",
                Long.class, usuario.getLogin());
        Thread.sleep(20);

        mvc.perform(post("/sesion/continuar").cookie(sesion).with(csrf())).andExpect(status().isNoContent());

        Long despues = jdbc.queryForObject(
                "select last_access_time from sesion.spring_session where principal_name = ?", Long.class,
                usuario.getLogin());
        assertThat(despues).isGreaterThan(antes);
        mvc.perform(post("/sesion/continuar").with(csrf())).andExpect(redirectedUrl("/ingreso"));
        mvc.perform(post("/sesion/continuar").cookie(sesion)).andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("Con la sesión expirada, vuelve a PT-01 con el aviso de sesión expirada")
    void sesionExpirada() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        Cookie sesion = UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), UsuariosDePrueba.CLAVE);
        jdbc.update("delete from sesion.spring_session where principal_name = ?", usuario.getLogin());

        mvc.perform(get("/").cookie(sesion)).andExpect(redirectedUrl("/ingreso?expirada"));
        mvc.perform(get("/ingreso").param("expirada", ""))
                .andExpect(content().string(Matchers.containsString("Su sesión expiró. Ingrese nuevamente.")));
    }
}
