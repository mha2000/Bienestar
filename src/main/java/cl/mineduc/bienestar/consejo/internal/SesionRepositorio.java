package cl.mineduc.bienestar.consejo.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface SesionRepositorio extends JpaRepository<SesionEntidad, Long> {

    boolean existsByAnioAndNumeroAndIdNot(short anio, int numero, Long id);

    boolean existsByAnioAndNumero(short anio, int numero);

    @Query("select coalesce(max(s.numero), 0) from SesionEntidad s where s.anio = :anio")
    int ultimoNumero(short anio);

    /** Sesión más reciente, para proponer sus integrantes a una sesión nueva (S-5). */
    Optional<SesionEntidad> findFirstByOrderByFechaDescNumeroDesc();
}
