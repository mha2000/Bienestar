package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.acceso.internal.RegistroIngresos.Motivo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.SessionFlashMapManager;

/** Qué pasa después de un ingreso correcto, fallido o de la salida. */
final class ManejadoresIngreso {

    static final String PARAMETRO_USUARIO = "usuario";
    static final String PARAMETRO_CLAVE = "clave";
    static final String RUTA_INGRESO = "/ingreso";

    /** Atributos de un solo uso que recibe la pantalla de ingreso después de un fallo. */
    static final String FLASH_ERROR = "errorIngreso";
    static final String FLASH_USUARIO = "usuarioEscrito";
    static final String FLASH_ESPERAR = "esperarReintento";

    private ManejadoresIngreso() {
    }

    static class Exito extends SavedRequestAwareAuthenticationSuccessHandler {

        private final RegistroIngresos registro;

        Exito(RegistroIngresos registro) {
            this.registro = registro;
            setDefaultTargetUrl("/");
        }

        @Override
        public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                Authentication autenticacion) throws IOException, jakarta.servlet.ServletException {
            CuentaUsuario cuenta = (CuentaUsuario) autenticacion.getPrincipal();
            registro.exito(cuenta.getId());
            if (cuenta.isDebeCambiarClave()) {
                // RF-ACC-006: nada más hasta cambiar la contraseña temporal
                clearAuthenticationAttributes(request);
                getRedirectStrategy().sendRedirect(request, response, ClaveControlador.RUTA);
                return;
            }
            super.onAuthenticationSuccess(request, response, autenticacion);
        }
    }

    static class Fallo implements AuthenticationFailureHandler {

        private final RegistroIngresos registro;
        private final SessionFlashMapManager flash = new SessionFlashMapManager();

        Fallo(RegistroIngresos registro) {
            this.registro = registro;
        }

        @Override
        public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                AuthenticationException excepcion) throws IOException {
            String login = request.getParameter(PARAMETRO_USUARIO);
            registro.fallo(login, motivo(excepcion));

            FlashMap atributos = new FlashMap();
            atributos.put(FLASH_ERROR, true);
            atributos.put(FLASH_ESPERAR, excepcion instanceof RecaptchaRechazado rechazo && rechazo.debeEsperar());
            if (login != null) {
                atributos.put(FLASH_USUARIO, login.length() > 60 ? login.substring(0, 60) : login);
            }
            atributos.setTargetRequestPath(request.getContextPath() + RUTA_INGRESO);
            flash.saveOutputFlashMap(atributos, request, response);
            response.sendRedirect(request.getContextPath() + RUTA_INGRESO);
        }

        static Motivo motivo(AuthenticationException excepcion) {
            return switch (excepcion) {
                case RecaptchaRechazado r -> Motivo.RECAPTCHA_RECHAZADO;
                case BadCredentialsException b -> Motivo.CLAVE_INCORRECTA;
                case LockedException l -> Motivo.CUENTA_BLOQUEADA;
                case DisabledException d -> Motivo.CUENTA_DESHABILITADA;
                default -> Motivo.OTRO;
            };
        }
    }

    static class Salida implements LogoutHandler {

        private final RegistroIngresos registro;

        Salida(RegistroIngresos registro) {
            this.registro = registro;
        }

        @Override
        public void logout(HttpServletRequest request, HttpServletResponse response, Authentication autenticacion) {
            if (autenticacion != null && autenticacion.getPrincipal() instanceof CuentaUsuario cuenta) {
                registro.salida(cuenta.getId());
            }
        }
    }
}
