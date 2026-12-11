package cl.mineduc.bienestar.auditoria;

import java.util.Optional;

/**
 * Entrega el usuario que realiza la operación. La implementa el módulo de acceso (paso P3); mientras no
 * exista, los eventos se registran sin usuario, como eventos del sistema.
 */
public interface UsuarioActual {

    Optional<Long> id();
}
