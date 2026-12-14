package cl.mineduc.bienestar.consejo;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simula un módulo que cita acuerdos (catalogo llega en P6), para probar RF-CSJ-002. Registrado en
 * {@link cl.mineduc.bienestar.ConfiguracionPruebas}.
 */
public class EnlacesDePrueba implements EnlacesDeAcuerdo {

    private final Map<Long, List<EnlaceAcuerdo>> enlaces = new ConcurrentHashMap<>();

    public void citar(long acuerdoId, EnlaceAcuerdo enlace) {
        enlaces.merge(acuerdoId, List.of(enlace),
                (actuales, nuevo) -> java.util.stream.Stream.concat(actuales.stream(), nuevo.stream()).toList());
    }

    @Override
    public List<EnlaceAcuerdo> enlaces(long acuerdoId) {
        return enlaces.getOrDefault(acuerdoId, List.of());
    }
}
