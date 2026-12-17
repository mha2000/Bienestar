package cl.mineduc.bienestar.afiliado.internal;

import static cl.mineduc.bienestar.afiliado.internal.FichasDePrueba.afiliacion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.afiliado.internal.Solicitud.Estado;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import cl.mineduc.bienestar.documento.Documentos;
import cl.mineduc.bienestar.documento.NuevoDocumento;
import cl.mineduc.bienestar.persona.AntecedenteInvalidoException;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Direccion;
import cl.mineduc.bienestar.persona.Persona;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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

/** Solicitud de incorporación: folio, estados y quién puede cambiarlos (RF-AFI-001, E2-P2.1). Datos inventados. */
@PruebaIntegracion
class SolicitudesIT {

    @Autowired
    SolicitudesServicio servicio;

    @Autowired
    AfiliadosServicio afiliados;

    @Autowired
    Personas personas;

    @Autowired
    Documentos documentos;

    @Autowired
    Auditoria auditoria;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private DatosFicha completa;
    private int anio;

    @BeforeEach
    void preparar() {
        datos = new FichasDePrueba(jdbc);
        anio = LocalDate.now(ValidadorFicha.ZONA).getYear();
        jdbc.update("insert into catalogo.proceso_anual (anio, abierto_en, creado_en) values (?, current_date, now()) "
                + "on conflict (anio) do nothing", anio);
        for (ProcesoFolio proceso : ProcesoFolio.values()) {
            jdbc.update("insert into catalogo.folio_secuencia (proceso, anio) values (?, ?) on conflict do nothing",
                    proceso.name(), anio);
        }
        completa = datos.con(afiliacion(null, "CONTRATA", datos.institucion(), datos.unidad("05101"), null));
        como("Beneficios");
    }

    @AfterEach
    void salir() {
        jdbc.update("update catalogo.proceso_anual set cerrado_en = null where anio = ?", anio);
        SecurityContextHolder.clearContext();
    }

    private void como(String... perfiles) {
        UsuariosDePrueba.comenzarSesion(contexto, null, perfiles);
    }

    private long crear() {
        return servicio.crear(RutsDePrueba.nuevo(), completa);
    }

    private void adjuntar(long id, Adjunto... adjuntos) {
        for (Adjunto adjunto : adjuntos) {
            documentos.guardar(new NuevoDocumento(adjunto.name(), "inventado.pdf", Adjunto.ENTIDAD, id),
                    "%PDF-1.7\n% inventado\n%%EOF".getBytes(StandardCharsets.US_ASCII));
        }
    }

    private int version(long id) {
        return servicio.leer(id).version();
    }

    /** Una solicitud ingresada y enviada por Beneficios; deja la sesión de la Jefatura. */
    private long enRevision() {
        long id = crear();
        adjuntar(id, Adjunto.FORMULARIO_AFILIACION, Adjunto.LIQUIDACION_SUELDO, Adjunto.DESIGNACION_BENEFICIARIO);
        servicio.enviar(id, version(id));
        como("Jefatura de Bienestar");
        return id;
    }

    @Test
    @DisplayName("RF-AFI-001: se ingresa en preparación, con folio del año, fecha de recepción y sus datos")
    void crearConFolio() {
        long primera = crear();
        long segunda = crear();

        Solicitud solicitud = servicio.leer(primera);
        assertThat(solicitud.estado()).isEqualTo(Estado.EN_PREPARACION);
        assertThat(solicitud.folioAnio()).isEqualTo(anio);
        assertThat(solicitud.fechaRecepcion()).isEqualTo(LocalDate.now(ValidadorFicha.ZONA));
        assertThat(solicitud.datos()).isEqualTo(completa);
        assertThat(servicio.leer(segunda).folio()).isEqualTo(solicitud.folio() + 1);
        assertThat(auditoria.buscarPorEntidad("solicitud_incorporacion", primera))
                .extracting(EventoAuditoria::accion).containsExactly("CREAR");
    }

    @Test
    @DisplayName("RN-011: sin el año abierto no se ingresan solicitudes")
    void anioCerrado() {
        jdbc.update("update catalogo.proceso_anual set cerrado_en = current_date where anio = ?", anio);

        assertThatThrownBy(this::crear).isInstanceOf(AfiliadoInvalidoException.class)
                .hasMessage("El proceso anual " + anio + " no está abierto");
    }

    @Test
    @DisplayName("S-4: una sola solicitud abierta por persona; después de un rechazo puede presentar otra")
    void unaAbierta() {
        Rut rut = RutsDePrueba.nuevo();
        long id = servicio.crear(rut, completa);
        assertThatThrownBy(() -> servicio.crear(rut, completa)).hasMessage(SolicitudesServicio.YA_ABIERTA);

        adjuntar(id, Adjunto.FORMULARIO_AFILIACION, Adjunto.LIQUIDACION_SUELDO, Adjunto.DESIGNACION_BENEFICIARIO);
        servicio.enviar(id, version(id));
        como("Jefatura de Bienestar");
        servicio.rechazar(id, version(id), "No cumple los requisitos");

        como("Beneficios");
        assertThat(servicio.crear(rut, completa)).isNotEqualTo(id);
    }

    @Test
    @DisplayName("RF-AFI-001: quien ya es afiliada vigente no puede tener una solicitud")
    void yaAfiliada() {
        Rut rut = RutsDePrueba.nuevo();
        como("Jefatura de Bienestar");
        afiliados.registrarExistente(rut, datos.ficha(null));

        como("Beneficios");
        assertThatThrownBy(() -> servicio.crear(rut, completa)).hasMessage("Esta persona ya es afiliada vigente");
    }

    @Test
    @DisplayName("Una solicitud no cambia los datos de una persona que ya está en el sistema")
    void noTocaALaPersona() {
        Rut rut = RutsDePrueba.nuevo();
        Persona persona = personas.registrar(new DatosPersona(rut, "Nombre", "Original", null, "original@ejemplo.cl"));
        Antecedentes antes = personas.antecedentes(persona.id());

        long id = servicio.crear(rut, completa);
        servicio.corregir(id, version(id), completa);

        assertThat(personas.buscar(persona.id())).contains(persona);
        assertThat(personas.antecedentes(persona.id())).isEqualTo(antes);
    }

    @Test
    @DisplayName("Puede ingresarse incompleta, pero no se envía hasta tener los datos de la ficha")
    void incompleta() {
        DatosFicha sinNacimiento = new DatosFicha("Persona", "Inventada", null, null,
                new Antecedentes(null, "F", null, null, null, null), completa.afiliacion());
        long id = servicio.crear(RutsDePrueba.nuevo(), sinNacimiento);
        adjuntar(id, Adjunto.FORMULARIO_AFILIACION, Adjunto.LIQUIDACION_SUELDO, Adjunto.DESIGNACION_BENEFICIARIO);

        assertThatThrownBy(() -> servicio.enviar(id, version(id))).hasMessage("Debe ingresar la fecha de nacimiento");

        servicio.corregir(id, version(id), new DatosFicha("Persona", "Inventada", null, null,
                new Antecedentes(LocalDate.of(1980, 1, 1), "F", "sin-arroba", null, null, null), completa.afiliacion()));
        assertThatThrownBy(() -> servicio.enviar(id, version(id)))
                .isInstanceOf(AntecedenteInvalidoException.class).hasMessage("El correo personal no es válido");

        servicio.corregir(id, version(id), completa);
        servicio.enviar(id, version(id));
        assertThat(servicio.leer(id).estado()).isEqualTo(Estado.EN_REVISION);
    }

    @Test
    @DisplayName("RF-AFI-001: aceptación, una persona a honorarios se rechaza")
    void honorarios() {
        long id = servicio.crear(RutsDePrueba.nuevo(),
                datos.con(afiliacion(null, "HONORARIOS", datos.institucion(), null, null)));

        assertThatThrownBy(() -> servicio.enviar(id, version(id)))
                .hasMessage("Las personas a honorarios no pueden afiliarse");
    }

    @Test
    @DisplayName("Nombres y apellido paterno se exigen desde el ingreso")
    void identificable() {
        Antecedentes sin = Antecedentes.sinDatos();
        assertThatThrownBy(() -> servicio.crear(RutsDePrueba.nuevo(), new DatosFicha(null, "X", null, null, sin, null)))
                .hasMessage("Debe ingresar los nombres");
        assertThatThrownBy(() -> servicio.crear(RutsDePrueba.nuevo(), new DatosFicha("X", null, null, null, sin, null)))
                .hasMessage("Debe ingresar el apellido paterno");
        assertThatThrownBy(() -> servicio.crear(RutsDePrueba.nuevo(),
                new DatosFicha("x".repeat(101), "X", null, null, sin, null)))
                .hasMessage("Los nombres admiten hasta 100 caracteres");
        assertThatThrownBy(() -> servicio.crear(RutsDePrueba.nuevo(),
                new DatosFicha("X", "X", "x".repeat(61), null, sin, null)))
                .hasMessage("El apellido materno admite hasta 60 caracteres");
    }

    @Test
    @DisplayName("Sin afiliación en los datos, no se envía")
    void sinAfiliacion() {
        long id = servicio.crear(RutsDePrueba.nuevo(),
                new DatosFicha("Persona", "Inventada", null, null, completa.antecedentes(), null));

        assertThatThrownBy(() -> servicio.enviar(id, version(id))).hasMessage("Debe elegir la institución");
    }

    @Test
    @DisplayName("D-E2-P2-2: sin los tres adjuntos obligatorios no se envía, y se dice cuáles faltan; la REX es opcional")
    void adjuntosObligatorios() {
        long id = crear();
        assertThatThrownBy(() -> servicio.enviar(id, version(id)))
                .hasMessage("Falta adjuntar: Formulario firmado, Última liquidación de sueldo, Designación de beneficiario");

        adjuntar(id, Adjunto.FORMULARIO_AFILIACION, Adjunto.DESIGNACION_BENEFICIARIO, Adjunto.REX_CARGAS);
        assertThatThrownBy(() -> servicio.enviar(id, version(id)))
                .hasMessage("Falta adjuntar: Última liquidación de sueldo");

        adjuntar(id, Adjunto.LIQUIDACION_SUELDO);
        servicio.enviar(id, version(id));
        assertThat(servicio.leer(id).estado()).isEqualTo(Estado.EN_REVISION);
    }

    @Test
    @DisplayName("D-E2-P2-3: la Jefatura aprueba y el día de la aprobación queda registrado")
    void aprobar() {
        long id = enRevision();

        servicio.aprobar(id, version(id));

        Solicitud solicitud = servicio.leer(id);
        assertThat(solicitud.estado()).isEqualTo(Estado.APROBADA);
        assertThat(solicitud.fechaAprobacion()).isEqualTo(LocalDate.now(ValidadorFicha.ZONA));
        assertThat(auditoria.buscarPorEntidad("solicitud_incorporacion", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "ENVIAR", "APROBAR");
    }

    @Test
    @DisplayName("S-1: la Jefatura devuelve con un motivo, Beneficios corrige y la reenvía")
    void devolver() {
        long id = enRevision();
        assertThatThrownBy(() -> servicio.devolver(id, version(id), "  ")).hasMessage("Debe ingresar el motivo");
        assertThatThrownBy(() -> servicio.devolver(id, version(id), "x".repeat(301)))
                .hasMessage("El motivo admite hasta 300 caracteres");

        servicio.devolver(id, version(id), "Falta el segundo apellido");

        assertThat(servicio.leer(id).estado()).isEqualTo(Estado.EN_PREPARACION);
        assertThat(servicio.leer(id).motivo()).isEqualTo("Falta el segundo apellido");
        como("Beneficios");
        servicio.corregir(id, version(id), completa);
        servicio.enviar(id, version(id));
        assertThat(servicio.leer(id).estado()).isEqualTo(Estado.EN_REVISION);
    }

    @Test
    @DisplayName("S-2, RN-033: la Jefatura no aprueba una solicitud que ella misma ingresó o envió")
    void noApruebaLoPropio() {
        como("Jefatura de Bienestar");
        long propia = crear();
        adjuntar(propia, Adjunto.FORMULARIO_AFILIACION, Adjunto.LIQUIDACION_SUELDO, Adjunto.DESIGNACION_BENEFICIARIO);
        servicio.enviar(propia, version(propia));
        assertThatThrownBy(() -> servicio.aprobar(propia, version(propia)))
                .hasMessageStartingWith("No puede aprobar una solicitud que usted ingresó o envió");

        como("Beneficios");
        long ajena = crear();
        adjuntar(ajena, Adjunto.FORMULARIO_AFILIACION, Adjunto.LIQUIDACION_SUELDO, Adjunto.DESIGNACION_BENEFICIARIO);
        como("Jefatura de Bienestar");
        servicio.enviar(ajena, version(ajena));
        assertThatThrownBy(() -> servicio.aprobar(ajena, version(ajena)))
                .hasMessageStartingWith("No puede aprobar una solicitud que usted ingresó o envió");

        como("Jefatura de Bienestar");
        servicio.aprobar(propia, version(propia));
        assertThat(servicio.leer(propia).estado()).isEqualTo(Estado.APROBADA);
    }

    @Test
    @DisplayName("S-3: aprobar, devolver y rechazar es solo de la Jefatura, aunque otro perfil tenga aprobar")
    void soloLaJefaturaResuelve() {
        long id = enRevision();
        int version = version(id);
        for (String[] perfiles : new String[][] {{"Beneficios"}, {"Jefe de Finanzas"}, {"Finanzas"}, {"Administrador"},
                {"Beneficios", "Jefe de Finanzas"}}) {
            como(perfiles);
            String quien = String.join(" + ", perfiles);
            assertThatThrownBy(() -> servicio.aprobar(id, version)).as(quien).isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> servicio.devolver(id, version, "Motivo")).as(quien)
                    .isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> servicio.rechazar(id, version, "Motivo")).as(quien)
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    @DisplayName("Quien solo consulta no ingresa, no corrige ni envía")
    void soloConsulta() {
        long id = crear();
        for (String perfil : new String[] {"Finanzas", "Jefe de Finanzas"}) {
            como(perfil);
            assertThat(servicio.leer(id).estado()).isEqualTo(Estado.EN_PREPARACION);
            assertThatThrownBy(() -> crear()).as(perfil).isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> servicio.corregir(id, 0, completa)).as(perfil)
                    .isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> servicio.enviar(id, 0)).as(perfil).isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    @DisplayName("S-5: la Coordinación regional no ve solicitudes, ni las de su región; sin sesión tampoco")
    void coordinacion() {
        long id = crear();

        UsuariosDePrueba.comenzarSesion(contexto, datos.region("05"), "Coordinación regional");
        assertThatThrownBy(() -> servicio.leer(id)).isInstanceOf(NoSuchElementException.class);

        SecurityContextHolder.clearContext();
        assertThatThrownBy(() -> servicio.leer(id)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("Cada acción vale solo en su estado")
    void estadosProhibidos() {
        long id = enRevision();
        como("Beneficios");
        assertThatThrownBy(() -> servicio.corregir(id, version(id), completa))
                .hasMessage("Solo se puede corregir una solicitud en preparación");
        assertThatThrownBy(() -> servicio.enviar(id, version(id)))
                .hasMessage("Solo se puede enviar una solicitud en preparación");

        como("Jefatura de Bienestar");
        servicio.rechazar(id, version(id), "No cumple los requisitos");
        assertThatThrownBy(() -> servicio.aprobar(id, version(id))).hasMessage("La solicitud no está en revisión");
        assertThatThrownBy(() -> servicio.devolver(id, version(id), "Motivo"))
                .hasMessage("La solicitud no está en revisión");
    }

    @Test
    @DisplayName("Nadie actúa sobre una versión distinta de la que leyó")
    void versionAntigua() {
        long id = crear();
        int leida = version(id);
        servicio.corregir(id, leida, datos.con(completa.afiliacion()));
        assertThatThrownBy(() -> servicio.corregir(id, leida, completa)).hasMessage(SolicitudesServicio.CAMBIADA);

        adjuntar(id, Adjunto.FORMULARIO_AFILIACION, Adjunto.LIQUIDACION_SUELDO, Adjunto.DESIGNACION_BENEFICIARIO);
        assertThatThrownBy(() -> servicio.enviar(id, leida)).hasMessage(SolicitudesServicio.CAMBIADA);
        servicio.enviar(id, version(id));
        como("Jefatura de Bienestar");
        assertThatThrownBy(() -> servicio.aprobar(id, leida)).hasMessage(SolicitudesServicio.CAMBIADA);
    }

    @Test
    @DisplayName("Los datos de la solicitud se guardan completos, con direcciones y contactos")
    void datosCompletos() {
        DatosFicha conDireccion = new DatosFicha("Persona", "Inventada", "De Prueba", null,
                new Antecedentes(LocalDate.of(1980, 3, 12), "F", "persona@ejemplo.cl",
                        new Direccion("Calle Inventada 1", datos.comuna("05101"), "900000001"),
                        new Direccion(null, null, "322000000"), null), completa.afiliacion());

        long id = servicio.crear(RutsDePrueba.nuevo(), conDireccion);

        assertThat(servicio.leer(id).datos()).isEqualTo(conDireccion);
    }
}
