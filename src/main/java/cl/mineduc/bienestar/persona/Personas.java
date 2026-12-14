package cl.mineduc.bienestar.persona;

import java.util.Optional;

/** Interfaz pública del módulo persona. Registrar y actualizar quedan auditados (RF-ACC-005). */
public interface Personas {

    Optional<Persona> buscarPorRut(Rut rut);

    Optional<Persona> buscar(long personaId);

    /** @throws PersonaYaRegistradaException si el RUT ya pertenece a otra persona */
    Persona registrar(DatosPersona datos);

    /** Actualiza nombres, apellidos y correo; el RUT no cambia. */
    Persona actualizar(long personaId, DatosPersona datos);
}
