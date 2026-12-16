package cl.mineduc.bienestar.catalogo;

/**
 * Interfaz pública de los folios (RF-CAT-004, PA-18): secuenciales y anuales, con un contador por proceso, que parte
 * de nuevo al abrir el año.
 */
public interface Folios {

    /**
     * El siguiente folio del proceso en el año. Se asigna dentro de la transacción de quien lo pide, que debe existir,
     * para que el folio y el registro se guarden juntos; dos solicitudes simultáneas nunca reciben el mismo número.
     *
     * @throws ProcesoAnualNoAbiertoException si el año no está abierto
     */
    int siguiente(ProcesoFolio proceso, int anio);
}
