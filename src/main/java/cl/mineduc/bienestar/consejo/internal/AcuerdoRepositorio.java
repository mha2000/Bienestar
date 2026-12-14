package cl.mineduc.bienestar.consejo.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface AcuerdoRepositorio extends JpaRepository<AcuerdoEntidad, Long> {

    List<AcuerdoEntidad> findBySesionIdOrderByNumero(long sesionId);

    boolean existsBySesionIdAndNumero(long sesionId, short numero);

    boolean existsBySesionIdAndNumeroAndIdNot(long sesionId, short numero, Long id);

    long countBySesionId(long sesionId);

    @Query("select coalesce(max(a.numero), 0) from AcuerdoEntidad a where a.sesionId = :sesionId")
    int ultimoNumero(long sesionId);
}
