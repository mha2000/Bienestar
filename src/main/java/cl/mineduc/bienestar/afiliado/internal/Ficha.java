package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.persona.Rut;

/**
 * Ficha de un afiliado tal como está guardada. Público porque lo usan las plantillas.
 *
 * @param version  cambia con cada modificación de la ficha; se devuelve al guardar, para no pisar el cambio de otra
 *                 persona
 * @param regionId región de la comuna de su unidad; nula si no tiene (D-E2-3)
 */
public record Ficha(long id, int version, long personaId, Rut rut, String estado, boolean moroso, boolean habilitado,
        Long regionId, DatosFicha datos) {
}
