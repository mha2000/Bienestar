package cl.mineduc.bienestar.acceso.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PerfilRepositorio extends JpaRepository<PerfilEntidad, Long> {

    Optional<PerfilEntidad> findByNombre(String nombre);
}
