package cl.mineduc.bienestar.acceso.internal;

import java.time.Instant;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Carga la cuenta de un usuario para Spring Security. */
@Service
class CuentasDeUsuario implements UserDetailsService {

    private final UsuarioRepositorio usuarios;

    CuentasDeUsuario(UsuarioRepositorio usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String login) {
        return usuarios.findByLogin(login)
                .map(usuario -> aCuenta(usuario, Instant.now()))
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no registrado"));
    }

    static CuentaUsuario aCuenta(UsuarioEntidad usuario, Instant ahora) {
        return new CuentaUsuario(usuario.getId(), usuario.getLogin(), usuario.getNombre(), usuario.getClaveHash(),
                usuario.estaHabilitado(), usuario.estaBloqueado(ahora), usuario.isDebeCambiarClave(),
                usuario.nombresDePerfiles());
    }
}
