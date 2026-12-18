package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.persona.Antecedentes;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.jdbc.core.JdbcTemplate;

/** Fichas y unidades inventadas para las pruebas de afiliados. */
final class FichasDePrueba {

    private static final AtomicInteger SECUENCIA = new AtomicInteger(100);

    private final JdbcTemplate jdbc;

    FichasDePrueba(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    long comuna(String codigoCut) {
        return id("select id from catalogo.comuna where codigo = ?", codigoCut);
    }

    long region(String codigoCut) {
        return id("select id from catalogo.region where codigo = ?", codigoCut);
    }

    long institucion() {
        return id("select id from catalogo.institucion where nombre = ?", "Subsecretaría de Educación");
    }

    /** Una unidad nueva en la comuna indicada por su código CUT; sin comuna si es nulo. */
    long unidad(String codigoCutComuna) {
        Long comuna = codigoCutComuna == null ? null : comuna(codigoCutComuna);
        String codigo = "TA" + SECUENCIA.getAndIncrement();
        return jdbc.queryForObject("insert into catalogo.unidad (codigo, nombre, comuna_id, creado_en) "
                + "values (?, ?, ?, now()) returning id", Long.class, codigo, "Unidad inventada " + codigo, comuna);
    }

    private long id(String sql, String valor) {
        return jdbc.queryForObject(sql, Long.class, valor);
    }

    /** Ficha completa y válida de una persona activa, en la unidad indicada. */
    DatosFicha ficha(Long unidadId) {
        return con(afiliacion("ACTIVO", "CONTRATA", institucion(), unidadId, LocalDate.of(2015, 4, 1)));
    }

    DatosFicha con(DatosAfiliacion afiliacion) {
        return new DatosFicha("Persona", "Inventada", "De Prueba", "persona@ejemplo.cl",
                new Antecedentes(LocalDate.of(1980, 3, 12), "F", null, null, null, null), afiliacion);
    }

    static DatosAfiliacion afiliacion(String situacion, String calidad, Long institucion, Long unidad,
            LocalDate fechaAfiliacion) {
        return new DatosAfiliacion(null, situacion, calidad, institucion, unidad, null, null, null, null, null, null,
                null, null, fechaAfiliacion, null, null, null, null);
    }
}
