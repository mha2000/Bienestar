package cl.mineduc.bienestar.consejo;

import java.time.LocalDate;

/**
 * Acuerdo del Consejo, tal como lo citan otros módulos (RN-037).
 *
 * @param sesion      la sesión en forma corta, por ejemplo {@code 1/2026}
 * @param fechaSesion fecha de la sesión en que se adoptó
 */
public record Acuerdo(long id, long sesionId, String sesion, LocalDate fechaSesion, int numero, String materia,
        String texto) {

    /** Por ejemplo, «Acuerdo N.º 2 de la sesión 1/2026». */
    public String referencia() {
        return "Acuerdo N.º " + numero + " de la sesión " + sesion;
    }
}
