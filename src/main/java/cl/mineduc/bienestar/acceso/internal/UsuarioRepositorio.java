package cl.mineduc.bienestar.acceso.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface UsuarioRepositorio extends JpaRepository<UsuarioEntidad, Long> {

    Optional<UsuarioEntidad> findByLogin(String login);

    boolean existsByLogin(String login);

    @Query("""
            select count(u) > 0 from UsuarioEntidad u join u.perfiles p
            where p.nombre = :perfil and u.activo = true and u.eliminadoEn is null
            """)
    boolean existeActivoConPerfil(String perfil);
}
