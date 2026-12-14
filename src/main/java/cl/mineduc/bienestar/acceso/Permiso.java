package cl.mineduc.bienestar.acceso;

/**
 * Acciones de la matriz de permisos. Cada módulo valida en el servidor con la autorización
 * {@code PERMISO_<MÓDULO>_<letra>}, por ejemplo {@code PERMISO_AFI_C} (matriz de permisos 0.3).
 */
public enum Permiso {
    VER('V'), CREAR('C'), MODIFICAR('M'), ANULAR('N'), APROBAR('X'), EXPORTAR('E');

    private final char letra;

    Permiso(char letra) {
        this.letra = letra;
    }

    public char letra() {
        return letra;
    }

    /** Nombre de la autorización de Spring Security para este permiso en un módulo. */
    public String autorizacion(String modulo) {
        return "PERMISO_" + modulo + "_" + letra;
    }
}
