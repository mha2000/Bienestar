package cl.mineduc.bienestar.consejo;

import java.util.List;

/**
 * La implementa cada módulo que cita acuerdos (catalogo, afiliados), para que la ficha del acuerdo muestre qué
 * registros lo citan (RF-CSJ-002) sin que consejo dependa de esos módulos.
 */
public interface EnlacesDeAcuerdo {

    List<EnlaceAcuerdo> enlaces(long acuerdoId);
}
