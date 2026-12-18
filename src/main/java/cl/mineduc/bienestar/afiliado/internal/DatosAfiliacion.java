package cl.mineduc.bienestar.afiliado.internal;

import java.time.LocalDate;

/**
 * Lo que se registra de la afiliación misma: situación laboral, previsión y salud (RF-AFI-002; sección 10.6 del DRS).
 * Los textos en blanco quedan nulos. Público porque lo usan las plantillas.
 */
public record DatosAfiliacion(String estadoCivil, String situacionLaboral, String calidadJuridica, Long institucionId,
        Long unidadId, Long programaId, String escalafon, Integer grado, Boolean asignacionProfesional,
        String rolMineduc, String subRol, String destacadoEn, LocalDate fechaIngresoInstitucion,
        LocalDate fechaAfiliacion, LocalDate fechaContinuidad, Boolean afiliadoAntesDeJubilar,
        Long institucionPrevisionalId, Long institucionSaludId) {

    public DatosAfiliacion {
        estadoCivil = limpiar(estadoCivil);
        situacionLaboral = limpiar(situacionLaboral);
        calidadJuridica = limpiar(calidadJuridica);
        escalafon = limpiar(escalafon);
        rolMineduc = limpiar(rolMineduc);
        subRol = limpiar(subRol);
        destacadoEn = limpiar(destacadoEn);
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
