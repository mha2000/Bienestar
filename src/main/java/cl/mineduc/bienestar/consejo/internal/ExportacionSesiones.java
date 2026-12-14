package cl.mineduc.bienestar.consejo.internal;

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

/** RN-030: exporta la lista de sesiones filtrada a CSV o Excel (E en P-03, la Jefatura de Bienestar). */
@Service
class ExportacionSesiones {

    static final List<String> ENCABEZADOS =
            List.of("Sesión", "Fecha", "Tipo", "Integrantes", "Asistentes", "Quórum", "Acta", "Acuerdos");

    private final ListadoSesiones listado;
    private final Auditoria auditoria;

    ExportacionSesiones(ListadoSesiones listado, Auditoria auditoria) {
        this.listado = listado;
        this.auditoria = auditoria;
    }

    @Transactional
    public Archivo exportar(ListadoSesiones.Filtro filtro, String formato) {
        List<List<String>> filas = listado.todas(filtro).stream()
                .map(f -> List.of(f.nombreCorto(), f.fechaTexto(), f.tipo().nombre(), String.valueOf(f.integrantes()),
                        String.valueOf(f.asistentes()), f.quorum() ? "Sí" : "No", f.estadoActa(),
                        String.valueOf(f.acuerdos())))
                .toList();
        Formato elegido = Formato.de(formato);
        Archivo archivo = ExportadorTabular.exportar("sesiones-consejo", "Sesiones", ENCABEZADOS, filas, elegido);

        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("anio", filtro.anio());
        filtros.put("tipo", filtro.tipo());
        filtros.put("acta", filtro.acta());
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("formato", elegido.extension());
        detalle.put("filas", filas.size());
        detalle.put("filtros", filtros);
        auditoria.registrar(new NuevoEvento(SesionesServicio.MODULO, SesionesServicio.ENTIDAD, null, "EXPORTAR", null,
                detalle));
        return archivo;
    }
}
