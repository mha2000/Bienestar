package cl.mineduc.bienestar.catalogo;

import java.time.LocalDate;
import java.util.Optional;

/** Interfaz pública de las reglas y topes por beneficio y sistema de salud (RF-CAT-002, RF-CAT-004). */
public interface ReglasDeBeneficio {

    /**
     * La regla del beneficio vigente en la fecha.
     *
     * @param sistemaSalud FONASA o ISAPRE; nulo para un subsidio que no depende de salud
     */
    Optional<ReglaVigente> vigente(long beneficioId, String sistemaSalud, LocalDate fecha);

    /**
     * RF-CAT-002: un beneficio es solicitable si está activo, tiene una regla vigente y la regla tiene un código
     * contable predeterminado.
     */
    boolean solicitable(long beneficioId, String sistemaSalud, LocalDate fecha);
}
