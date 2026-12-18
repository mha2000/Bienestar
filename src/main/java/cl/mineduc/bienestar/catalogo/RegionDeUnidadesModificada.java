package cl.mineduc.bienestar.catalogo;

import java.util.List;

/**
 * Pudo cambiar la región de estas unidades: se cambió la comuna de una unidad, la provincia de una comuna o la región
 * de una provincia. Se publica dentro de la transacción del cambio, para que los módulos que guardan una copia de la
 * región la recalculen en la misma transacción (D-E2-3).
 */
public record RegionDeUnidadesModificada(List<Long> unidades) {

    public RegionDeUnidadesModificada {
        unidades = List.copyOf(unidades);
    }
}
