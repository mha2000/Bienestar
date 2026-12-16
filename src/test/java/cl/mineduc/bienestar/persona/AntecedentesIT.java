package cl.mineduc.bienestar.persona;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Antecedentes personales, direcciones y contactos (RF-AFI-002, E2-P1.2). Solo datos inventados. */
@PruebaIntegracion
@ComoUsuarioDePrueba
class AntecedentesIT {

    @Autowired
    Personas personas;

    @Autowired
    Auditoria auditoria;

    @Autowired
    JdbcTemplate jdbc;

    private Persona persona;
    private long santiago;
    private long valparaiso;

    @BeforeEach
    void preparar() {
        persona = personas.registrar(new DatosPersona(RutsDePrueba.nuevo(), "Persona", "Inventada", null, null));
        santiago = comuna("13101");
        valparaiso = comuna("05101");
    }

    private long comuna(String codigo) {
        return jdbc.queryForObject("select id from catalogo.comuna where codigo = ?", Long.class, codigo);
    }

    private Antecedentes completos() {
        return new Antecedentes(LocalDate.of(1980, 3, 12), "F", "personal@ejemplo.cl",
                new Direccion("Calle Inventada 123", valparaiso, "322000000"),
                new Direccion("Avenida Ficticia 456", santiago, "224000000"),
                List.of(new Contacto("Contacto Uno", "uno@ejemplo.cl", "900000001"),
                        new Contacto("Contacto Dos", null, "900000002")));
    }

    private void guardar(Antecedentes antecedentes) {
        personas.guardarAntecedentes(persona.id(), antecedentes);
    }

    @Test
    @DisplayName("RF-AFI-002: guarda y devuelve nacimiento, sexo, correo personal, direcciones y contactos")
    void guardarYLeer() {
        assertThat(personas.antecedentes(persona.id())).isEqualTo(Antecedentes.sinDatos());

        guardar(completos());

        assertThat(personas.antecedentes(persona.id())).isEqualTo(completos());
    }

    @Test
    @DisplayName("RF-ACC-005: audita los valores anterior y nuevo; sin cambios no audita")
    void auditaLosCambios() {
        guardar(completos());
        guardar(completos());

        List<EventoAuditoria> eventos = auditoria.buscarPorEntidad("persona", persona.id());
        assertThat(eventos).extracting(EventoAuditoria::accion).containsExactly("CREAR", "MODIFICAR");
        assertThat(eventos.get(1).antes()).containsEntry("correoPersonal", null);
        assertThat(eventos.get(1).despues()).containsEntry("correoPersonal", "personal@ejemplo.cl")
                .containsEntry("fechaNacimiento", "1980-03-12");
    }

    @Test
    @DisplayName("RF-AFI-002: actualizar nombres o correo institucional no borra los antecedentes")
    void actualizarIdentificacionConservaAntecedentes() {
        guardar(completos());

        personas.actualizar(persona.id(),
                new DatosPersona(persona.rut(), "Persona", "Inventada", "Nueva", "institucional@ejemplo.cl"));

        assertThat(personas.antecedentes(persona.id())).isEqualTo(completos());
    }

    @Test
    @DisplayName("RN-032, S-3: cambiar, quitar y volver a poner una dirección conserva las anteriores en la base")
    void direcciones() {
        guardar(completos());
        Antecedentes base = completos();
        Direccion nueva = new Direccion("Pasaje Nuevo 9", santiago, null);

        guardar(new Antecedentes(base.fechaNacimiento(), "F", base.correoPersonal(), nueva, base.laboral(),
                base.contactos()));
        assertThat(personas.antecedentes(persona.id()).particular()).isEqualTo(nueva);

        guardar(new Antecedentes(base.fechaNacimiento(), "F", base.correoPersonal(), null, base.laboral(),
                base.contactos()));
        assertThat(personas.antecedentes(persona.id()).particular().vacia()).isTrue();
        assertThat(personas.antecedentes(persona.id()).laboral()).isEqualTo(base.laboral());

        guardar(base);
        assertThat(personas.antecedentes(persona.id()).particular()).isEqualTo(base.particular());
        assertThat(filas("direccion", "tipo = 'PARTICULAR'")).isEqualTo(2);
        assertThat(filas("direccion", "tipo = 'PARTICULAR' and eliminado_en is null")).isOne();
    }

    @Test
    @DisplayName("RN-032, S-3: los contactos quitados quedan con borrado lógico; las filas en blanco no se guardan")
    void contactos() {
        guardar(completos());
        Antecedentes base = completos();

        guardar(new Antecedentes(base.fechaNacimiento(), "F", base.correoPersonal(), base.particular(), base.laboral(),
                List.of(new Contacto("  ", "", null), new Contacto(" Contacto Dos ", " ", "900000002"))));

        assertThat(personas.antecedentes(persona.id()).contactos())
                .containsExactly(new Contacto("Contacto Dos", null, "900000002"));
        assertThat(filas("contacto", "eliminado_en is not null")).isEqualTo(2);
    }

    private int filas(String tabla, String condicion) {
        return jdbc.queryForObject("select count(*) from persona." + tabla + " where persona_id = ? and " + condicion,
                Integer.class, persona.id());
    }

    @Test
    @DisplayName("Sección 10.9: nacimiento futuro o imposible, sexo y correo personal se validan")
    void validacionesPersonales() {
        rechaza(new Antecedentes(LocalDate.now().plusDays(2), null, null, null, null, null), "fecha_nacimiento",
                "La fecha no puede ser futura");
        rechaza(new Antecedentes(LocalDate.of(199, 1, 1), null, null, null, null, null), "fecha_nacimiento",
                "La fecha no es válida");
        rechaza(new Antecedentes(null, "X", null, null, null, null), "sexo", "Debe elegir el sexo");
        rechaza(new Antecedentes(null, null, "sin-arroba", null, null, null), "correo_personal",
                "El correo personal no es válido");
        rechaza(new Antecedentes(null, null, "a".repeat(145) + "@ejemplo.cl", null, null, null), "correo_personal",
                "El correo personal admite hasta 150 caracteres");
    }

    @Test
    @DisplayName("Sección 10.9, D-P6-3: largos de la dirección, comuna inexistente y comuna inactiva")
    void validacionesDeDireccion() {
        rechaza(conParticular(new Direccion("x".repeat(255), null, null)), "particular_calle",
                "La dirección particular admite hasta 254 caracteres");
        rechaza(conParticular(new Direccion(null, null, "9".repeat(141))), "particular_telefono",
                "El teléfono particular admite hasta 140 caracteres");
        rechaza(new Antecedentes(null, null, null, null, new Direccion("Calle", -1L, null), null), "laboral_comuna",
                "Debe elegir la comuna");

        long inactiva = jdbc.queryForObject("insert into catalogo.comuna (provincia_id, codigo, nombre, activo, "
                        + "creado_en) select provincia_id, 'ZP901', 'Comuna inactiva de prueba', false, now() "
                        + "from catalogo.comuna where id = ? returning id", Long.class, santiago);
        rechaza(conParticular(new Direccion("Calle", inactiva, null)), "particular_comuna",
                "La comuna elegida está inactiva");

        // Quien ya la tenía puede seguir guardando su ficha
        jdbc.update("insert into persona.direccion (persona_id, tipo, calle, comuna_id, creado_en) "
                + "values (?, 'PARTICULAR', 'Calle', ?, now())", persona.id(), inactiva);
        guardar(conParticular(new Direccion("Calle corregida", inactiva, null)));
        assertThat(personas.antecedentes(persona.id()).particular().calle()).isEqualTo("Calle corregida");
    }

    @Test
    @DisplayName("RF-AFI-002: un contacto exige nombre; se validan su correo, su teléfono y la cantidad")
    void validacionesDeContacto() {
        rechaza(conContactos(List.of(new Contacto(null, null, "900000003"))), "contacto_0_nombre",
                "Debe ingresar el nombre del contacto");
        rechaza(conContactos(List.of(new Contacto("Uno", null, null), new Contacto("Dos", "malo", null))),
                "contacto_1_correo", "El correo del contacto no es válido");
        rechaza(conContactos(List.of(new Contacto("Uno", null, "9".repeat(21)))), "contacto_0_telefono",
                "El teléfono del contacto admite hasta 20 caracteres");
        rechaza(conContactos(List.of(new Contacto("x".repeat(151), null, null))), "contacto_0_nombre",
                "El nombre del contacto admite hasta 150 caracteres");
        rechaza(conContactos(Collections.nCopies(21, new Contacto("Repetido", null, null))), "contactos",
                "Puede registrar hasta 20 contactos");
    }

    @Test
    @DisplayName("RF-AFI-002: un rechazo no guarda nada, ni siquiera los campos válidos")
    void rechazoNoGuardaNada() {
        Antecedentes base = completos();
        rechaza(new Antecedentes(base.fechaNacimiento(), "F", base.correoPersonal(), base.particular(), base.laboral(),
                List.of(new Contacto(null, null, "900000003"))), "contacto_0_nombre",
                "Debe ingresar el nombre del contacto");

        assertThat(personas.antecedentes(persona.id())).isEqualTo(Antecedentes.sinDatos());
    }

    @Test
    @DisplayName("RF-AFI-002: una persona que no existe")
    void personaInexistente() {
        assertThatThrownBy(() -> personas.antecedentes(-1)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> personas.guardarAntecedentes(-1, Antecedentes.sinDatos()))
                .isInstanceOf(NoSuchElementException.class);
    }

    private static Antecedentes conParticular(Direccion direccion) {
        return new Antecedentes(null, null, null, direccion, null, null);
    }

    private static Antecedentes conContactos(List<Contacto> contactos) {
        return new Antecedentes(null, null, null, null, null, contactos);
    }

    private void rechaza(Antecedentes antecedentes, String campo, String mensaje) {
        assertThatThrownBy(() -> guardar(antecedentes)).as(mensaje)
                .isInstanceOfSatisfying(AntecedenteInvalidoException.class, e -> {
                    assertThat(e.campo()).isEqualTo(campo);
                    assertThat(e).hasMessage(mensaje);
                });
    }
}
