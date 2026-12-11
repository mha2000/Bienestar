package cl.mineduc.bienestar.documento;

/** El archivo no cumple las reglas de adjuntos. El mensaje se puede mostrar al usuario. */
public class ArchivoNoValidoException extends RuntimeException {

    public ArchivoNoValidoException(String mensaje) {
        super(mensaje);
    }
}
