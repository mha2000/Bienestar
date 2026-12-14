package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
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
class MenuIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    UsuarioRepositorio usuarioRepositorio;

    @Autowired
    PerfilRepositorio perfilRepositorio;

    @Autowired
    PasswordEncoder codificador;

    @Autowired
    TransactionTemplate transaccion;

    @Autowired
    JdbcTemplate jdbc;

    UsuariosDePrueba usuarios;

    @BeforeEach
    void preparar() {
        usuarios = new UsuariosDePrueba(usuarioRepositorio, perfilRepositorio, codificador, transaccion, jdbc);
    }

    private Cookie ingresar(String perfil) throws Exception {
        UsuarioEntidad usuario = usuarios.crear(perfil);
        return UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), UsuariosDePrueba.CLAVE);
    }

    private String inicio(Cookie sesion) throws Exception {
        return mvc.perform(get("/").cookie(sesion)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
    }

    @Test
    @DisplayName("RF-ACC-001: el Administrador y la Jefatura de Bienestar ven Administración en el menú")
    void conPermisoDeAcc() throws Exception {
        for (String perfil : new String[] {"Administrador", "Jefatura de Bienestar"}) {
            String html = inicio(ingresar(perfil));
            assertThat(html).as(perfil).contains("Administración", "href=\"/usuarios\"", "href=\"/perfiles\"");
        }
    }

    @Test
    @DisplayName("RF-ACC-001: Beneficios, Finanzas y Jefe de Finanzas no ven Administración")
    void sinPermisoDeAcc() throws Exception {
        for (String perfil : new String[] {"Beneficios", "Finanzas", "Jefe de Finanzas"}) {
            String html = inicio(ingresar(perfil));
            assertThat(html).as(perfil).contains("Inicio").doesNotContain("Administración", "href=\"/usuarios\"");
        }
    }

    @Test
    @DisplayName("P-01: entrar directo a Usuarios o Perfiles sin permiso responde 403, aunque no esté en el menú")
    void accesoDirectoSinPermiso() throws Exception {
        Cookie sesion = ingresar("Beneficios");

        mvc.perform(get("/usuarios").cookie(sesion)).andExpect(status().isForbidden());
        mvc.perform(get("/perfiles/1").cookie(sesion)).andExpect(status().isForbidden());
    }
}
