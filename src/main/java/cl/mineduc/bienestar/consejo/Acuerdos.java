package cl.mineduc.bienestar.consejo;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Interfaz pública para citar acuerdos del Consejo (RN-037): toda regla de beneficio, parámetro o resolución que se
 * registre desde el inicio de uso referencia el acuerdo que la aprueba.
 */
public interface Acuerdos {

    Optional<Acuerdo> buscar(long acuerdoId);

    /** Acuerdos de las sesiones desde la fecha indicada, la más reciente primero, para elegir en un formulario. */
    List<Acuerdo> recientes(LocalDate desde);

    /**
     * El acuerdo que se cita, que debe existir.
     *
     * @throws AcuerdoRequeridoException si no se indicó o no existe
     */
    Acuerdo exigir(Long acuerdoId);
}
