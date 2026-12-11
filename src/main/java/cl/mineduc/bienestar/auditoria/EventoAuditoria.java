package cl.mineduc.bienestar.auditoria;

import java.time.Instant;
import java.util.Map;

/** Evento de auditoría ya registrado. {@code usuarioId}, {@code entidadId}, {@code antes} y {@code despues} pueden ser nulos. */
public record EventoAuditoria(
        long id,
        Instant ocurridoEn,
        Long usuarioId,
        String modulo,
        String entidad,
        Long entidadId,
        String accion,
        Map<String, Object> antes,
        Map<String, Object> despues) {
}
