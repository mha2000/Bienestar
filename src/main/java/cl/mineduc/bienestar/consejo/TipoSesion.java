package cl.mineduc.bienestar.consejo;

/** Tipo de sesión del Consejo (D-P5-1). */
public enum TipoSesion {
    ORDINARIA("Ordinaria"),
    EXTRAORDINARIA("Extraordinaria");

    private final String nombre;

    TipoSesion(String nombre) {
        this.nombre = nombre;
    }

    /** Nombre para mostrar. */
    public String nombre() {
        return nombre;
    }
}
