package cl.mineduc.bienestar.acceso.internal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Envío por SMTP; servidor y remitente se configuran por ambiente (.env en desarrollo, Vault en los demás). */
@Component
class CorreoSmtp implements CorreoClaveTemporal {

    private final JavaMailSender correo;
    private final String remitente;

    CorreoSmtp(JavaMailSender correo, @Value("${bienestar.correo.remitente}") String remitente) {
        this.correo = correo;
        this.remitente = remitente == null || remitente.isBlank() ? "bienestar@localhost" : remitente.strip();
    }

    @Override
    public void enviar(String destinatario, String nombre, String login, String claveTemporal) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(destinatario);
        mensaje.setSubject("Sistema de Bienestar: contraseña temporal");
        mensaje.setText(String.join("\n",
                "Estimado(a) " + nombre + ":",
                "",
                "Su nombre de usuario en el Sistema de Bienestar es: " + login,
                "Su contraseña temporal es: " + claveTemporal,
                "",
                "Al ingresar, el sistema le pedirá cambiarla por una de al menos 12 caracteres.",
                "Si no esperaba este correo, avise al Administrador del sistema.",
                "",
                "Servicio de Bienestar, Ministerio de Educación"));
        try {
            correo.send(mensaje);
        } catch (MailException e) {
            throw new CorreoNoEnviadoException(e);
        }
    }
}
