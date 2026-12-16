package cl.mineduc.bienestar.catalogo;

import java.util.List;
import java.util.Optional;

/** Interfaz pública de los catálogos para los demás módulos (RF-CAT-001, D-P6-3). */
public interface Catalogos {

    /** Valores activos, ordenados por nombre: los que se ofrecen al registrar. */
    List<ValorCatalogo> vigentes(Catalogo catalogo);

    /** Un valor por id, aunque esté inactivo, para mostrarlo en un registro anterior. */
    Optional<ValorCatalogo> buscar(Catalogo catalogo, long id);

    /**
     * La región de la comuna de una unidad (D-E2-3); vacía si la unidad no existe o no tiene comuna. Cuando puede haber
     * cambiado, se publica {@link RegionDeUnidadesModificada}.
     */
    Optional<Long> regionDeUnidad(long unidadId);
}
