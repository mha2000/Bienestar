package cl.mineduc.bienestar.auditoria;

import static cl.mineduc.bienestar.ConfiguracionPruebas.USUARIO_PRUEBA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@PruebaIntegracion
@ComoUsuarioDePrueba
class AuditoriaIT {

    @Autowired
    Auditoria auditoria;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TransactionTemplate transaccion;

    /** Los eventos no se borran, así que cada prueba usa una entidad distinta. */
    private static long nuevoId() {
        return ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
    }

    @Test
    @DisplayName("RF-ACC-005: un cambio de tope queda con usuario, fecha y ambos valores")
    void registraUsuarioFechaYValores() {
        long reglaId = nuevoId();
        Instant inicio = Instant.now().minus(1, ChronoUnit.MINUTES);

        transaccion.executeWithoutResult(estado -> auditoria.registrar(new NuevoEvento(
                "catalogo", "beneficio_regla", reglaId, "MODIFICAR", Map.of("tope", 5000), Map.of("tope", 6000))));

        List<EventoAuditoria> eventos = auditoria.buscarPorEntidad("beneficio_regla", reglaId);
        assertThat(eventos).singleElement().satisfies(evento -> {
            assertThat(evento.usuarioId()).isEqualTo(USUARIO_PRUEBA);
            assertThat(evento.ocurridoEn()).isAfter(inicio);
            assertThat(evento.modulo()).isEqualTo("catalogo");
            assertThat(evento.accion()).isEqualTo("MODIFICAR");
            assertThat(evento.antes()).containsEntry("tope", 5000);
            assertThat(evento.despues()).containsEntry("tope", 6000);
        });
    }

    @Test
    @DisplayName("RF-ACC-005: los eventos se devuelven en orden y admiten valores vacíos")
    void ordenYValoresVacios() {
        long id = nuevoId();

        transaccion.executeWithoutResult(estado -> {
            auditoria.registrar(NuevoEvento.creacion("catalogo", "institucion", id, Map.of("nombre", "Inventada")));
            auditoria.registrar(new NuevoEvento("catalogo", "institucion", id, "ELIMINAR", null, null));
        });

        assertThat(auditoria.buscarPorEntidad("institucion", id))
                .extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "ELIMINAR");
        assertThat(auditoria.buscarPorEntidad("institucion", id).get(1).antes()).isNull();
    }

    @Test
    @DisplayName("RF-ACC-005: los eventos no se pueden modificar ni borrar en la base")
    void soloInsercion() {
        long id = nuevoId();
        transaccion.executeWithoutResult(estado ->
                auditoria.registrar(NuevoEvento.creacion("catalogo", "programa", id, Map.of("codigo", "P1"))));

        assertThatThrownBy(() -> jdbc.update("update auditoria.evento set accion = 'OTRA' where entidad_id = ?", id))
                .isInstanceOf(DataIntegrityViolationException.class)
                .rootCause().hasMessageContaining("solo admite inserción");
        assertThatThrownBy(() -> jdbc.update("delete from auditoria.evento where entidad_id = ?", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.execute("truncate auditoria.evento"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(auditoria.buscarPorEntidad("programa", id)).hasSize(1);
    }

    @Test
    @DisplayName("RF-ACC-005: si la auditoría no se puede guardar, la operación se revierte")
    void fallaDeAuditoriaRevierteLaOperacion() {
        jdbc.execute("create table if not exists public.prueba_operacion (id bigint primary key)");
        long id = nuevoId();

        assertThatThrownBy(() -> transaccion.executeWithoutResult(estado -> {
            jdbc.update("insert into public.prueba_operacion (id) values (?)", id);
            auditoria.registrar(NuevoEvento.creacion("catalogo", "prueba_operacion", id, Map.of("id", id)));
            auditoria.registrar(new NuevoEvento("catalogo", "prueba_operacion", id, "MODIFICAR",
                    null, Map.of("clave", "valor-inventado")));
        })).isInstanceOf(IllegalArgumentException.class);

        Integer filas = jdbc.queryForObject("select count(*) from public.prueba_operacion where id = ?", Integer.class, id);
        assertThat(filas).isZero();
        assertThat(auditoria.buscarPorEntidad("prueba_operacion", id)).isEmpty();
    }

    @Test
    @DisplayName("RF-ACC-005: registrar exige una transacción activa")
    void exigeTransaccion() {
        NuevoEvento evento = NuevoEvento.creacion("catalogo", "programa", nuevoId(), Map.of("codigo", "P2"));

        assertThatThrownBy(() -> auditoria.registrar(evento)).isInstanceOf(IllegalTransactionStateException.class);
    }
}
