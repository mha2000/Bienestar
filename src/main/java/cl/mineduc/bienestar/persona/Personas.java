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
}
