package cl.mineduc.bienestar.afiliado.internal;

import static cl.mineduc.bienestar.afiliado.internal.FichasDePrueba.afiliacion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.persona.AntecedenteInvalidoException;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.Contacto;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Direccion;
import cl.mineduc.bienestar.persona.Persona;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

/** Ficha de afiliados: registro de existentes, edición, anulación y alcance (E2-P1.3). Solo datos inventados. */
@PruebaIntegracion
class AfiliadosIT {

    @Autowired
    AfiliadosServicio servicio;

    @Autowired
    Personas personas;

    @Autowired
    Auditoria auditoria;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private long unidad;

    @BeforeEach
    void preparar() {
        datos = new FichasDePrueba(jdbc);
        unidad = datos.unidad("05101");
        como("Jefatura de Bienestar");
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    private void como(String... perfiles) {
        UsuariosDePrueba.comenzarSesion(contexto, null, perfiles);
    }

    private void comoCoordinacion(String codigoRegion) {
        UsuariosDePrueba.comenzarSesion(contexto, datos.region(codigoRegion), "Coordinación regional");
    }

    private long registrar() {
        return servicio.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(unidad));
    }

    @Test
    @DisplayName("RF-AFI-002, D-E2-P1-1: la Jefatura registra a un afiliado existente, con persona, ficha y auditoría")
    void registrarExistente() {
        Rut rut = RutsDePrueba.nuevo();
        DatosFicha base = datos.ficha(unidad);
        DatosFicha completa = new DatosFicha(base.nombres(), base.apellidoPaterno(), base.apellidoMaterno(),
                base.correoInstitucional(),
                new Antecedentes(LocalDate.of(1975, 7, 1), "M", "personal@ejemplo.cl",
                        new Direccion("Calle Inventada 1", datos.comuna("05101"), "322000000"), null,
                        List.of(new Contacto("Contacto Uno", null, "900000001"))),
                new DatosAfiliacion("CASADO", "ACTIVO", "PLANTA", datos.institucion(), unidad, null, "PROFESIONAL", 12,
                        true, "ROL1", "S1", "Destino inventado", LocalDate.of(2001, 1, 2), LocalDate.of(2003, 5, 6),
                        LocalDate.of(2004, 7, 8), null, null, null));

        long id = servicio.registrarExistente(rut, completa);

        Ficha ficha = servicio.ficha(id);
        assertThat(ficha.rut()).isEqualTo(rut);
        assertThat(ficha.estado()).isEqualTo("VIGENTE");
        assertThat(ficha.habilitado()).isTrue();
        assertThat(ficha.moroso()).isFalse();
        assertThat(ficha.regionId()).isEqualTo(datos.region("05"));
        assertThat(ficha.datos()).isEqualTo(completa);
        assertThat(personas.buscarPorRut(rut)).map(Persona::id).contains(ficha.personaId());
        assertThat(auditoria.buscarPorEntidad("afiliado", id)).singleElement()
                .satisfies(e -> {
                    assertThat(e.accion()).isEqualTo("CREAR");
                    assertThat(e.usuarioId()).isNotNull();
                });
    }

    @Test
    @DisplayName("D-E2-P1-1: Beneficios, el Administrador y la suma de dos perfiles no registran afiliados existentes")
    void soloLaJefaturaRegistra() {
        for (String[] perfiles : new String[][] {{"Beneficios"}, {"Administrador"}, {"Finanzas"},
                {"Beneficios", "Jefe de Finanzas"}}) {
            como(perfiles);
            assertThatThrownBy(() -> registrar()).as(String.join(" + ", perfiles))
                    .isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> servicio.personaParaRegistrar(RutsDePrueba.nuevo()))
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    @DisplayName("RF-AFI-002: una persona que ya está en el sistema se reutiliza; si ya es vigente, se rechaza")
    void personaExistente() {
        Rut rut = RutsDePrueba.nuevo();
        Persona usuaria = personas.registrar(new DatosPersona(rut, "Persona", "Previa", null, null));
        assertThat(servicio.personaParaRegistrar(rut)).contains(usuaria);
        assertThat(servicio.personaParaRegistrar(RutsDePrueba.nuevo())).isEmpty();

        long id = servicio.registrarExistente(rut, datos.ficha(unidad));

        assertThat(servicio.ficha(id).personaId()).isEqualTo(usuaria.id());
        assertThat(personas.buscar(usuaria.id()).orElseThrow().datos().apellidoPaterno()).isEqualTo("Inventada");
        assertThatThrownBy(() -> servicio.personaParaRegistrar(rut))
                .hasMessage("Esta persona ya es afiliada vigente");
        assertThatThrownBy(() -> servicio.registrarExistente(rut, datos.ficha(unidad)))
                .hasMessage("Esta persona ya es afiliada vigente");
    }

    @Test
    @DisplayName("RN-002, S-1: honorarios y los campos obligatorios")
    void obligatorios() {
        Long institucion = datos.institucion();
        LocalDate fecha = LocalDate.of(2015, 4, 1);
        rechaza(datos.con(afiliacion("ACTIVO", "HONORARIOS", institucion, unidad, fecha)), "calidad_juridica",
                "Las personas a honorarios no pueden afiliarse");
        rechaza(datos.con(afiliacion("ACTIVO", null, institucion, unidad, fecha)), "calidad_juridica",
                "Debe elegir la calidad jurídica");
        rechaza(datos.con(afiliacion(null, "PLANTA", institucion, unidad, fecha)), "situacion_laboral",
                "Debe elegir la situación laboral");
        rechaza(datos.con(afiliacion("ACTIVO", "PLANTA", null, unidad, fecha)), "institucion_id",
                "Debe elegir la institución");
        rechaza(datos.con(afiliacion("ACTIVO", "PLANTA", institucion, unidad, null)), "fecha_afiliacion",
                "Debe ingresar la fecha de afiliación");

        DatosFicha base = datos.ficha(unidad);
        rechaza(new DatosFicha(" ", "Inventada", null, null, base.antecedentes(), base.afiliacion()), "nombres",
                "Debe ingresar los nombres");
        rechaza(new DatosFicha("Persona", null, null, null, base.antecedentes(), base.afiliacion()),
                "apellido_paterno", "Debe ingresar el apellido paterno");
        rechaza(new DatosFicha("Persona", "Inventada", null, null, new Antecedentes(null, "F", null, null, null, null),
                base.afiliacion()), "fecha_nacimiento", "Debe ingresar la fecha de nacimiento");
        rechaza(new DatosFicha("Persona", "Inventada", null, null,
                new Antecedentes(LocalDate.of(1980, 1, 1), null, null, null, null, null), base.afiliacion()), "sexo",
                "Debe elegir el sexo");
    }

    @Test
    @DisplayName("S-1, RN-049: a un jubilado no se le exige calidad jurídica ni unidad")
    void jubilado() {
        long id = servicio.registrarExistente(RutsDePrueba.nuevo(),
                datos.con(afiliacion("JUBILADO", null, datos.institucion(), null, LocalDate.of(1999, 1, 1))));

        assertThat(servicio.ficha(id).regionId()).isNull();
    }

    @Test
    @DisplayName("Sección 10.9: listas, largos, catálogos y fechas")
    void validaciones() {
        Long inst = datos.institucion();
        LocalDate hoy = LocalDate.of(2015, 4, 1);
        rechaza(datos.con(afiliacion("OTRA", "PLANTA", inst, unidad, hoy)), "situacion_laboral",
                "Debe elegir la situación laboral");
        rechaza(datos.con(afiliacion("ACTIVO", "OTRA", inst, unidad, hoy)), "calidad_juridica",
                "Debe elegir la calidad jurídica");
        rechaza(datos.con(afiliacion("ACTIVO", "PLANTA", -1L, unidad, hoy)), "institucion_id",
                "Debe elegir la institución");
        rechaza(datos.con(afiliacion("ACTIVO", "PLANTA", inst, -1L, hoy)), "unidad_id", "Debe elegir la unidad");
        rechaza(datos.con(afiliacion("ACTIVO", "PLANTA", inst, unidad, LocalDate.now().plusDays(2))), "fecha_afiliacion",
                "La fecha no puede ser futura");
        rechaza(datos.con(afiliacion("ACTIVO", "PLANTA", inst, unidad, LocalDate.of(199, 1, 1))), "fecha_afiliacion",
                "La fecha no es válida");
        rechaza(con("estado", null, null), "estado_civil", "Debe elegir el estado civil");
        rechaza(con(null, "JEFE", null), "escalafon", "Debe elegir el escalafón");
        rechaza(con(null, null, 0), "grado", "El grado debe estar entre 1 y 99");
        DatosFicha base = datos.ficha(unidad);
        rechaza(new DatosFicha("x".repeat(101), "Inventada", null, null, base.antecedentes(), base.afiliacion()),
                "nombres", "Los nombres admiten hasta 100 caracteres");
        rechaza(new DatosFicha("Persona", "Inventada", null, "sin-arroba", base.antecedentes(), base.afiliacion()),
                "correo_institucional", "El correo institucional no es válido");
    }

    private DatosFicha con(String estadoCivil, String escalafon, Integer grado) {
        return datos.con(new DatosAfiliacion(estadoCivil, "ACTIVO", "PLANTA", datos.institucion(), unidad, null,
                escalafon, grado, null, null, null, null, null, LocalDate.of(2015, 4, 1), null, null, null, null));
    }

    @Test
    @DisplayName("D-P6-3: una unidad desactivada no se elige, pero se conserva en quien ya la tenía")
    void unidadInactiva() {
        long id = registrar();
        jdbc.update("update catalogo.unidad set activo = false where id = ?", unidad);

        rechaza(datos.ficha(unidad), "unidad_id", "La unidad elegida está inactiva");
        Ficha ficha = servicio.ficha(id);
        servicio.modificar(id, ficha.version(), datos.con(new DatosAfiliacion("VIUDO", "ACTIVO", "CONTRATA",
                datos.institucion(), unidad, null, null, null, null, null, null, null, null, LocalDate.of(2015, 4, 1),
                null, null, null, null)));
        assertThat(servicio.ficha(id).datos().afiliacion().estadoCivil()).isEqualTo("VIUDO");
    }

    @Test
    @DisplayName("RF-AFI-002: aceptación, un cambio de unidad se ve en la ficha y la auditoría guarda la anterior")
    void cambioDeUnidad() {
        long id = registrar();
        long otra = datos.unidad("13101");
        como("Beneficios");
        Ficha ficha = servicio.ficha(id);

        servicio.modificar(id, ficha.version(), datos.ficha(otra));

        Ficha despues = servicio.ficha(id);
        assertThat(despues.datos().afiliacion().unidadId()).isEqualTo(otra);
        assertThat(despues.regionId()).isEqualTo(datos.region("13"));
        assertThat(despues.version()).isEqualTo(ficha.version() + 1);
        List<EventoAuditoria> eventos = auditoria.buscarPorEntidad("afiliado", id);
        assertThat(eventos).extracting(EventoAuditoria::accion).containsExactly("CREAR", "MODIFICAR");
        assertThat(((Number) eventos.get(1).antes().get("unidadId")).longValue()).isEqualTo(unidad);
        assertThat(((Number) eventos.get(1).despues().get("unidadId")).longValue()).isEqualTo(otra);
    }

    @Test
    @DisplayName("RF-AFI-002: guardar sin cambios no modifica ni audita; una versión antigua no pisa el cambio de otra persona")
    void versiones() {
        long id = registrar();
        Ficha ficha = servicio.ficha(id);

        servicio.modificar(id, ficha.version(), ficha.datos());
        assertThat(servicio.ficha(id).version()).isEqualTo(ficha.version());
        assertThat(auditoria.buscarPorEntidad("afiliado", id)).hasSize(1);

        servicio.modificar(id, ficha.version(), datos.ficha(datos.unidad("13101")));
        assertThatThrownBy(() -> servicio.modificar(id, ficha.version(), datos.ficha(unidad)))
                .hasMessage("Otra persona modificó esta ficha. Vuelva a abrirla antes de guardar");
    }

    @Test
    @DisplayName("RF-AFI-002: si un antecedente no es válido, no se guarda ninguna parte de la ficha")
    void todoONada() {
        long id = registrar();
        Ficha ficha = servicio.ficha(id);
        DatosFicha malos = new DatosFicha("Nombre Cambiado", "Inventada", null, null,
                new Antecedentes(LocalDate.of(1980, 3, 12), "F", "sin-arroba", null, null, null),
                datos.ficha(datos.unidad("13101")).afiliacion());

        assertThatThrownBy(() -> servicio.modificar(id, ficha.version(), malos))
                .isInstanceOf(AntecedenteInvalidoException.class).hasMessage("El correo personal no es válido");

        assertThat(servicio.ficha(id)).isEqualTo(ficha);
    }

    @Test
    @DisplayName("RN-028, C-02: la Coordinación regional ve la ficha de su región y no la modifica; otra región no existe")
    void coordinacion() {
        long id = registrar();
        long sinRegion = servicio.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(null));

        comoCoordinacion("05");
        Ficha ficha = servicio.ficha(id);
        assertThatThrownBy(() -> servicio.modificar(id, ficha.version(), ficha.datos()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servicio.ficha(sinRegion)).isInstanceOf(NoSuchElementException.class);

        comoCoordinacion("13");
        assertThatThrownBy(() -> servicio.ficha(id)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> servicio.modificar(id, ficha.version(), ficha.datos()))
                .isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> servicio.anular(id, "Motivo")).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("P-04: el Jefe de Finanzas y Finanzas ven la ficha y no la modifican ni la anulan")
    void soloLectura() {
        long id = registrar();
        for (String perfil : new String[] {"Finanzas", "Jefe de Finanzas"}) {
            como(perfil);
            Ficha ficha = servicio.ficha(id);
            assertThatThrownBy(() -> servicio.modificar(id, ficha.version(), ficha.datos())).as(perfil)
                    .isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> servicio.anular(id, "Motivo")).as(perfil)
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    @DisplayName("Sin sesión no se ve ninguna ficha")
    void sinSesion() {
        long id = registrar();
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> servicio.ficha(id)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("S-2, RN-032: el Administrador anula con motivo; la ficha deja de verse y la persona se registra de nuevo")
    void anular() {
        Rut rut = RutsDePrueba.nuevo();
        long id = servicio.registrarExistente(rut, datos.ficha(unidad));

        assertThatThrownBy(() -> servicio.anular(id, "Motivo")).as("la Jefatura no anula")
                .isInstanceOf(AccessDeniedException.class);
        como("Administrador");
        assertThatThrownBy(() -> servicio.anular(id, "  ")).hasMessage("Debe ingresar el motivo de la anulación");
        assertThatThrownBy(() -> servicio.anular(id, "x".repeat(301)))
                .hasMessage("El motivo admite hasta 300 caracteres");

        servicio.anular(id, " Se registró en la unidad equivocada ");

        assertThatThrownBy(() -> servicio.ficha(id)).isInstanceOf(NoSuchElementException.class);
        assertThat(jdbc.queryForObject("select motivo_anulacion from afiliado.afiliado where id = ?", String.class, id))
                .isEqualTo("Se registró en la unidad equivocada");
        assertThat(auditoria.buscarPorEntidad("afiliado", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "ANULAR");
        como("Jefatura de Bienestar");
        assertThat(servicio.registrarExistente(rut, datos.ficha(unidad))).isNotEqualTo(id);
    }

    private void rechaza(DatosFicha ficha, String campo, String mensaje) {
        assertThatThrownBy(() -> servicio.registrarExistente(RutsDePrueba.nuevo(), ficha)).as(mensaje)
                .isInstanceOfSatisfying(AfiliadoInvalidoException.class, e -> {
                    assertThat(e.campo()).isEqualTo(campo);
                    assertThat(e).hasMessage(mensaje);
                });
    }
}
