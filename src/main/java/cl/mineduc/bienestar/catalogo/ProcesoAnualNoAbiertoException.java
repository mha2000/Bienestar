package cl.mineduc.bienestar.catalogo;

/** RN-011: se pidió un folio o se registró algo en un año cuyo proceso anual no está abierto. */
public class ProcesoAnualNoAbiertoException extends RuntimeException {

    public ProcesoAnualNoAbiertoException(int anio) {
        super("El proceso anual " + anio + " no está abierto");
    }
}
