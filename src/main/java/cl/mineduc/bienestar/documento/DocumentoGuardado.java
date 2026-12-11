package cl.mineduc.bienestar.documento;

import java.time.Instant;

/** Documento vigente. {@code huella} es el SHA-256 del contenido, en hexadecimal. */
public record DocumentoGuardado(
        long id,
        String tipo,
        String nombre,
        String mime,
        long tamano,
        String huella,
        String entidad,
        long entidadId,
        Instant creadoEn) {
}
