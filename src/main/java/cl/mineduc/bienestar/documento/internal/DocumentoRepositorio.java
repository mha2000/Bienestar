package cl.mineduc.bienestar.documento.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface DocumentoRepositorio extends JpaRepository<DocumentoEntidad, Long> {

    List<DocumentoEntidad> findByEntidadAndEntidadIdAndEliminadoEnIsNullOrderById(String entidad, long entidadId);
}
