package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.comun.ExportadorTabular;
import cl.mineduc.bienestar.comun.ExportadorTabular.Archivo;
import cl.mineduc.bienestar.comun.ExportadorTabular.Formato;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** RN-030: exporta la grilla filtrada de un catálogo a CSV o Excel (E en P-02, la Jefatura de Bienestar). */
@Service
class ExportacionCatalogo {

    private final ListadoCatalogo listado;
    private final Auditoria auditoria;

    ExportacionCatalogo(ListadoCatalogo listado, Auditoria auditoria) {
        this.listado = listado;
        this.auditoria = auditoria;
    }

    @Transactional
    public Archivo exportar(DefinicionCatalogo d, ListadoCatalogo.Filtro filtro, String formato) {
        List<List<String>> filas = listado.todas(d, filtro).stream().map(ListadoCatalogo.Fila::valores).toList();
        Formato elegido = Formato.de(formato);
        Archivo archivo = ExportadorTabular.exportar("catalogo-" + d.ruta(), d.titulo(), ListadoCatalogo.columnas(d),
                filas, elegido);
        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("texto", filtro.texto());
        filtros.put("estado", filtro.estado());
        filtros.put("padre", filtro.padre());
        filtros.put("abuelo", filtro.abuelo());
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("formato", elegido.extension());
        detalle.put("filas", filas.size());
        detalle.put("filtros", filtros);
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, d.tabla(), null, "EXPORTAR", null, detalle));
        return archivo;
    }
}
