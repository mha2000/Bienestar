package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Cuenta;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.DatosRegla;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Datos inventados para las pruebas de reglas (P6B). Los acuerdos se insertan directo en consejo, en sesiones del año
 * 2200, que no usan las pruebas de consejo.
 */
final class ReglasDePrueba {

    private static final AtomicInteger SECUENCIA = new AtomicInteger(5000);

    private final JdbcTemplate jdbc;
    private final CatalogosServicio catalogos;

    ReglasDePrueba(JdbcTemplate jdbc, CatalogosServicio catalogos) {
        this.jdbc = jdbc;
        this.catalogos = catalogos;
    }

    static int siguiente() {
        return SECUENCIA.getAndIncrement();
    }

    /** Un acuerdo de una sesión con quórum. */
    long acuerdo(String materia) {
        int anio = 2200;
        int numero = siguiente();
        Long sesion = jdbc.queryForObject("insert into consejo.sesion (anio, numero, fecha, tipo, integrantes, "
                + "asistentes, creado_en) values (?, ?, ?, 'ORDINARIA', 3, 2, now()) returning id", Long.class,
                anio, numero, LocalDate.of(anio, 1, 10));
        return jdbc.queryForObject("insert into consejo.acuerdo (sesion_id, numero, materia, texto, creado_en) "
                + "values (?, 1, ?, 'Texto inventado del acuerdo.', now()) returning id", Long.class, sesion, materia);
    }

    long nemonico() {
        return catalogos.crear(Catalogo.NEMONICO, valores("codigo", "rg" + siguiente(), "nombre", "Nemónico de reglas"));
    }

    long beneficio(long nemonico, String tipo) {
        return catalogos.crear(Catalogo.BENEFICIO, valores("nemonico_id", String.valueOf(nemonico), "nombre",
                "Beneficio de reglas " + siguiente(), "tipo", tipo));
    }

    long codigo() {
        return catalogos.crear(Catalogo.CODIGO_CONTABLE,
                valores("codigo", "R" + siguiente(), "descripcion", "Cuenta inventada"));
    }

    /** Regla con porcentaje 50, tope 5.000 y tope anual 340.000, desde la fecha, hasta el fin del año. */
    static DatosRegla datos(Long beneficio, String sistema, LocalDate desde, long acuerdo, List<Cuenta> cuentas) {
        return new DatosRegla(beneficio, sistema, new BigDecimal("50"), new BigDecimal("5000"),
                new BigDecimal("340000"), false, desde, null, acuerdo, cuentas);
    }

    static Map<String, String> valores(String... pares) {
        Map<String, String> mapa = new HashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            mapa.put(pares[i], pares[i + 1]);
        }
        return mapa;
    }
}
