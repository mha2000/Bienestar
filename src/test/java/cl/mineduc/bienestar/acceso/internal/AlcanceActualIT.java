package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.comun.Alcance;
import cl.mineduc.bienestar.comun.AlcanceActual;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Alcance de los permisos en la sesión (E2-P1.1; RN-028, C-02, D-P4-1, D-E2-P1-1). Cada caso ingresa de verdad y lee
 * la sesión guardada en la base, para comprobar también que el alcance sobrevive a la serialización.
 */
@PruebaIntegracion
class AlcanceActualIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AlcanceActual alcance;

    @Autowired
    FindByIndexNameSessionRepository<? extends Session> sesiones;

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private long region(String codigo) {
        return jdbc.queryForObject("select id from catalogo.region where codigo = ?", Long.class, codigo);
    }

    private void agregarPerfil(String login, String perfil) {
        jdbc.update("insert into acceso.usuario_perfil (usuario_id, perfil_id) select u.id, p.id "
                + "from acceso.usuario u, acceso.perfil p where u.login = ? and p.nombre = ?", login, perfil);
    }

    private void asignarRegion(String login, long region) {
        jdbc.update("update acceso.usuario set region_id = ? where login = ?", region, login);
    }

    /** Ingresa con el usuario y deja como sesión actual la que quedó guardada. */
    private void ingresar(String login) throws Exception {
        assertThat(UsuariosDePrueba.ingresar(mvc, login, UsuariosDePrueba.CLAVE)).isNotNull();
        Session sesion = sesiones.findByPrincipalName(login).values().iterator().next();
        SecurityContext guardado = sesion.getAttribute("SPRING_SECURITY_CONTEXT");
        SecurityContextHolder.setContext(guardado);
    }

    private String crear(String perfil) {
        return UsuariosDePrueba.crearLogin(contexto, perfil);
    }

    @Test
    @DisplayName("P-04: la Jefatura de Bienestar ve, crea y aprueba afiliados en todo el país, pero no los anula")
    void jefatura() throws Exception {
        ingresar(crear("Jefatura de Bienestar"));

        assertThat(alcance.de("AFI", "V")).isEqualTo(Alcance.total());
        assertThat(alcance.de("AFI", "CX")).isEqualTo(Alcance.total());
        assertThat(alcance.de("AFI", "N")).isEqualTo(Alcance.ninguno());
        assertThat(alcance.de("NADA", "V")).isEqualTo(Alcance.ninguno());
    }

    @Test
    @DisplayName("RN-028, C-02: la Coordinación regional ve solo su región; un permiso total de otro módulo sigue total")
    void coordinacion() throws Exception {
        String login = crear("Coordinación regional");
        long valparaiso = region("05");
        asignarRegion(login, valparaiso);
        ingresar(login);

        assertThat(alcance.de("AFI", "V")).isEqualTo(Alcance.regional(valparaiso));
        assertThat(alcance.de("AFI", "M")).isEqualTo(Alcance.ninguno());
        assertThat(alcance.de("CAT", "V")).isEqualTo(Alcance.total());
    }

    @Test
    @DisplayName("RN-028: un alcance regional sin región en el usuario no deja ver nada")
    void coordinacionSinRegion() throws Exception {
        ingresar(crear("Coordinación regional"));

        assertThat(alcance.de("AFI", "V")).isEqualTo(Alcance.ninguno());
    }

    @Test
    @DisplayName("Matriz, regla 3: con varios perfiles, cada acción toma el alcance más amplio que dé alguno")
    void variosPerfiles() throws Exception {
        String login = crear("Coordinación regional");
        asignarRegion(login, region("05"));
        agregarPerfil(login, "Jefe de Finanzas");
        ingresar(login);

        assertThat(alcance.de("AFI", "V")).isEqualTo(Alcance.total());
        assertThat(alcance.de("SCJ", "V")).isEqualTo(Alcance.regional(region("05")));
    }

    @Test
    @DisplayName("D-E2-P1-1: crear con un perfil y aprobar con otro no equivale a crear y aprobar")
    void accionesDePerfilesDistintos() throws Exception {
        String login = crear("Beneficios");
        agregarPerfil(login, "Jefe de Finanzas");
        ingresar(login);

        assertThat(alcance.de("AFI", "C")).isEqualTo(Alcance.total());
        assertThat(alcance.de("AFI", "X")).isEqualTo(Alcance.total());
        assertThat(alcance.de("AFI", "CX")).isEqualTo(Alcance.ninguno());
    }

    @Test
    @DisplayName("Sin sesión no hay alcance")
    void sinSesion() {
        SecurityContextHolder.clearContext();

        assertThat(alcance.de("AFI", "V")).isEqualTo(Alcance.ninguno());
    }

    @Test
    @DisplayName("El alcance propio (fase 2) no abre nada; hay que indicar al menos una acción")
    void propioYSinAcciones() {
        CuentaUsuario cuenta = new CuentaUsuario(1L, "inventado", "Nombre Inventado", null, true, false, false,
                List.of(), Set.of(), List.of(new PermisoDeSesion("AFI", "V", "P")), 5L);

        assertThat(cuenta.alcanceDe("AFI", "V")).isEqualTo(Alcance.ninguno());
        assertThatThrownBy(() -> cuenta.alcanceDe("AFI", "")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cuenta.alcanceDe("AFI", null)).isInstanceOf(IllegalArgumentException.class);
    }
}
