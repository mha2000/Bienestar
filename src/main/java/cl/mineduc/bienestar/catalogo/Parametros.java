package cl.mineduc.bienestar.catalogo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Interfaz pública de los parámetros con vigencia que define el Consejo (RF-CAT-004, RN-056), por ejemplo plazos de
 * atención o el tope anual por afiliado (S-5). Quien usa un valor lo copia en su registro, con la fecha (RN-008).
 */
public interface Parametros {

    /** Valor de un parámetro vigente en una fecha. */
    record ParametroVigente(long id, String codigo, BigDecimal valor, LocalDate vigenteDesde, LocalDate vigenteHasta,
            Long acuerdoId) {
    }

    /** El valor del código vigente en la fecha; vacío si no hay ninguno. */
    Optional<ParametroVigente> vigente(String codigo, LocalDate fecha);
}
