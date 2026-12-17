package cl.mineduc.bienestar.afiliado.internal;

/** Adjuntos de una solicitud de incorporación (D-E2-P2-2). El nombre del valor es el tipo del documento. */
public enum Adjunto {
    FORMULARIO_AFILIACION("Formulario firmado", true),
    LIQUIDACION_SUELDO("Última liquidación de sueldo", true),
    DESIGNACION_BENEFICIARIO("Designación de beneficiario", true),
    REX_CARGAS("REX de cargas", false);

    static final String ENTIDAD = "solicitud_incorporacion";

    private final String nombre;
    private final boolean obligatorio;

    Adjunto(String nombre, boolean obligatorio) {
        this.nombre = nombre;
        this.obligatorio = obligatorio;
    }

    public String nombre() {
        return nombre;
    }

    public boolean obligatorio() {
        return obligatorio;
    }
}
