package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.acceso.Permiso;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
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
                usuario.nombresDePerfiles(), autorizaciones(usuario));
    }

    /** Unión de los permisos de todos los perfiles del usuario (matriz, regla 3). */
    static Set<String> autorizaciones(UsuarioEntidad usuario) {
        Set<String> autorizaciones = new HashSet<>();
        for (PerfilEntidad perfil : usuario.getPerfiles()) {
            for (PermisoModulo permiso : perfil.getPermisos()) {
                for (Permiso accion : permiso.permisos()) {
                    autorizaciones.add(accion.autorizacion(permiso.moduloCodigo()));
                }
            }
        }
        return autorizaciones;
    }
}
