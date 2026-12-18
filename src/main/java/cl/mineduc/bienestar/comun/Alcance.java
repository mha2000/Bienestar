package cl.mineduc.bienestar.comun;

/**
 * Hasta dónde llega un permiso del usuario de la sesión (matriz de permisos 0.4, sección 2): en todos los registros,
 * solo en los de su región o en ninguno.
 *
 * @param regionId la región, solo en un alcance regional
 */
public record Alcance(Tipo tipo, Long regionId) {

    public enum Tipo {
        TOTAL, REGIONAL, NINGUNO
    }

    public Alcance {
        if (tipo == null || (tipo == Tipo.REGIONAL) != (regionId != null)) {
            throw new IllegalArgumentException("Solo el alcance regional lleva región");
        }
    }

    public static Alcance total() {
        return new Alcance(Tipo.TOTAL, null);
    }

    public static Alcance regional(long regionId) {
        return new Alcance(Tipo.REGIONAL, regionId);
    }

    public static Alcance ninguno() {
        return new Alcance(Tipo.NINGUNO, null);
    }

    public boolean esTotal() {
        return tipo == Tipo.TOTAL;
    }

    public boolean esNinguno() {
        return tipo == Tipo.NINGUNO;
    }

    /**
     * Si el alcance incluye un registro de la región indicada (RN-028). Un registro sin región solo lo incluye el
     * alcance total.
     */
    public boolean incluye(Long regionDelRegistro) {
        return switch (tipo) {
            case TOTAL -> true;
            case REGIONAL -> regionId.equals(regionDelRegistro);
            case NINGUNO -> false;
        };
    }
}
