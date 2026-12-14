package cl.mineduc.bienestar.persona;

/** Persona registrada. */
public record Persona(long id, DatosPersona datos) {

    public Rut rut() {
        return datos.rut();
    }
}
