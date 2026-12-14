package cl.mineduc.bienestar.acceso.internal;

import java.io.Serial;
import org.springframework.security.core.AuthenticationException;

/** reCAPTCHA rechazó el ingreso: respuesta inválida, token ausente o puntaje bajo. */
class RecaptchaRechazado extends AuthenticationException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final boolean debeEsperar;

    /** @param debeEsperar verdadero con puntaje bajo: se puede reintentar recién en 30 segundos */
    RecaptchaRechazado(String detalle, boolean debeEsperar) {
        super(detalle);
        this.debeEsperar = debeEsperar;
    }

    boolean debeEsperar() {
        return debeEsperar;
    }
}
