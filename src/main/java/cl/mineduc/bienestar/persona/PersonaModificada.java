package cl.mineduc.bienestar.persona;

/**
 * Cambió la identificación de una persona (nombres, apellidos o correo institucional). Se publica dentro de la
 * transacción del cambio, para que los módulos que guardan una copia del nombre la actualicen en la misma transacción.
 */
public record PersonaModificada(Persona persona) {
}
