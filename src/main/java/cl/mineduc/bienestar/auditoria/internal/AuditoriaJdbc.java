package cl.mineduc.bienestar.auditoria.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Guarda los eventos con JDBC: la tabla solo admite inserción, por lo que no necesita JPA. */
@Service
class AuditoriaJdbc implements Auditoria {

    private static final TypeReference<Map<String, Object>> MAPA = new TypeReference<>() { };

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    AuditoriaJdbc(JdbcClient jdbc, JsonMapper json, ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.json = json;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(NuevoEvento evento) {
        jdbc.sql("""
                insert into auditoria.evento
                    (ocurrido_en, usuario_id, modulo, entidad, entidad_id, accion, antes, despues)
                values
                    (clock_timestamp(), :usuarioId, :modulo, :entidad, :entidadId, :accion,
                     cast(:antes as jsonb), cast(:despues as jsonb))
                """)
                .param("usuarioId", usuarioId(), Types.BIGINT)
                .param("modulo", evento.modulo())
                .param("entidad", evento.entidad())
                .param("entidadId", evento.entidadId(), Types.BIGINT)
                .param("accion", evento.accion())
                .param("antes", aJson(evento.antes()), Types.VARCHAR)
                .param("despues", aJson(evento.despues()), Types.VARCHAR)
                .update();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventoAuditoria> buscarPorEntidad(String entidad, long entidadId) {
        return jdbc.sql("""
                select id, ocurrido_en, usuario_id, modulo, entidad, entidad_id, accion,
                       antes::text as antes, despues::text as despues
                from auditoria.evento
                where entidad = :entidad and entidad_id = :entidadId
                order by ocurrido_en, id
                """)
                .param("entidad", entidad)
                .param("entidadId", entidadId)
                .query(this::aEvento)
                .list();
    }

    private Long usuarioId() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    private String aJson(Map<String, Object> valores) {
        return valores == null ? null : json.writeValueAsString(valores);
    }

    private Map<String, Object> deJson(String texto) {
        return texto == null ? null : json.readValue(texto, MAPA);
    }

    private EventoAuditoria aEvento(ResultSet fila, int numero) throws SQLException {
        return new EventoAuditoria(
                fila.getLong("id"),
                fila.getObject("ocurrido_en", OffsetDateTime.class).toInstant(),
                fila.getObject("usuario_id", Long.class),
                fila.getString("modulo"),
                fila.getString("entidad"),
                fila.getObject("entidad_id", Long.class),
                fila.getString("accion"),
                deJson(fila.getString("antes")),
                deJson(fila.getString("despues")));
    }
}
