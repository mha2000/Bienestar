package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import java.sql.Types;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Contador de intentos, bloqueo (RN-039) y auditoría de ingresos (RF-ACC-005). El contador se actualiza con una
 * sola sentencia SQL, para que funcione igual con varias réplicas.
 */
@Service
class RegistroIngresos {

    static final int MAXIMO_INTENTOS = 3;
    static final Duration DURACION_BLOQUEO = Duration.ofMinutes(15);

    private static final String MODULO = "acceso";
    private static final String ENTIDAD = "usuario";

    /** Motivos de un ingreso fallido, solo para la auditoría; el usuario siempre ve el mismo mensaje. */
    enum Motivo {
        CLAVE_INCORRECTA, CUENTA_BLOQUEADA, CUENTA_DESHABILITADA, USUARIO_DESCONOCIDO, RECAPTCHA_RECHAZADO, OTRO
    }

    private final JdbcClient jdbc;
    private final Auditoria auditoria;

    RegistroIngresos(JdbcClient jdbc, Auditoria auditoria) {
        this.jdbc = jdbc;
        this.auditoria = auditoria;
    }

    @Transactional
    public void exito(long usuarioId) {
        jdbc.sql("""
                update acceso.usuario set intentos_fallidos = 0, bloqueado_hasta = null
                where id = :id and (intentos_fallidos <> 0 or bloqueado_hasta is not null)
                """)
                .param("id", usuarioId)
                .update();
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, usuarioId, "INGRESAR", null, null));
    }

    /**
     * Registra un fallo. Si fue por contraseña incorrecta de un usuario existente, suma un intento y, al tercero,
     * bloquea la cuenta 15 minutos y deja el contador en cero para el período siguiente.
     */
    @Transactional
    public void fallo(String login, Motivo motivo) {
        Optional<Long> usuarioId = login == null ? Optional.empty() : jdbc.sql(
                        "select id from acceso.usuario where login = :login")
                .param("login", login)
                .query(Long.class)
                .optional();
        Motivo registrado = usuarioId.isEmpty() && motivo == Motivo.CLAVE_INCORRECTA ? Motivo.USUARIO_DESCONOCIDO : motivo;

        // Sin el texto escrito: en el campo de usuario podría ir una contraseña tecleada por error (D-P3-5)
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, usuarioId.orElse(null), "INGRESO_FALLIDO", null,
                Map.of("motivo", registrado.name())));

        if (usuarioId.isPresent() && registrado == Motivo.CLAVE_INCORRECTA) {
            sumarIntento(usuarioId.get());
        }
    }

    /** D-P3-3: Google no respondió; se deja constancia junto al log de alerta. */
    @Transactional
    public void alertaRecaptcha() {
        auditoria.registrar(new NuevoEvento(MODULO, "recaptcha", null, "ALERTA_RECAPTCHA", null,
                Map.of("motivo", "NO_DISPONIBLE")));
    }

    @Transactional
    public void salida(long usuarioId) {
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, usuarioId, "SALIR", null, null));
    }

    private void sumarIntento(long usuarioId) {
        Instant hasta = Instant.now().plus(DURACION_BLOQUEO).truncatedTo(ChronoUnit.MICROS);
        boolean bloqueado = jdbc.sql("""
                update acceso.usuario
                set intentos_fallidos = case when intentos_fallidos + 1 >= :maximo then 0
                                             else intentos_fallidos + 1 end,
                    bloqueado_hasta = case when intentos_fallidos + 1 >= :maximo then :hasta
                                           else bloqueado_hasta end
                where id = :id
                returning coalesce(bloqueado_hasta = :hasta, false)
                """)
                .param("maximo", MAXIMO_INTENTOS)
                .param("hasta", OffsetDateTime.ofInstant(hasta, ZoneOffset.UTC), Types.TIMESTAMP_WITH_TIMEZONE)
                .param("id", usuarioId)
                .query(Boolean.class)
                .single();
        if (bloqueado) {
            auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, usuarioId, "BLOQUEAR", null,
                    Map.of("bloqueadoHasta", hasta.toString(), "intentos", MAXIMO_INTENTOS)));
        }
    }
}
