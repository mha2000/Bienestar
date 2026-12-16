package cl.mineduc.bienestar.persona.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Persona;
import cl.mineduc.bienestar.persona.PersonaModificada;
import cl.mineduc.bienestar.persona.PersonaYaRegistradaException;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PersonasServicio implements Personas {

    private static final String MODULO = "persona";
    private static final String ENTIDAD = "persona";

    private final PersonaRepositorio repositorio;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;
    private final AntecedentesServicio antecedentes;
    private final ApplicationEventPublisher eventos;

    PersonasServicio(PersonaRepositorio repositorio, Auditoria auditoria, ObjectProvider<UsuarioActual> usuarioActual,
            AntecedentesServicio antecedentes, ApplicationEventPublisher eventos) {
        this.antecedentes = antecedentes;
        this.eventos = eventos;
        this.repositorio = repositorio;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Persona> buscarPorRut(Rut rut) {
        return repositorio.findByRut(rut.valor()).map(PersonaEntidad::aPersona);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Persona> buscar(long personaId) {
        return repositorio.findById(personaId).map(PersonaEntidad::aPersona);
    }

    @Override
    @Transactional
    public Persona registrar(DatosPersona datos) {
        if (repositorio.existsByRut(datos.rut().valor())) {
            throw new PersonaYaRegistradaException();
        }
        PersonaEntidad persona = repositorio.saveAndFlush(PersonaEntidad.nueva(datos, ahora(), usuario()));
        auditoria.registrar(NuevoEvento.creacion(MODULO, ENTIDAD, persona.getId(), persona.valores()));
        return persona.aPersona();
    }

    @Override
    @Transactional
    public Persona actualizar(long personaId, DatosPersona datos) {
        PersonaEntidad persona = repositorio.findById(personaId)
                .orElseThrow(() -> new NoSuchElementException("No existe la persona " + personaId));
        if (!persona.aPersona().rut().equals(datos.rut())) {
            throw new IllegalArgumentException("El RUT de una persona no cambia");
        }
        Map<String, Object> antes = persona.valores();
        persona.actualizar(datos, ahora(), usuario());
        repositorio.saveAndFlush(persona);
        Map<String, Object> despues = persona.valores();
        if (!antes.equals(despues)) {
            auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, personaId, "MODIFICAR", antes, despues));
            eventos.publishEvent(new PersonaModificada(persona.aPersona()));
        }
        return persona.aPersona();
    }

    @Override
    @Transactional(readOnly = true)
    public Antecedentes antecedentes(long personaId) {
        return antecedentes.leer(personaId);
    }

    @Override
    @Transactional
    public void guardarAntecedentes(long personaId, Antecedentes datos) {
        antecedentes.guardar(personaId, datos);
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    private static Instant ahora() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
