package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.persona.Rut;
import java.time.LocalDate;

/**
 * Solicitud de incorporación tal como está guardada (RF-AFI-001). Público porque lo usan las plantillas.
 *
 * @param version         cambia con cada modificación y cada cambio de estado; se devuelve al actuar sobre la
 *                        solicitud, para que nadie apruebe algo distinto de lo que leyó
 * @param motivo          por qué se devolvió o se rechazó; nulo si nunca ocurrió
 * @param fechaAprobacion día en que la aprobó la Jefatura, que será la fecha de afiliación (D-E2-P2-3)
 * @param afiliadoId      la ficha que nació de esta solicitud; nulo hasta que se registra la afiliación
 */
public record Solicitud(long id, int version, int folioAnio, int folio, Estado estado, Rut rut,
        LocalDate fechaRecepcion, String motivo, LocalDate fechaAprobacion, Long creadaPor, Long enviadaPor,
        LocalDate fechaPrimerDescuento, Long afiliadoId, DatosFicha datos) {

    /** Estados de la solicitud, con su nombre para mostrar. */
    public enum Estado {
        EN_PREPARACION("En preparación"),
        EN_REVISION("En revisión"),
        APROBADA("Aprobada"),
        REGISTRADA("Afiliación registrada"),
        RECHAZADA("Rechazada");

        private final String nombre;

        Estado(String nombre) {
            this.nombre = nombre;
        }

        public String nombre() {
            return nombre;
        }
    }
}
