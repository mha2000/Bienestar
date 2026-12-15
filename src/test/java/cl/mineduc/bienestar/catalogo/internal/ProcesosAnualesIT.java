package cl.mineduc.bienestar.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.catalogo.Folios;
import cl.mineduc.bienestar.catalogo.ProcesoAnualNoAbiertoException;
import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import cl.mineduc.bienestar.catalogo.ProcesosAnuales;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/** Proceso anual y folios (RF-CAT-004, RN-011, PA-18, P6B.4). Cada prueba usa años propios, del 2050 en adelante. */
@PruebaIntegracion
@ComoUsuarioDePrueba
class ProcesosAnualesIT {

    @Autowired
    ProcesosAnualesServicio servicio;

    @Autowired
    ProcesosAnuales procesos;

    @Autowired
    Folios folios;

    @Autowired
    TransactionTemplate transaccion;

    @Autowired
    Auditoria auditoria;

    @Autowired
    JdbcTemplate jdbc;

    private int folio(ProcesoFolio proceso, int anio) {
        return transaccion.execute(estado -> folios.siguiente(proceso, anio));
    }

    @Test
    @DisplayName("RF-CAT-004: abrir el año deja los folios de todos los procesos en 0; no se abre dos veces")
    void abrir() {
        servicio.abrir(2050);

        assertThat(procesos.abierto(2050)).isTrue();
        assertThat(servicio.folios(2050)).hasSize(ProcesoFolio.values().length).allSatisfy((p, ultimo) ->
                assertThat(ultimo).isZero());
        assertThat(jdbc.queryForObject("select count(*) from catalogo.folio_secuencia where anio = 2050",
                Integer.class)).isEqualTo(8);
        assertThat(servicio.listar()).filteredOn(p -> p.anio() == 2050).singleElement().satisfies(p -> {
            assertThat(p.abiertoEn()).isEqualTo(Formatos.hoy());
            assertThat(p.estado()).isEqualTo("Abierto");
        });
        Long id = jdbc.queryForObject("select id from catalogo.proceso_anual where anio = 2050", Long.class);
        assertThat(auditoria.buscarPorEntidad("proceso_anual", id)).extracting(EventoAuditoria::accion)
                .containsExactly("ABRIR");

        assertThatThrownBy(() -> servicio.abrir(2050)).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("El proceso anual 2050 ya está abierto");
        assertThatThrownBy(() -> servicio.abrir(null)).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("Debe ingresar el año");
        assertThatThrownBy(() -> servicio.abrir(1999)).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("Ingrese un año entre 2000 y 2100");
        assertThat(procesos.abierto(2049)).isFalse();
    }

    @Test
    @DisplayName("PA-18: folios consecutivos por proceso e independientes; abrir el año siguiente no altera el anterior")
    void foliosPorProceso() {
        servicio.abrir(2051);
        assertThat(folio(ProcesoFolio.SOLICITUD, 2051)).isEqualTo(1);
        assertThat(folio(ProcesoFolio.SOLICITUD, 2051)).isEqualTo(2);
        assertThat(folio(ProcesoFolio.NOMINA, 2051)).isEqualTo(1);

        servicio.abrir(2052);
        assertThat(procesos.abierto(2051)).as("S-4: dos años abiertos").isTrue();
        assertThat(folio(ProcesoFolio.SOLICITUD, 2052)).isEqualTo(1);
        assertThat(folio(ProcesoFolio.SOLICITUD, 2051)).isEqualTo(3);
        assertThat(servicio.folios(2051)).containsEntry(ProcesoFolio.SOLICITUD, 3)
                .containsEntry(ProcesoFolio.NOMINA, 1).containsEntry(ProcesoFolio.EGRESO, 0);
        assertThat(servicio.listar()).filteredOn(p -> p.anio() == 2051).singleElement()
                .extracting(ProcesosAnualesServicio.Proceso::folios).isEqualTo(4L);
    }

    @Test
    @DisplayName("RN-011: sin año abierto no hay folio; cerrar conserva los folios y no asigna nuevos")
    void cerrarYAnioNoAbierto() {
        assertThatThrownBy(() -> folio(ProcesoFolio.EGRESO, 2053)).isInstanceOf(ProcesoAnualNoAbiertoException.class)
                .hasMessage("El proceso anual 2053 no está abierto");
        assertThatThrownBy(() -> servicio.cerrar(2053)).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("El proceso anual 2053 no está abierto");

        servicio.abrir(2053);
        assertThat(folio(ProcesoFolio.EGRESO, 2053)).isEqualTo(1);
        servicio.cerrar(2053);

        assertThat(procesos.abierto(2053)).isFalse();
        assertThat(servicio.folios(2053)).containsEntry(ProcesoFolio.EGRESO, 1);
        assertThatThrownBy(() -> folio(ProcesoFolio.EGRESO, 2053)).isInstanceOf(ProcesoAnualNoAbiertoException.class);
        assertThatThrownBy(() -> servicio.abrir(2053)).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("El proceso anual 2053 ya fue cerrado");
        assertThatThrownBy(() -> servicio.cerrar(2053)).isInstanceOf(CatalogoInvalidoException.class);
        assertThat(servicio.listar()).filteredOn(p -> p.anio() == 2053).singleElement()
                .extracting(ProcesosAnualesServicio.Proceso::estado).isEqualTo("Cerrado");
    }

    @Test
    @DisplayName("Folios: se piden dentro de una transacción; un rechazo posterior no consume el número")
    void transaccionObligatoria() {
        servicio.abrir(2054);
        assertThatThrownBy(() -> folios.siguiente(ProcesoFolio.PRESTAMO, 2054))
                .isInstanceOf(IllegalTransactionStateException.class);

        assertThatThrownBy(() -> transaccion.executeWithoutResult(estado -> {
            folios.siguiente(ProcesoFolio.PRESTAMO, 2054);
            throw new IllegalStateException("el registro no se guardó");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(folio(ProcesoFolio.PRESTAMO, 2054)).isEqualTo(1);
    }

    @Test
    @DisplayName("PA-18: dos transacciones simultáneas nunca reciben el mismo folio")
    void foliosSimultaneos() throws Exception {
        servicio.abrir(2055);
        int porHilo = 10;
        CountDownLatch partida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        List<Future<List<Integer>>> tareas = new ArrayList<>();
        for (int h = 0; h < 2; h++) {
            tareas.add(hilos.submit(() -> {
                partida.await();
                List<Integer> obtenidos = new ArrayList<>();
                for (int i = 0; i < porHilo; i++) {
                    obtenidos.add(folio(ProcesoFolio.POSTULACION, 2055));
                }
                return obtenidos;
            }));
        }
        partida.countDown();
        List<Integer> todos = new ArrayList<>();
        for (Future<List<Integer>> tarea : tareas) {
            todos.addAll(tarea.get(60, TimeUnit.SECONDS));
        }
        hilos.shutdown();
        Collections.sort(todos);
        List<Integer> esperados = new ArrayList<>();
        for (int i = 1; i <= 2 * porHilo; i++) {
            esperados.add(i);
        }
        assertThat(todos).isEqualTo(esperados);
    }
}
