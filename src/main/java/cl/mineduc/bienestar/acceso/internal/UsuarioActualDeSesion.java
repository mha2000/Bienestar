package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.auditoria.UsuarioActual;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** El usuario que opera es el de la sesión; sin sesión, la operación queda como del sistema. */
@Component
class UsuarioActualDeSesion implements UsuarioActual {

    @Override
    public Optional<Long> id() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof CuentaUsuario cuenta) {
            return Optional.of(cuenta.getId());
        }
        return Optional.empty();
    }
}
