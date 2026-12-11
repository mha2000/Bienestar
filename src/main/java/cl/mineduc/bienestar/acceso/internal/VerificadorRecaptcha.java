package cl.mineduc.bienestar.acceso.internal;

/** Verifica el token de reCAPTCHA v3 del formulario de ingreso. */
public interface VerificadorRecaptcha {

    /** Resultado de la verificación. Solo el servidor decide que Google no responde. */
    enum Resultado {
        /** Token válido, acción correcta y puntaje suficiente. */
        VALIDO,
        /** Token inválido, ausente, vencido o de otra acción: se rechaza. */
        INVALIDO,
        /** Puntaje bajo el mínimo: se rechaza y se puede reintentar en 30 segundos. */
        PUNTAJE_BAJO,
        /** Google no respondió (error de red, tiempo agotado o error 5xx): se sigue con la contraseña y se alerta. */
        NO_DISPONIBLE
    }

    Resultado verificar(String token);
}
