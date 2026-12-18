package cl.mineduc.bienestar.acceso.internal;

import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Crea usuarios inventados para las pruebas de ingreso. Cada uno tiene un login distinto. */
public final class UsuariosDePrueba {

    public static final String CLAVE = "Clave-Inventada-Correcta-1";
    public static final String SESION = "SESSION";

    private final UsuarioRepositorio usuarios;
    private final PerfilRepositorio perfiles;
    private final PasswordEncoder codificador;
    private final TransactionTemplate transaccion;
    private final JdbcTemplate jdbc;

    public UsuariosDePrueba(UsuarioRepositorio usuarios, PerfilRepositorio perfiles, PasswordEncoder codificador,
            TransactionTemplate transaccion, JdbcTemplate jdbc) {
        this.usuarios = usuarios;
        this.perfiles = perfiles;
        this.codificador = codificador;
        this.transaccion = transaccion;
        this.jdbc = jdbc;
    }

    /** Usuario activo y aprobado, con contraseña definitiva {@link #CLAVE} y perfil Beneficios. */
    public UsuarioEntidad crear() {
        return crear("Beneficios");
    }

    /** Usuario activo y aprobado, con contraseña definitiva {@link #CLAVE} y el perfil indicado. */
    public UsuarioEntidad crear(String perfil) {
        UsuarioEntidad usuario = crearConClaveTemporal(CLAVE, perfil);
        jdbc.update("update acceso.usuario set debe_cambiar_clave = false where id = ?", usuario.getId());
        return usuario;
    }

    public UsuarioEntidad crearConClaveTemporal(String claveTemporal) {
        return crearConClaveTemporal(claveTemporal, "Beneficios");
    }

    public UsuarioEntidad crearConClaveTemporal(String claveTemporal, String perfil) {
        String login = "prueba." + ThreadLocalRandom.current().nextInt(1_000_000, 9_999_999);
        return transaccion.execute(estado -> {
            UsuarioEntidad usuario = UsuarioEntidad.nuevoAprobado(login, "Persona Inventada " + login,
                    codificador.encode(claveTemporal), Instant.now().truncatedTo(ChronoUnit.MICROS), null);
            usuario.agregarPerfil(perfiles.findByNombre(perfil).orElseThrow());
            return usuarios.saveAndFlush(usuario);
        });
    }

    public void desactivar(UsuarioEntidad usuario) {
        jdbc.update("update acceso.usuario set activo = false where id = ?", usuario.getId());
    }

    public int intentos(UsuarioEntidad usuario) {
        return jdbc.queryForObject("select intentos_fallidos from acceso.usuario where id = ?", Integer.class,
                usuario.getId());
    }

    public Instant bloqueadoHasta(UsuarioEntidad usuario) {
        java.sql.Timestamp hasta = jdbc.queryForObject("select bloqueado_hasta from acceso.usuario where id = ?",
                java.sql.Timestamp.class, usuario.getId());
        return hasta == null ? null : hasta.toInstant();
    }

    public void terminarBloqueo(UsuarioEntidad usuario) {
        jdbc.update("update acceso.usuario set bloqueado_hasta = now() - interval '1 second' where id = ?",
                usuario.getId());
    }

    /**
     * Ingresa con un usuario nuevo del perfil indicado y devuelve la cookie de su sesión. Lo usan las pruebas de
     * pantallas de otros módulos, que no ven los repositorios de acceso.
     */
    public static Cookie ingresarComo(ApplicationContext contexto, MockMvc mvc, String perfil) throws Exception {
        return ingresar(mvc, crearLogin(contexto, perfil), CLAVE);
    }

    /** Crea un usuario activo del perfil indicado, con contraseña {@link #CLAVE}, y devuelve su nombre de usuario. */
    public static String crearLogin(ApplicationContext contexto, String perfil) {
        UsuariosDePrueba usuarios = new UsuariosDePrueba(contexto.getBean(UsuarioRepositorio.class),
                contexto.getBean(PerfilRepositorio.class), contexto.getBean(PasswordEncoder.class),
                contexto.getBean(TransactionTemplate.class), contexto.getBean(JdbcTemplate.class));
        return usuarios.crear(perfil).getLogin();
    }

    /**
     * Crea un usuario con los perfiles y la región indicados, y lo deja como usuario de la sesión actual, con sus
     * permisos y su alcance. Lo usan las pruebas de servicios de otros módulos; la prueba limpia la sesión al terminar.
     */
    public static void comenzarSesion(ApplicationContext contexto, Long regionId, String... perfiles) {
        String login = crearLogin(contexto, perfiles[0]);
        JdbcTemplate jdbc = contexto.getBean(JdbcTemplate.class);
        for (int i = 1; i < perfiles.length; i++) {
            jdbc.update("insert into acceso.usuario_perfil (usuario_id, perfil_id) select u.id, p.id "
                    + "from acceso.usuario u, acceso.perfil p where u.login = ? and p.nombre = ?", login, perfiles[i]);
        }
        if (regionId != null) {
            jdbc.update("update acceso.usuario set region_id = ? where login = ?", regionId, login);
        }
        UserDetails cuenta = contexto.getBean(CuentasDeUsuario.class).loadUserByUsername(login);
        SecurityContext sesion = SecurityContextHolder.createEmptyContext();
        sesion.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(cuenta, null, cuenta.getAuthorities()));
        SecurityContextHolder.setContext(sesion);
    }

    /** Ingresa y devuelve la cookie de la sesión nueva. */
    public static Cookie ingresar(MockMvc mvc, String login, String clave) throws Exception {
        MvcResult resultado = mvc.perform(post("/ingreso").param("usuario", login).param("clave", clave).with(csrf()))
                .andReturn();
        return resultado.getResponse().getCookie(SESION);
    }
}
