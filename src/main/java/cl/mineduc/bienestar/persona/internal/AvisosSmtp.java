package cl.mineduc.bienestar.persona.internal;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Envío por SMTP; servidor y remitente se configuran por ambiente, igual que el de las contraseñas temporales. */
@Component
class AvisosSmtp implements CorreoAvisos {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy 'a las' HH:mm");

    private final JavaMailSender correo;
    private final String remitente;

    AvisosSmtp(JavaMailSender correo, @Value("${bienestar.correo.remitente}") String remitente) {
        this.correo = correo;
        this.remitente = remitente == null || remitente.isBlank() ? "bienestar@localhost" : remitente.strip();
    }

    @Override
    public void enviar(String destinatario, String nombre, List<String> datosModificados) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(destinatario);
        mensaje.setSubject("Sistema de Bienestar: se modificaron sus datos personales");
        mensaje.setText(String.join("\n",
                "Estimado(a) " + nombre + ":",
                "",
                "El " + FECHA.format(LocalDateTime.now(ZoneId.of("America/Santiago")))
                        + " se modificaron datos personales registrados a su nombre en el Sistema de Bienestar:",
                "",
                "- " + String.join("\n- ", datosModificados),
                "",
                "Por seguridad, este mensaje no incluye los datos. Le llega a la primera dirección de correo que se "
                        + "registró para usted.",
                "Si no reconoce este cambio, comuníquese con el Servicio de Bienestar.",
                "",
                "Servicio de Bienestar, Ministerio de Educación"));
        correo.send(mensaje);
    }
}
