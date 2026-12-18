package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.RegionDeUnidadesModificada;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mantiene al día la copia de la región en cada afiliado (D-E2-3). Escucha en la misma transacción en que cambia el
 * catálogo: si el recálculo falla, el cambio del catálogo tampoco se guarda, porque la región decide quién ve la
 * ficha (RN-028).
 */
@Component
class RegionDeAfiliados {

    private final JdbcClient jdbc;
    private final Catalogos catalogos;
    private final Auditoria auditoria;

    RegionDeAfiliados(JdbcClient jdbc, Catalogos catalogos, Auditoria auditoria) {
        this.jdbc = jdbc;
        this.catalogos = catalogos;
        this.auditoria = auditoria;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void recalcular(RegionDeUnidadesModificada evento) {
        for (long unidad : evento.unidades()) {
            Long region = catalogos.regionDeUnidad(unidad).orElse(null);
            int afiliados = jdbc.sql("update afiliado.afiliado set region_id = :region "
                            + "where unidad_id = :unidad and region_id is distinct from :region")
                    .param("region", region).param("unidad", unidad).update();
            if (afiliados > 0) {
                Map<String, Object> detalle = new LinkedHashMap<>();
                detalle.put("unidadId", unidad);
                detalle.put("regionId", region);
                detalle.put("afiliados", afiliados);
                auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, AfiliadosServicio.ENTIDAD, null,
                        "RECALCULAR_REGION", null, detalle));
            }
        }
    }
}
