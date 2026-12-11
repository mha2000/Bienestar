package cl.mineduc.bienestar;

import cl.mineduc.bienestar.acceso.internal.CuentaUsuario;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContext;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

/** Ejecuta la prueba con una sesión del usuario inventado {@link ConfiguracionPruebas#USUARIO_PRUEBA}. */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
@WithSecurityContext(factory = ComoUsuarioDePrueba.Fabrica.class)
public @interface ComoUsuarioDePrueba {

    class Fabrica implements WithSecurityContextFactory<ComoUsuarioDePrueba> {

        @Override
        public SecurityContext createSecurityContext(ComoUsuarioDePrueba anotacion) {
            CuentaUsuario cuenta = new CuentaUsuario(ConfiguracionPruebas.USUARIO_PRUEBA, "usuario.prueba",
                    "Usuario de prueba", null, true, false, false, List.of("Administrador"));
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(cuenta, null,
                    cuenta.getAuthorities()));
            return contexto;
        }
    }
}
