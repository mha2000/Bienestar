package cl.mineduc.bienestar.persona.internal;

import java.util.List;

/** Envía el aviso de cambio de datos personales (D-E2-P1-4, INT-03). El mensaje dice qué cambió, nunca los valores. */
public interface CorreoAvisos {

    /**
     * @param datosModificados nombres de los datos que cambiaron, por ejemplo «dirección particular»
     * @throws RuntimeException si el servidor de correo no acepta el mensaje
     */
    void enviar(String destinatario, String nombre, List<String> datosModificados);
}
