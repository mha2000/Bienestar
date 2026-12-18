package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.comun.Alcance;
import cl.mineduc.bienestar.comun.AlcanceActual;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** El alcance es el de la cuenta guardada en la sesión; sin sesión, ninguno. */
@Component
class AlcanceActualDeSesion implements AlcanceActual {

    @Override
    public Alcance de(String modulo, String acciones) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof CuentaUsuario cuenta) {
            return cuenta.alcanceDe(modulo, acciones);
        }
        return Alcance.ninguno();
    }
}
