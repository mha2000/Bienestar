package cl.mineduc.bienestar.persona.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PersonaRepositorio extends JpaRepository<PersonaEntidad, Long> {

    Optional<PersonaEntidad> findByRut(String rut);

    boolean existsByRut(String rut);
}
