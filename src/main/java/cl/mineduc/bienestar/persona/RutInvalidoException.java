package cl.mineduc.bienestar.persona;

/** El RUT no tiene un formato válido o su dígito verificador no corresponde. */
public class RutInvalidoException extends IllegalArgumentException {

    public RutInvalidoException() {
        super("El RUT no es válido");
    }
}
