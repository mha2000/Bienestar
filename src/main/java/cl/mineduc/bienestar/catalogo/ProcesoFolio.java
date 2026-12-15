package cl.mineduc.bienestar.catalogo;

/**
 * Procesos con folio secuencial y anual, cada uno con su propio contador (PA-18, sección 10.1 del DRS). Las sesiones
 * del Consejo conservan su numeración propia (P5).
 */
public enum ProcesoFolio {
    SOLICITUD_INCORPORACION("Solicitudes de incorporación"),
    DESAFILIACION("Desafiliaciones"),
    SOLICITUD("Solicitudes de beneficio"),
    NOMINA("Nóminas"),
    EGRESO("Egresos"),
    PRESTAMO("Préstamos"),
    CONVENIO_SOLICITUD("Solicitudes de convenio"),
    POSTULACION("Postulaciones");

    private final String nombre;

    ProcesoFolio(String nombre) {
        this.nombre = nombre;
    }

    public String nombre() {
        return nombre;
    }
}
