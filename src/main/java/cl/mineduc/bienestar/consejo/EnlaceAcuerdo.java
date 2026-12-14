package cl.mineduc.bienestar.consejo;

/**
 * Registro que cita un acuerdo (RF-CSJ-002), por ejemplo un tope de beneficio.
 *
 * @param tipo        clase de registro, por ejemplo «Regla de beneficio»
 * @param descripcion qué dice, por ejemplo «Tope anual 2027: $ 340.000»
 * @param ruta        dirección de la pantalla del registro; nula si no tiene
 */
public record EnlaceAcuerdo(String tipo, String descripcion, String ruta) {
}
