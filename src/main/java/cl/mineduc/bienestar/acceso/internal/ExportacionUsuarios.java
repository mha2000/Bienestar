package cl.mineduc.bienestar.acceso.internal;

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

/**
 * RN-030: exporta la lista de usuarios filtrada, en el servidor, a CSV o Excel (D-P4-5), con el exportador común
 * (S-6). Cada exportación queda auditada.
 */
@Service
class ExportacionUsuarios {

    static final List<String> ENCABEZADOS = List.of("RUT", "Nombre", "Usuario", "Perfiles", "Estado");
    private static final String ENTIDAD = "usuario";

    private final ListadoUsuarios listado;
    private final Auditoria auditoria;

    ExportacionUsuarios(ListadoUsuarios listado, Auditoria auditoria) {
        this.listado = listado;
        this.auditoria = auditoria;
    }

    @Transactional
    public Archivo exportar(ListadoUsuarios.Filtro filtro, String formato) {
        List<List<String>> filas = listado.todas(filtro).stream()
                .map(f -> List.of(f.rutFormateado(), f.nombre(), f.login(), f.perfiles(), f.estado()))
                .toList();
        Formato elegido = Formato.de(formato);
        Archivo archivo = ExportadorTabular.exportar("usuarios", "Usuarios", ENCABEZADOS, filas, elegido);

        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("formato", elegido.extension());
        detalle.put("filas", filas.size());
        detalle.put("filtros", filtros(filtro));
        auditoria.registrar(new NuevoEvento("acceso", ENTIDAD, null, "EXPORTAR", null, detalle));
        return archivo;
    }

    private static Map<String, Object> filtros(ListadoUsuarios.Filtro filtro) {
        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("rut", filtro.rut());
        filtros.put("texto", filtro.texto());
        filtros.put("perfil", filtro.perfil());
        filtros.put("estado", filtro.estado());
        return filtros;
    }
}
