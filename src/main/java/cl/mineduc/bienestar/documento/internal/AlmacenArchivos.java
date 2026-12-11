package cl.mineduc.bienestar.documento.internal;

/** Dónde se guardan los bytes de los documentos. La ruta es relativa al almacenamiento. */
interface AlmacenArchivos {

    /** Guarda el contenido con un nombre generado y devuelve su ruta. */
    String escribir(byte[] contenido);

    byte[] leer(String ruta);

    /** Borra el archivo si existe. Solo se usa para deshacer una escritura cuya transacción se revirtió. */
    void borrar(String ruta);
}
