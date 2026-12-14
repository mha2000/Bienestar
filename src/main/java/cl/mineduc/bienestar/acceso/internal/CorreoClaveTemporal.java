package cl.mineduc.bienestar.acceso.internal;

/**
 * Envía la contraseña temporal al correo institucional del usuario (D-P4-4, INT-03). La contraseña solo va en el
 * correo: no se guarda en texto, no se audita y no se registra en los logs.
 */
public interface CorreoClaveTemporal {

    /**
     * @throws CorreoNoEnviadoException si el servidor de correo no acepta el mensaje
     */
    void enviar(String destinatario, String nombre, String login, String claveTemporal);

    /** No fue posible enviar el correo; la operación que lo pidió se revierte. */
    class CorreoNoEnviadoException extends RuntimeException {

        public CorreoNoEnviadoException(Throwable causa) {
            super("No fue posible enviar el correo; intente nuevamente", causa);
        }
    }
}
