package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** RF-ACC-006: cambio de la contraseña temporal. La auditoría nunca guarda claves ni hashes. */
@Service
class CambioClaveServicio {

    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder codificador;
    private final Auditoria auditoria;

    CambioClaveServicio(UsuarioRepositorio usuarios, PasswordEncoder codificador, Auditoria auditoria) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public Map<String, String> validar(long usuarioId, String nueva, String confirmacion) {
        UsuarioEntidad usuario = usuarios.findById(usuarioId).orElseThrow();
        return ReglasClave.validar(nueva, confirmacion,
                texto -> usuario.getClaveHash() != null && codificador.matches(texto, usuario.getClaveHash()));
    }

    /** @return la cuenta actualizada, para renovar la sesión */
    @Transactional
    public CuentaUsuario cambiar(long usuarioId, String nueva) {
        UsuarioEntidad usuario = usuarios.findById(usuarioId).orElseThrow();
        Instant ahora = Instant.now().truncatedTo(ChronoUnit.MICROS);
        usuario.cambiarClave(codificador.encode(nueva), usuarioId, ahora);
        usuarios.saveAndFlush(usuario);
        auditoria.registrar(new NuevoEvento("acceso", "usuario", usuarioId, "CAMBIAR_CLAVE",
                Map.of("debeCambiarClave", true), Map.of("debeCambiarClave", false)));
        CuentaUsuario cuenta = CuentasDeUsuario.aCuenta(usuario, ahora);
        cuenta.eraseCredentials();
        return cuenta;
    }
}
