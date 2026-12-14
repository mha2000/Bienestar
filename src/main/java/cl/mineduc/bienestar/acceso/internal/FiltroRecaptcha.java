package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.acceso.internal.VerificadorRecaptcha.Resultado;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Verifica reCAPTCHA antes de comprobar la contraseña (CLAUDE.md):
 * <ul>
 *   <li>válido: sigue;</li>
 *   <li>inválido o ausente: rechaza;</li>
 *   <li>puntaje bajo: rechaza y la sesión no puede reintentar antes de 30 segundos;</li>
 *   <li>Google no responde: sigue con la contraseña y el límite de intentos, y genera la alerta (D-P3-3).</li>
 * </ul>
 * Un rechazo de reCAPTCHA no suma intentos fallidos de clave (D-P3-5).
 */
class FiltroRecaptcha extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(FiltroRecaptcha.class);

    static final String PARAMETRO_TOKEN = "recaptcha";
    static final String ATRIBUTO_REINTENTO = FiltroRecaptcha.class.getName() + ".reintentoDesde";
    static final Duration ESPERA = Duration.ofSeconds(30);

    private final VerificadorRecaptcha verificador;
    private final AuthenticationFailureHandler fallo;
    private final RegistroIngresos registro;
    private final Clock reloj;

    FiltroRecaptcha(VerificadorRecaptcha verificador, AuthenticationFailureHandler fallo, RegistroIngresos registro,
            Clock reloj) {
        this.verificador = verificador;
        this.fallo = fallo;
        this.registro = registro;
        this.reloj = reloj;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equals(request.getMethod())
                && (request.getContextPath() + ManejadoresIngreso.RUTA_INGRESO).equals(request.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain cadena)
            throws ServletException, IOException {
        HttpSession sesion = request.getSession();
        Instant ahora = reloj.instant();
        if (sesion.getAttribute(ATRIBUTO_REINTENTO) instanceof Instant desde && ahora.isBefore(desde)) {
            fallo.onAuthenticationFailure(request, response, new RecaptchaRechazado("Reintento antes de tiempo", true));
            return;
        }

        Resultado resultado = verificador.verificar(request.getParameter(PARAMETRO_TOKEN));
        switch (resultado) {
            case VALIDO -> cadena.doFilter(request, response);
            case NO_DISPONIBLE -> {
                LOG.atError().addKeyValue("evento", "RECAPTCHA_NO_DISPONIBLE")
                        .log("Google reCAPTCHA no responde: se permite el ingreso con contraseña y límite de intentos");
                registro.alertaRecaptcha();
                cadena.doFilter(request, response);
            }
            case PUNTAJE_BAJO -> {
                sesion.setAttribute(ATRIBUTO_REINTENTO, ahora.plus(ESPERA));
                fallo.onAuthenticationFailure(request, response, new RecaptchaRechazado("Puntaje bajo", true));
            }
            case INVALIDO -> fallo.onAuthenticationFailure(request, response,
                    new RecaptchaRechazado("Respuesta inválida", false));
        }
    }
}
