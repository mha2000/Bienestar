package cl.mineduc.bienestar.persona.internal;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Junta los datos personales que cambian en una transacción y, solo si la transacción se confirma, envía un aviso por
 * persona a su primer correo registrado (D-E2-P1-4).
 *
 * <ul>
 * <li>El destinatario es el que había antes del primer cambio de la transacción.</li>
 * <li>Una persona creada en la misma transacción no recibe aviso: no hay un dato anterior que proteger.</li>
 * <li>Si el correo falla, el cambio ya está guardado; queda un log ERROR con
 * {@code evento=AVISO_CAMBIO_NO_ENVIADO}, sin datos personales.</li>
 * </ul>
 */
@Component
class AvisosDeCambio {

    private static final Logger LOG = LoggerFactory.getLogger(AvisosDeCambio.class);

    private final CorreoAvisos correo;

    AvisosDeCambio(CorreoAvisos correo) {
        this.correo = correo;
    }

    /** Lo que se sabe de una persona dentro de la transacción en curso. */
    private static final class Pendiente {
        private final String destinatario;
        private final String nombre;
        private final Set<String> datos = new LinkedHashSet<>();

        Pendiente(String destinatario, String nombre) {
            this.destinatario = destinatario;
            this.nombre = nombre;
        }
    }

    /**
     * Toma nota de la persona tal como está antes de modificarla. Solo cuenta la primera vez en la transacción: hay que
     * llamarlo antes de cada cambio.
     *
     * @param primerCorreo nulo si la persona todavía no tiene ninguno; entonces no se le puede avisar
     */
    void antesDeCambiar(long personaId, String primerCorreo, String nombre) {
        pendientes().computeIfAbsent(personaId, id -> new Pendiente(primerCorreo, nombre));
    }

    /** La persona se acaba de crear en esta transacción. */
    void creada(long personaId) {
        pendientes().put(personaId, new Pendiente(null, null));
    }

    /** Anota datos que cambiaron; requiere haber llamado antes a {@link #antesDeCambiar}. */
    void cambiaron(long personaId, Collection<String> datos) {
        pendientes().get(personaId).datos.addAll(datos);
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Pendiente> pendientes() {
        Map<Long, Pendiente> pendientes = (Map<Long, Pendiente>) TransactionSynchronizationManager.getResource(this);
        if (pendientes != null) {
            return pendientes;
        }
        Map<Long, Pendiente> nuevos = new HashMap<>();
        TransactionSynchronizationManager.bindResource(this, nuevos);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void suspend() {
                TransactionSynchronizationManager.unbindResource(AvisosDeCambio.this);
            }

            @Override
            public void resume() {
                TransactionSynchronizationManager.bindResource(AvisosDeCambio.this, nuevos);
            }

            @Override
            public void afterCommit() {
                nuevos.forEach(AvisosDeCambio.this::enviar);
            }

            @Override
            public void afterCompletion(int status) {
                TransactionSynchronizationManager.unbindResourceIfPossible(AvisosDeCambio.this);
            }
        });
        return nuevos;
    }

    private void enviar(Long personaId, Pendiente pendiente) {
        if (pendiente.destinatario == null || pendiente.datos.isEmpty()) {
            return;
        }
        try {
            correo.enviar(pendiente.destinatario, pendiente.nombre, List.copyOf(pendiente.datos));
        } catch (RuntimeException e) {
            // Sin el mensaje de la excepción: puede traer la dirección de correo
            LOG.error("No se envió el aviso de cambio de datos. evento=AVISO_CAMBIO_NO_ENVIADO personaId={} causa={}",
                    personaId, e.getClass().getSimpleName());
        }
    }
}
