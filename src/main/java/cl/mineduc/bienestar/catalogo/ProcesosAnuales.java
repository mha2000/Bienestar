package cl.mineduc.bienestar.catalogo;

/** Interfaz pública del proceso anual (RN-011): los beneficios se entregan dentro de un proceso anual abierto. */
public interface ProcesosAnuales {

    /** El año está abierto: se abrió y no se ha cerrado. Puede haber dos años abiertos a la vez (S-4). */
    boolean abierto(int anio);
}
