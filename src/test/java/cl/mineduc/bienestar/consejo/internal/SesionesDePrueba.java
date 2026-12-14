package cl.mineduc.bienestar.consejo.internal;

import cl.mineduc.bienestar.consejo.TipoSesion;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FilaIntegrante;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FormularioSesion;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Datos inventados de sesiones. Cada prueba usa un año propio, porque la base es compartida. */
final class SesionesDePrueba {

    private static final AtomicInteger ANIO = new AtomicInteger(2300);

    private SesionesDePrueba() {
    }

    static int anioNuevo() {
        return ANIO.getAndIncrement();
    }

    /** Integrantes inventados; los primeros {@code asistentes} asistieron. */
    static List<FilaIntegrante> integrantes(int cantidad, int asistentes) {
        List<FilaIntegrante> filas = new ArrayList<>();
        for (int i = 1; i <= cantidad; i++) {
            filas.add(new FilaIntegrante("Integrante Inventado " + i, "Representación " + i, i <= asistentes));
        }
        return filas;
    }

    static FormularioSesion formulario(int anio, Integer numero, int integrantes, int asistentes) {
        return new FormularioSesion(LocalDate.of(anio, 3, 10), numero, TipoSesion.ORDINARIA,
                integrantes(integrantes, asistentes));
    }
}
