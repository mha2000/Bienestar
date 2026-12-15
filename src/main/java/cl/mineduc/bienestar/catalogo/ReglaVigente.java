package cl.mineduc.bienestar.catalogo;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Regla de un beneficio vigente en una fecha (RF-CAT-004), tal como la usan otros módulos. Quien la aplica copia
 * porcentaje, tope y código contable en su registro, para que un cambio posterior no lo altere (RN-008).
 *
 * @param sistemaSalud    FONASA o ISAPRE; nulo en un subsidio que no depende de salud
 * @param porcentaje      nulo si la regla no lo fija
 * @param topeBeneficio   tope por beneficio en pesos; nulo si no tiene
 * @param topeAnual       tope anual en pesos; nulo si no tiene
 * @param vigenteHasta    nula si rige hasta el fin del año
 * @param codigoContable  código contable predeterminado; nulo si falta, y entonces el beneficio no es solicitable
 */
public record ReglaVigente(long id, long beneficioId, String sistemaSalud, int anio, BigDecimal porcentaje,
        BigDecimal topeBeneficio, BigDecimal topeAnual, boolean topePorValorPagado, LocalDate vigenteDesde,
        LocalDate vigenteHasta, Long acuerdoId, String codigoContable) {
}
