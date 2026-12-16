package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.persona.Antecedentes;

/**
 * Todo lo editable de la ficha de un afiliado: la identificación y los antecedentes viven en persona, y la afiliación
 * en este módulo. El RUT no está aquí porque no se edita (S-2). Público porque lo usan las plantillas.
 */
public record DatosFicha(String nombres, String apellidoPaterno, String apellidoMaterno, String correoInstitucional,
        Antecedentes antecedentes, DatosAfiliacion afiliacion) {

    public DatosFicha {
        nombres = limpiar(nombres);
        apellidoPaterno = limpiar(apellidoPaterno);
        apellidoMaterno = limpiar(apellidoMaterno);
        correoInstitucional = limpiar(correoInstitucional);
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
