package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Direccion;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import cl.mineduc.bienestar.persona.internal.AvisosCapturados;
import cl.mineduc.bienestar.persona.internal.AvisosCapturados.Aviso;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionTemplate;

/** Aviso al primer correo registrado cuando cambian los datos personales (D-E2-P1-4, E2-P1.6). */
@PruebaIntegracion
class AvisoDeCambioIT {

    @Autowired
    AfiliadosServicio servicio;

    @Autowired
    Personas personas;

    @Autowired
    AvisosCapturados avisos;

    @Autowired
    TransactionTemplate transaccion;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private String primero;
    private Rut rut;
    private long id;

    @BeforeEach
    void preparar() {
        UsuariosDePrueba.comenzarSesion(contexto, null, "Jefatura de Bienestar");
        datos = new FichasDePrueba(jdbc);
        primero = "primero." + UUID.randomUUID() + "@ejemplo.cl";
        rut = RutsDePrueba.nuevo();
        id = servicio.registrarExistente(rut, con(primero, "Inventada", null, datos.ficha(null).afiliacion()));
    }

    @AfterEach
    void restaurar() {
        avisos.fallar(false);
        SecurityContextHolder.clearContext();
    }

    private static DatosFicha con(String correoInstitucional, String paterno, Direccion particular,
            DatosAfiliacion afiliacion) {
        return new DatosFicha("Persona", paterno, null, correoInstitucional,
                new Antecedentes(LocalDate.of(1980, 3, 12), "F", null, particular, null, null), afiliacion);
    }

    private void guardar(DatosFicha ficha) {
        servicio.modificar(id, servicio.ficha(id).version(), ficha);
    }

    private DatosAfiliacion afiliacion() {
        return servicio.ficha(id).datos().afiliacion();
    }

    @Test
    @DisplayName("D-E2-P1-4: registrar a una persona nueva no envía aviso")
    void personaNueva() {
        assertThat(avisos.para(primero)).isEmpty();
    }

    @Test
    @DisplayName("D-E2-P1-4: cambiar el apellido avisa qué cambió, sin los valores")
    void cambioDeApellido() {
        guardar(con(primero, "Cambiada", null, afiliacion()));

        assertThat(avisos.para(primero)).singleElement()
                .satisfies(a -> assertThat(a.datosModificados()).containsExactly("apellido paterno"));
    }

    @Test
    @DisplayName("D-E2-P1-4: aunque se cambie el correo, los avisos siguen llegando al primero que se registró")
    void siempreAlPrimero() {
        String ajeno = "ajeno." + UUID.randomUUID() + "@otro-dominio.example";

        guardar(con(ajeno, "Inventada", null, afiliacion()));
        guardar(con(ajeno, "Inventada", new Direccion("Calle Inventada 9", null, null), afiliacion()));

        assertThat(avisos.para(primero)).extracting(Aviso::datosModificados)
                .containsExactly(List.of("correo institucional"), List.of("dirección particular"));
        assertThat(avisos.para(ajeno)).isEmpty();
    }

    @Test
    @DisplayName("D-E2-P1-4: un guardado que cambia varias cosas envía un solo aviso")
    void unSoloAviso() {
        DatosAfiliacion a = afiliacion();
        DatosAfiliacion casada = new DatosAfiliacion("CASADO", a.situacionLaboral(), a.calidadJuridica(),
                a.institucionId(), a.unidadId(), a.programaId(), a.escalafon(), a.grado(), a.asignacionProfesional(),
                a.rolMineduc(), a.subRol(), a.destacadoEn(), a.fechaIngresoInstitucion(), a.fechaAfiliacion(),
                a.fechaContinuidad(), a.afiliadoAntesDeJubilar(), a.institucionPrevisionalId(), a.institucionSaludId());

        guardar(con(primero, "Cambiada", new Direccion("Calle Inventada 9", null, null), casada));

        assertThat(avisos.para(primero)).singleElement().satisfies(aviso -> assertThat(aviso.datosModificados())
                .containsExactlyInAnyOrder("estado civil", "apellido paterno", "dirección particular"));
    }

    @Test
    @DisplayName("D-E2-P1-4: guardar sin cambios no avisa")
    void sinCambios() {
        guardar(servicio.ficha(id).datos());

        assertThat(avisos.para(primero)).isEmpty();
    }

    @Test
    @DisplayName("D-E2-P1-4: un cambio hecho desde persona, como el de la pantalla de usuarios, también avisa")
    void cambioDesdePersona() {
        personas.actualizar(servicio.ficha(id).personaId(),
                new DatosPersona(rut, "Persona Renombrada", "Inventada", null, primero));

        assertThat(avisos.para(primero)).singleElement()
                .satisfies(a -> assertThat(a.datosModificados()).containsExactly("nombres"));
    }

    @Test
    @DisplayName("D-E2-P1-4: si la transacción se revierte, no se envía nada")
    void transaccionRevertida() {
        long persona = servicio.ficha(id).personaId();

        assertThatThrownBy(() -> transaccion.executeWithoutResult(estado -> {
            personas.actualizar(persona, new DatosPersona(rut, "Persona", "Revertida", null, primero));
            throw new IllegalStateException("algo falló después");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(avisos.para(primero)).isEmpty();
    }

    @Test
    @DisplayName("D-E2-P1-4: si el correo de aviso falla, el cambio igual queda guardado")
    void correoCaido() {
        avisos.fallar(true);

        guardar(con(primero, "Cambiada", null, afiliacion()));

        assertThat(servicio.ficha(id).datos().apellidoPaterno()).isEqualTo("Cambiada");
    }

    @Test
    @DisplayName("D-E2-P1-4: a una persona que nunca tuvo correo no se le puede avisar; el primero que reciba queda fijo")
    void sinCorreo() {
        long sinCorreo = servicio.registrarExistente(RutsDePrueba.nuevo(),
                con(null, "Inventada", null, datos.ficha(null).afiliacion()));
        String tardio = "tardio." + UUID.randomUUID() + "@ejemplo.cl";

        servicio.modificar(sinCorreo, servicio.ficha(sinCorreo).version(), con(tardio, "Inventada", null, afiliacion()));
        assertThat(avisos.para(tardio)).isEmpty();

        servicio.modificar(sinCorreo, servicio.ficha(sinCorreo).version(), con(tardio, "Cambiada", null, afiliacion()));
        assertThat(avisos.para(tardio)).singleElement();
    }
}
