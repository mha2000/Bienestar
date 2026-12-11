package cl.mineduc.bienestar.auditoria;

import java.util.List;

/** Interfaz pública del módulo de auditoría. */
public interface Auditoria {

    /**
     * Registra un evento dentro de la transacción en curso. Si el evento no se puede guardar, la excepción
     * revierte la operación completa (RF-ACC-005).
     *
     * @throws org.springframework.transaction.IllegalTransactionStateException si no hay una transacción activa
     */
    void registrar(NuevoEvento evento);

    /** Eventos de una entidad, del más antiguo al más reciente. */
    List<EventoAuditoria> buscarPorEntidad(String entidad, long entidadId);
}
