package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

@PruebaIntegracion
class IngresoIT {

    private static final String MENSAJE = "No fue posible ingresar";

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

    private MvcResult intentar(String login, String clave) throws Exception {
        return mvc.perform(post("/ingreso").param("usuario", login).param("clave", clave).with(csrf())).andReturn();
    }

    /** Sigue la redirección a PT-01 con la sesión del intento y devuelve el HTML. */
    private String pantallaDespuesDe(MvcResult intento) throws Exception {
        Cookie sesion = intento.getResponse().getCookie(UsuariosDePrueba.SESION);
        var solicitud = get("/ingreso");
        if (sesion != null) {
            solicitud.cookie(sesion);
        }
        return mvc.perform(solicitud).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private long fallosAuditados(String motivo) {
        return jdbc.queryForObject("""
                select count(*) from auditoria.evento
                where accion = 'INGRESO_FALLIDO' and despues ->> 'motivo' = ?
                """, Long.class, motivo);
    }

    @Test
    @DisplayName("RF-ACC-001: con la contraseña correcta ingresa, ve el inicio y queda auditado")
    void ingresoCorrecto() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();

        MvcResult intento = intentar(usuario.getLogin(), UsuariosDePrueba.CLAVE);

        assertThat(intento.getResponse().getRedirectedUrl()).isEqualTo("/");
        Cookie sesion = intento.getResponse().getCookie(UsuariosDePrueba.SESION);
        mvc.perform(get("/").cookie(sesion))
                .andExpect(status().isOk())
                .andExpect(view().name("inicio"))
                .andExpect(content().string(Matchers.containsString(usuario.getNombre())));
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId()))
                .extracting(EventoAuditoria::accion).contains("INGRESAR");
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId()))
                .filteredOn(e -> e.accion().equals("INGRESAR"))
                .allSatisfy(e -> assertThat(e.usuarioId()).isEqualTo(usuario.getId()));
    }

    @Test
    @DisplayName("RF-ACC-001: clave incorrecta, usuario inexistente o inactivo muestran el mismo mensaje")
    void mismoMensaje() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        UsuarioEntidad inactivo = usuarios.crear();
        usuarios.desactivar(inactivo);
        long desconocidosAntes = fallosAuditados("USUARIO_DESCONOCIDO");

        MvcResult claveMala = intentar(usuario.getLogin(), "Clave-Incorrecta-Inventada");
        MvcResult inexistente = intentar("no.existe.inventado", "Clave-Incorrecta-Inventada");
        MvcResult deshabilitado = intentar(inactivo.getLogin(), UsuariosDePrueba.CLAVE);

        for (MvcResult intento : new MvcResult[] {claveMala, inexistente, deshabilitado}) {
            assertThat(intento.getResponse().getRedirectedUrl()).isEqualTo("/ingreso");
            String html = pantallaDespuesDe(intento);
            assertThat(html).contains(MENSAJE).doesNotContain("bloquead").doesNotContain("no existe");
        }
        assertThat(pantallaDespuesDe(claveMala)).doesNotContain(usuario.getLogin());
        assertThat(fallosAuditados("USUARIO_DESCONOCIDO")).isEqualTo(desconocidosAntes + 1);
        assertThat(auditoria.buscarPorEntidad("usuario", inactivo.getId()))
                .anySatisfy(e -> assertThat(e.despues()).containsEntry("motivo", "CUENTA_DESHABILITADA"));
    }

    @Test
    @DisplayName("RF-ACC-001: tras un fallo, la pantalla conserva el usuario escrito y nunca la contraseña")
    void conservaUsuario() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();

        MvcResult intento = intentar(usuario.getLogin(), "Clave-Incorrecta-Inventada");
        String html = mvc.perform(get("/ingreso").cookie(intento.getResponse().getCookie(UsuariosDePrueba.SESION))
                        .flashAttr(ManejadoresIngreso.FLASH_USUARIO, usuario.getLogin())
                        .flashAttr(ManejadoresIngreso.FLASH_ERROR, true))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("value=\"" + usuario.getLogin() + "\"").doesNotContain("Clave-Incorrecta-Inventada");
    }

    @Test
    @DisplayName("RN-039: al tercer fallo la cuenta se bloquea 15 minutos, aun con la clave correcta")
    void bloqueoAlTercerFallo() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();

        intentar(usuario.getLogin(), "Clave-Incorrecta-1");
        intentar(usuario.getLogin(), "Clave-Incorrecta-2");
        assertThat(usuarios.intentos(usuario)).isEqualTo(2);
        intentar(usuario.getLogin(), "Clave-Incorrecta-3");

        Instant hasta = usuarios.bloqueadoHasta(usuario);
        assertThat(hasta).isBetween(Instant.now().plus(Duration.ofMinutes(14)), Instant.now().plus(Duration.ofMinutes(16)));
        assertThat(usuarios.intentos(usuario)).isZero();
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId()))
                .extracting(EventoAuditoria::accion).contains("BLOQUEAR");

        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", UsuariosDePrueba.CLAVE)
                        .with(csrf()))
                .andExpect(redirectedUrl("/ingreso"))
                .andExpect(unauthenticated());
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId()))
                .anySatisfy(e -> assertThat(e.despues()).containsEntry("motivo", "CUENTA_BLOQUEADA"));
    }

    @Test
    @DisplayName("RN-039: pasado el bloqueo ingresa, y al ingresar bien el contador vuelve a cero")
    void desbloqueoYReinicio() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        for (int i = 0; i < 3; i++) {
            intentar(usuario.getLogin(), "Clave-Incorrecta-" + i);
        }
        usuarios.terminarBloqueo(usuario);
        intentar(usuario.getLogin(), "Clave-Incorrecta-4");
        assertThat(usuarios.intentos(usuario)).isEqualTo(1);

        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", UsuariosDePrueba.CLAVE)
                        .with(csrf()))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated());

        assertThat(usuarios.intentos(usuario)).isZero();
        assertThat(usuarios.bloqueadoHasta(usuario)).isNull();
    }

    @Test
    @DisplayName("El ingreso exige el token CSRF: sin él se rechaza como sesión expirada y no ingresa")
    void exigeCsrf() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();

        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", UsuariosDePrueba.CLAVE))
                .andExpect(redirectedUrl("/ingreso?expirada"))
                .andExpect(unauthenticated());
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId())).isEmpty();
    }

    @Test
    @DisplayName("Sin sesión, toda pantalla lleva a PT-01; los recursos estáticos son públicos")
    void sinSesion() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/ingreso"));
        mvc.perform(get("/ingreso"))
                .andExpect(status().isOk())
                .andExpect(view().name("acceso/ingreso"))
                .andExpect(header().string("Content-Security-Policy", ConfiguracionSeguridad.CSP));
        mvc.perform(get("/css/bienestar.css")).andExpect(status().isOk());
        mvc.perform(get("/img/logo-mineduc.svg")).andExpect(status().isOk());
        mvc.perform(get("/webjars/bootstrap/css/bootstrap.min.css")).andExpect(status().isOk());
        mvc.perform(get("/webjars/bootstrap-icons/font/bootstrap-icons.min.css")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("RF-ACC-005: cerrar sesión la invalida y queda auditado")
    void salida() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();
        Cookie sesion = UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), UsuariosDePrueba.CLAVE);

        mvc.perform(get("/ingreso").cookie(sesion)).andExpect(redirectedUrl("/"));
        mvc.perform(post("/salir").cookie(sesion).with(csrf())).andExpect(redirectedUrl("/ingreso?salida"));

        // El navegador borra la cookie al salir; si se reenvía la antigua, la sesión ya no existe
        mvc.perform(get("/").cookie(sesion)).andExpect(redirectedUrl("/ingreso?expirada"));
        mvc.perform(get("/ingreso").param("salida", "")).andExpect(content().string(Matchers.containsString("Cerró su sesión")));
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId()))
                .extracting(EventoAuditoria::accion).containsSubsequence("INGRESAR", "SALIR");
    }

    @Test
    @DisplayName("La sesión queda guardada en PostgreSQL (A-4)")
    void sesionEnBaseDeDatos() throws Exception {
        UsuarioEntidad usuario = usuarios.crear();

        UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), UsuariosDePrueba.CLAVE);

        Integer sesiones = jdbc.queryForObject("select count(*) from sesion.spring_session where principal_name = ?",
                Integer.class, usuario.getLogin());
        assertThat(sesiones).isEqualTo(1);
    }
}
