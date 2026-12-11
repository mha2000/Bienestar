package cl.mineduc.bienestar.documento;

/** El documento no existe o fue eliminado. */
public class DocumentoNoEncontradoException extends RuntimeException {

    public DocumentoNoEncontradoException(long documentoId) {
        super("No existe el documento " + documentoId);
    }
}
