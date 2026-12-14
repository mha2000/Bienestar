package cl.mineduc.bienestar.persona;

/** Ya existe una persona con ese RUT. */
public class PersonaYaRegistradaException extends RuntimeException {

    public PersonaYaRegistradaException() {
        super("Ya existe una persona con ese RUT");
    }
}
