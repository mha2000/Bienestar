package cl.mineduc.bienestar.persona;

import java.util.Optional;

/** Interfaz pública del módulo persona. Registrar y actualizar quedan auditados (RF-ACC-005). */
public interface Personas {

    Optional<Persona> buscarPorRut(Rut rut);

    Optional<Persona> buscar(long personaId);

    /** @throws PersonaYaRegistradaException si el RUT ya pertenece a otra persona */
    Persona registrar(DatosPersona datos);

    /** Actualiza nombres, apellidos y correo institucional; el RUT y los antecedentes no cambian. */
    Persona actualizar(long personaId, DatosPersona datos);

    /**
     * Nacimiento, sexo, correo personal, direcciones y contactos de la persona (RF-AFI-002).
     *
     * @throws java.util.NoSuchElementException si la persona no existe
     */
    Antecedentes antecedentes(long personaId);

    /**
     * Reemplaza los antecedentes de la persona, con auditoría. Sin cambios, no hace nada.
     *
     * @throws AntecedenteInvalidoException     si algún dato no es válido
     * @throws java.util.NoSuchElementException si la persona no existe
     */
    void guardarAntecedentes(long personaId, Antecedentes antecedentes);

    /**
     * Comprueba que estos antecedentes se podrían guardar en una persona nueva, sin guardar nada. Lo usa quien los
     * reúne antes de que la persona exista, como la solicitud de incorporación.
     *
     * @throws AntecedenteInvalidoException si algún dato no es válido
     */
    void validarAntecedentes(Antecedentes antecedentes);

    /**
     * Avisa a la persona, en su primer correo registrado, que cambiaron datos suyos que guarda otro módulo (D-E2-P1-4).
     * Los cambios que hace {@code Personas} ya se avisan solos. Se llama dentro de la transacción del cambio: todo lo
     * que cambie en ella sale en un solo correo, y nada sale si se revierte.
     *
     * @param datos nombres de los datos que cambian, sin sus valores; por ejemplo «estado civil»
     */
    void avisarCambio(long personaId, java.util.Set<String> datos);
}
