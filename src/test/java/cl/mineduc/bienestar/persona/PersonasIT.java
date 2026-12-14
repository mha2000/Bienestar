package cl.mineduc.bienestar.persona;

import static cl.mineduc.bienestar.ConfiguracionPruebas.USUARIO_PRUEBA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@PruebaIntegracion
@ComoUsuarioDePrueba
class PersonasIT {

    @Autowired
    Personas personas;

    @Autowired
    Auditoria auditoria;

    @Test
    @DisplayName("RF-ACC-003: registra una persona por RUT y la encuentra por RUT y por id")
    void registrarYBuscar() {
        Rut rut = RutsDePrueba.nuevo();

        Persona persona = personas.registrar(new DatosPersona(rut, "Persona", "Inventada", "Uno", "p1@ejemplo.cl"));

        assertThat(personas.buscarPorRut(rut)).contains(persona);
        assertThat(personas.buscar(persona.id())).contains(persona);
        assertThat(persona.datos().nombreCompleto()).isEqualTo("Persona Inventada Uno");
        assertThat(auditoria.buscarPorEntidad("persona", persona.id()))
                .singleElement()
                .satisfies(e -> {
                    assertThat(e.accion()).isEqualTo("CREAR");
                    assertThat(e.usuarioId()).isEqualTo(USUARIO_PRUEBA);
                    assertThat(e.despues()).containsEntry("rut", rut.valor());
                });
    }

    @Test
    @DisplayName("RF-ACC-003: el RUT es único por persona")
    void rutUnico() {
        Rut rut = RutsDePrueba.nuevo();
        personas.registrar(new DatosPersona(rut, "Persona", null, null, null));

        assertThatThrownBy(() -> personas.registrar(new DatosPersona(rut, "Otra", null, null, null)))
                .isInstanceOf(PersonaYaRegistradaException.class)
                .hasMessage("Ya existe una persona con ese RUT");
        assertThat(personas.buscarPorRut(RutsDePrueba.nuevo())).isEmpty();
    }

    @Test
    @DisplayName("RF-ACC-005: actualizar audita los valores anterior y nuevo; sin cambios no audita")
    void actualizar() {
        Rut rut = RutsDePrueba.nuevo();
        Persona persona = personas.registrar(new DatosPersona(rut, "Persona", "Inventada", null, null));

        personas.actualizar(persona.id(), new DatosPersona(rut, "Persona", "Inventada", "Dos", "p2@ejemplo.cl"));
        personas.actualizar(persona.id(), new DatosPersona(rut, "Persona", "Inventada", "Dos", "p2@ejemplo.cl"));

        assertThat(personas.buscar(persona.id()).orElseThrow().datos().correoInstitucional()).isEqualTo("p2@ejemplo.cl");
        assertThat(auditoria.buscarPorEntidad("persona", persona.id()))
                .extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "MODIFICAR");
        assertThat(auditoria.buscarPorEntidad("persona", persona.id()).get(1).antes())
                .containsEntry("apellidoMaterno", null);
        assertThatThrownBy(() -> personas.actualizar(persona.id(),
                new DatosPersona(RutsDePrueba.nuevo(), "Persona", null, null, null)))
                .hasMessage("El RUT de una persona no cambia");
        assertThatThrownBy(() -> personas.actualizar(-1, new DatosPersona(rut, "X", null, null, null)))
                .isInstanceOf(NoSuchElementException.class);
    }
}
