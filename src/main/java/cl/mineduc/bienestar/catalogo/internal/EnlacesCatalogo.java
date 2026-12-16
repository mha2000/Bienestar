package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.consejo.EnlaceAcuerdo;
import cl.mineduc.bienestar.consejo.EnlacesDeAcuerdo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * RF-CSJ-002: las reglas de beneficio y los parámetros de catalogo que citan un acuerdo, para que la ficha del acuerdo
 * los muestre sin que consejo dependa de catalogo.
 */
@Component
class EnlacesCatalogo implements EnlacesDeAcuerdo {

    private final JdbcClient jdbc;

    EnlacesCatalogo(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnlaceAcuerdo> enlaces(long acuerdoId) {
        List<EnlaceAcuerdo> enlaces = new ArrayList<>(jdbc.sql("select r.id, r.sistema_salud, r.anio, r.porcentaje, r.tope_beneficio, "
                        + "r.tope_anual, r.vigente_desde, n.codigo as nemonico, b.nombre as beneficio "
                        + "from catalogo.beneficio_regla r join catalogo.beneficio b on b.id = r.beneficio_id "
                        + "join catalogo.nemonico n on n.id = b.nemonico_id where r.acuerdo_id = :acuerdo "
                        + "order by n.codigo, lower(b.nombre), r.sistema_salud nulls first, r.vigente_desde")
                .param("acuerdo", acuerdoId)
                .query((rs, n) -> new EnlaceAcuerdo("Regla de beneficio",
                        descripcion(rs.getString("nemonico"), rs.getString("beneficio"),
                                rs.getString("sistema_salud"), rs.getInt("anio"), rs.getBigDecimal("porcentaje"),
                                rs.getBigDecimal("tope_beneficio"), rs.getBigDecimal("tope_anual"),
                                rs.getObject("vigente_desde", LocalDate.class)),
                        "/catalogos/reglas/" + rs.getLong("id")))
                .list());
        enlaces.addAll(jdbc.sql("select id, codigo, valor, vigente_desde from catalogo.parametro "
                        + "where acuerdo_id = :acuerdo order by codigo, vigente_desde")
                .param("acuerdo", acuerdoId)
                .query((rs, n) -> new EnlaceAcuerdo("Parámetro", rs.getString("codigo") + " = "
                        + Formatos.numero(rs.getBigDecimal("valor")) + ", desde "
                        + Formatos.fecha(rs.getObject("vigente_desde", LocalDate.class)),
                        "/catalogos/parametros/" + rs.getLong("id")))
                .list());
        return enlaces;
    }

    /** «CMEDI · Consulta médica · Fonasa · 2027: 50 %, tope $ 5.000, tope anual $ 340.000, desde 01-01-2027». */
    static String descripcion(String nemonico, String beneficio, String sistema, int anio, BigDecimal porcentaje,
            BigDecimal tope, BigDecimal topeAnual, LocalDate desde) {
        List<String> partes = new ArrayList<>();
        if (porcentaje != null) {
            partes.add(Formatos.numero(porcentaje) + " %");
        }
        if (tope != null) {
            partes.add("tope " + Formatos.pesos(tope));
        }
        if (topeAnual != null) {
            partes.add("tope anual " + Formatos.pesos(topeAnual));
        }
        partes.add("desde " + Formatos.fecha(desde));
        return nemonico + " · " + beneficio + " · " + ReglasServicio.sistema(sistema) + " · " + anio + ": "
                + String.join(", ", partes);
    }
}
