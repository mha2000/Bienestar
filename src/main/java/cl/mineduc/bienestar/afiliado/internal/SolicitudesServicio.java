package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.Solicitud.Estado;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Folios;
import cl.mineduc.bienestar.catalogo.ProcesoAnualNoAbiertoException;
import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.documento.DocumentoGuardado;
import cl.mineduc.bienestar.documento.Documentos;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Solicitudes de incorporación y sus cambios de estado (RF-AFI-001, RN-050; plan E2-P2).
 *
 * <ul>
 * <li>Ver exige V con alcance total: la Coordinación regional no ve solicitudes (S-5).</li>
 * <li>Ingresar exige C; corregir y enviar, M.</li>
 * <li>Aprobar, devolver y rechazar exigen crear y aprobar con un mismo perfil (S-3), y quien ingresó o envió la
 * solicitud no la aprueba (S-2, RN-033).</li>
 * <li>Nada de esto escribe en persona ni en la ficha: eso ocurre solo al registrar la afiliación.</li>
 * </ul>
 */
@Service
class SolicitudesServicio {

    static final String ENTIDAD = "solicitud_incorporacion";
    static final String YA_ABIERTA = "Esta persona ya tiene una solicitud de incorporación abierta";
    static final String CAMBIADA = "Otra persona modificó esta solicitud. Vuelva a abrirla antes de continuar";
    static final int LARGO_MOTIVO = 300;
    private static final String MATRIZ = AfiliadosServicio.MODULO_MATRIZ;

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final Folios folios;
    private final Personas personas;
    private final Documentos documentos;
    private final ValidadorFicha validador;
    private final AfiliadosServicio afiliados;
    private final AlcanceActual alcances;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    @SuppressWarnings("java:S107")
    SolicitudesServicio(JdbcClient jdbc, JsonMapper json, Folios folios, Personas personas, Documentos documentos,
            ValidadorFicha validador, AfiliadosServicio afiliados, AlcanceActual alcances, Auditoria auditoria,
            ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.json = json;
        this.folios = folios;
        this.personas = personas;
        this.documentos = documentos;
        this.validador = validador;
        this.afiliados = afiliados;
        this.alcances = alcances;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    /**
     * Ingresa una solicitud en preparación, con el folio siguiente del año. Puede estar incompleta, salvo nombres y
     * apellido paterno, que la identifican en la lista.
     *
     * @return el id de la solicitud
     */
    @Transactional
    public long crear(Rut rut, DatosFicha datos) {
        exigir("C");
        identificable(datos);
        exigirSinAfiliacionVigente(rut);
        LocalDate hoy = hoy();
        int folio;
        try {
            folio = folios.siguiente(ProcesoFolio.SOLICITUD_INCORPORACION, hoy.getYear());
        } catch (ProcesoAnualNoAbiertoException e) {
            throw new AfiliadoInvalidoException("general", e.getMessage());
        }
        long id;
        try {
            id = jdbc.sql("insert into afiliado.solicitud_incorporacion (folio_anio, folio, estado, rut, nombres, "
                            + "apellido_paterno, apellido_materno, datos, fecha_recepcion, creado_en, creado_por) values "
                            + "(:anio, :folio, 'EN_PREPARACION', :rut, :nombres, :paterno, :materno, cast(:datos as jsonb), "
                            + ":hoy, :ahora, :usuario) returning id")
                    .param("anio", hoy.getYear()).param("folio", folio).param("rut", rut.valor())
                    .param("nombres", datos.nombres()).param("paterno", datos.apellidoPaterno())
                    .param("materno", datos.apellidoMaterno()).param("datos", json.writeValueAsString(datos))
                    .param("hoy", hoy).param("ahora", ahora()).param("usuario", usuario())
                    .query(Long.class).single();
        } catch (DuplicateKeyException e) {
            // S-4: la transacción se revierte y el folio no se consume
            throw new AfiliadoInvalidoException("rut", YA_ABIERTA);
        }
        auditoria.registrar(NuevoEvento.creacion(AfiliadosServicio.MODULO, ENTIDAD, id,
                Map.of("folio", hoy.getYear() + "-" + folio, "estado", Estado.EN_PREPARACION.name())));
        return id;
    }

    /**
     * Comprueba, antes de llenar el formulario, que esta persona puede presentar una solicitud. {@link #crear} lo
     * vuelve a exigir.
     *
     * @throws AfiliadoInvalidoException si ya es afiliada vigente o tiene una solicitud abierta
     */
    @Transactional(readOnly = true)
    public void comprobarPuedeSolicitar(Rut rut) {
        exigir("C");
        exigirSinAfiliacionVigente(rut);
        boolean abierta = jdbc.sql("select exists (select 1 from afiliado.solicitud_incorporacion where rut = :rut "
                        + "and estado in ('EN_PREPARACION', 'EN_REVISION', 'APROBADA'))")
                .param("rut", rut.valor()).query(Boolean.class).single();
        if (abierta) {
            throw new AfiliadoInvalidoException("rut", YA_ABIERTA);
        }
    }

    /**
     * @throws NoSuchElementException si no existe o el usuario no puede ver solicitudes
     */
    @Transactional(readOnly = true)
    public Solicitud leer(long id) {
        if (!alcances.de(MATRIZ, "V").esTotal()) {
            throw noExiste(id);
        }
        return jdbc.sql("select * from afiliado.solicitud_incorporacion where id = :id").param("id", id)
                .query((rs, n) -> solicitud(rs)).optional().orElseThrow(() -> noExiste(id));
    }

    /** Corrige los datos de una solicitud en preparación. El RUT no cambia. */
    @Transactional
    public void corregir(long id, int version, DatosFicha datos) {
        Solicitud actual = leer(id);
        exigir("M");
        exigirEstado(actual, Estado.EN_PREPARACION, "Solo se puede corregir una solicitud en preparación");
        identificable(datos);
        int filas = jdbc.sql("update afiliado.solicitud_incorporacion set nombres = :nombres, "
                        + "apellido_paterno = :paterno, apellido_materno = :materno, datos = cast(:datos as jsonb), "
                        + "actualizado_en = :ahora, actualizado_por = :usuario, version = version + 1 "
                        + "where id = :id and version = :version")
                .param("nombres", datos.nombres()).param("paterno", datos.apellidoPaterno())
                .param("materno", datos.apellidoMaterno()).param("datos", json.writeValueAsString(datos))
                .param("ahora", ahora()).param("usuario", usuario()).param("id", id).param("version", version).update();
        if (filas == 0) {
            throw new AfiliadoInvalidoException("general", CAMBIADA);
        }
        auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, ENTIDAD, id, "MODIFICAR", null,
                Map.of("datos", "corregidos")));
    }

    /** Envía la solicitud a la Jefatura: exige los datos completos y los adjuntos obligatorios (D-E2-P2-2). */
    @Transactional
    public void enviar(long id, int version) {
        Solicitud actual = leer(id);
        exigir("M");
        exigirEstado(actual, Estado.EN_PREPARACION, "Solo se puede enviar una solicitud en preparación");
        validarCompleta(actual.datos());
        exigirAdjuntos(id);
        int filas = jdbc.sql(cambio("estado = 'EN_REVISION', enviada_por = :usuario"))
                .param("ahora", ahora()).param("usuario", usuario()).param("id", id).param("version", version).update();
        registrarCambio(filas, actual, Estado.EN_REVISION, "ENVIAR", null);
    }

    /** S-1: vuelve a preparación, con la observación de lo que hay que corregir. */
    @Transactional
    public void devolver(long id, int version, String motivo) {
        Solicitud actual = paraResolver(id);
        String texto = motivo(motivo);
        int filas = jdbc.sql(cambio("estado = 'EN_PREPARACION', motivo = :motivo, resuelta_por = :usuario"))
                .param("motivo", texto).param("ahora", ahora()).param("usuario", usuario()).param("id", id)
                .param("version", version).update();
        registrarCambio(filas, actual, Estado.EN_PREPARACION, "DEVOLVER", texto);
    }

    @Transactional
    public void rechazar(long id, int version, String motivo) {
        Solicitud actual = paraResolver(id);
        String texto = motivo(motivo);
        int filas = jdbc.sql(cambio("estado = 'RECHAZADA', motivo = :motivo, resuelta_por = :usuario"))
                .param("motivo", texto).param("ahora", ahora()).param("usuario", usuario()).param("id", id)
                .param("version", version).update();
        registrarCambio(filas, actual, Estado.RECHAZADA, "RECHAZAR", texto);
    }

    /** D-E2-P2-3: el día de la aprobación queda como fecha de afiliación. */
    @Transactional
    public void aprobar(long id, int version) {
        Solicitud actual = paraResolver(id);
        Long usuario = usuario();
        if (usuario == null || Objects.equals(usuario, actual.creadaPor())
                || Objects.equals(usuario, actual.enviadaPor())) {
            throw new AfiliadoInvalidoException("general",
                    "No puede aprobar una solicitud que usted ingresó o envió. Debe aprobarla otra persona");
        }
        validarCompleta(actual.datos());
        exigirAdjuntos(id);
        int filas = jdbc.sql(cambio("estado = 'APROBADA', fecha_aprobacion = :hoy, resuelta_por = :usuario"))
                .param("hoy", hoy()).param("ahora", ahora()).param("usuario", usuario).param("id", id)
                .param("version", version).update();
        registrarCambio(filas, actual, Estado.APROBADA, "APROBAR", null);
    }

    /**
     * RN-050: registra la afiliación de una solicitud aprobada. Nace la ficha del afiliado, activo y con fecha de
     * afiliación igual al día de la aprobación (D-E2-P2-3).
     *
     * @return el id del afiliado
     */
    @Transactional
    public long registrar(long id, int version, LocalDate primerDescuento) {
        Solicitud actual = leer(id);
        exigir("C");
        exigirEstado(actual, Estado.APROBADA, "Solo se registra la afiliación de una solicitud aprobada");
        if (primerDescuento == null) {
            throw new AfiliadoInvalidoException("fecha_primer_descuento", "Debe ingresar la fecha del primer descuento");
        }
        if (primerDescuento.isBefore(actual.fechaAprobacion())) {
            throw new AfiliadoInvalidoException("fecha_primer_descuento",
                    "El primer descuento no puede ser anterior a la aprobación");
        }
        if (version != actual.version()) {
            throw new AfiliadoInvalidoException("general", CAMBIADA);
        }
        DatosFicha datos = actual.datos();
        long afiliadoId = afiliados.registrarDesdeSolicitud(actual.rut(), comoFicha(datos, actual.fechaAprobacion()));
        int filas = jdbc.sql(cambio("estado = 'REGISTRADA', afiliado_id = :afiliado, fecha_primer_descuento = :descuento"))
                .param("afiliado", afiliadoId).param("descuento", primerDescuento).param("ahora", ahora())
                .param("usuario", usuario()).param("id", id).param("version", version).update();
        registrarCambio(filas, actual, Estado.REGISTRADA, "REGISTRAR", null);
        return afiliadoId;
    }

    // ------------------------------------------------------------------ reglas

    private Solicitud paraResolver(long id) {
        Solicitud actual = leer(id);
        exigir("CX");
        exigirEstado(actual, Estado.EN_REVISION, "La solicitud no está en revisión");
        return actual;
    }

    private void exigir(String acciones) {
        if (!alcances.de(MATRIZ, acciones).esTotal()) {
            throw new AccessDeniedException("Sin permiso para esta acción sobre solicitudes de incorporación");
        }
    }

    private static void exigirEstado(Solicitud solicitud, Estado esperado, String mensaje) {
        if (solicitud.estado() != esperado) {
            throw new AfiliadoInvalidoException("general", mensaje);
        }
    }

    private static void identificable(DatosFicha datos) {
        texto("nombres", datos.nombres(), 100, "Debe ingresar los nombres", "Los nombres admiten");
        texto("apellido_paterno", datos.apellidoPaterno(), 60, "Debe ingresar el apellido paterno",
                "El apellido paterno admite");
        if (datos.apellidoMaterno() != null && datos.apellidoMaterno().length() > 60) {
            throw new AfiliadoInvalidoException("apellido_materno", "El apellido materno admite hasta 60 caracteres");
        }
    }

    private static void texto(String campo, String valor, int maximo, String falta, String sujeto) {
        if (valor == null) {
            throw new AfiliadoInvalidoException(campo, falta);
        }
        if (valor.length() > maximo) {
            throw new AfiliadoInvalidoException(campo, sujeto + " hasta " + maximo + " caracteres");
        }
    }

    /**
     * Comprueba que con estos datos se podrá crear la ficha. La situación laboral es Activo, porque el formulario es de
     * funcionarios activos, y la fecha de afiliación todavía no existe: se valida con la de hoy.
     */
    private void validarCompleta(DatosFicha datos) {
        validador.validar(comoFicha(datos, hoy()), null);
        personas.validarAntecedentes(datos.antecedentes());
    }

    /** Los datos de la solicitud como ficha de un funcionario activo, con la fecha de afiliación indicada. */
    private static DatosFicha comoFicha(DatosFicha datos, LocalDate fechaAfiliacion) {
        DatosAfiliacion a = datos.afiliacion();
        if (a == null) {
            throw new AfiliadoInvalidoException("institucion_id", "Debe elegir la institución");
        }
        return new DatosFicha(datos.nombres(), datos.apellidoPaterno(), datos.apellidoMaterno(),
                datos.correoInstitucional(), datos.antecedentes(),
                new DatosAfiliacion(a.estadoCivil(), "ACTIVO", a.calidadJuridica(), a.institucionId(), a.unidadId(),
                        a.programaId(), a.escalafon(), a.grado(), a.asignacionProfesional(), a.rolMineduc(), a.subRol(),
                        a.destacadoEn(), a.fechaIngresoInstitucion(), fechaAfiliacion, a.fechaContinuidad(), null,
                        a.institucionPrevisionalId(), a.institucionSaludId()));
    }

    private void exigirAdjuntos(long id) {
        Set<String> presentes = documentos.listarPorEntidad(Adjunto.ENTIDAD, id).stream()
                .map(DocumentoGuardado::tipo).collect(Collectors.toSet());
        List<String> faltan = Arrays.stream(Adjunto.values())
                .filter(a -> a.obligatorio() && !presentes.contains(a.name())).map(Adjunto::nombre).toList();
        if (!faltan.isEmpty()) {
            throw new AfiliadoInvalidoException("adjuntos", "Falta adjuntar: " + String.join(", ", faltan));
        }
    }

    private void exigirSinAfiliacionVigente(Rut rut) {
        boolean vigente = jdbc.sql("select exists (select 1 from afiliado.afiliado where rut = :rut "
                        + "and estado_afiliacion = 'VIGENTE' and eliminado_en is null)")
                .param("rut", rut.valor()).query(Boolean.class).single();
        if (vigente) {
            throw new AfiliadoInvalidoException("rut", AfiliadosServicio.YA_VIGENTE);
        }
    }

    private static String motivo(String motivo) {
        String texto = motivo == null ? "" : motivo.strip();
        if (texto.isEmpty()) {
            throw new AfiliadoInvalidoException("motivo", "Debe ingresar el motivo");
        }
        if (texto.length() > LARGO_MOTIVO) {
            throw new AfiliadoInvalidoException("motivo", "El motivo admite hasta " + LARGO_MOTIVO + " caracteres");
        }
        return texto;
    }

    // ------------------------------------------------------------------ SQL

    /** {@code asignaciones} es siempre un texto fijo de esta clase; los valores van como parámetros. */
    private static String cambio(String asignaciones) {
        return "update afiliado.solicitud_incorporacion set " + asignaciones + ", actualizado_en = :ahora, "
                + "actualizado_por = :usuario, version = version + 1 where id = :id and version = :version";
    }

    private void registrarCambio(int filas, Solicitud antes, Estado nuevo, String accion, String motivo) {
        if (filas == 0) {
            throw new AfiliadoInvalidoException("general", CAMBIADA);
        }
        Map<String, Object> despues = new LinkedHashMap<>();
        despues.put("estado", nuevo.name());
        if (motivo != null) {
            despues.put("motivo", motivo);
        }
        auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, ENTIDAD, antes.id(), accion,
                Map.of("estado", antes.estado().name()), despues));
    }

    private Solicitud solicitud(ResultSet rs) throws SQLException {
        return new Solicitud(rs.getLong("id"), rs.getInt("version"), rs.getInt("folio_anio"), rs.getInt("folio"),
                Estado.valueOf(rs.getString("estado")), new Rut(rs.getString("rut")),
                rs.getObject("fecha_recepcion", LocalDate.class), rs.getString("motivo"),
                rs.getObject("fecha_aprobacion", LocalDate.class), rs.getObject("creado_por", Long.class),
                rs.getObject("enviada_por", Long.class), rs.getObject("fecha_primer_descuento", LocalDate.class),
                rs.getObject("afiliado_id", Long.class), json.readValue(rs.getString("datos"), DatosFicha.class));
    }

    private static NoSuchElementException noExiste(long id) {
        return new NoSuchElementException("No existe la solicitud " + id);
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    private static LocalDate hoy() {
        return LocalDate.now(ValidadorFicha.ZONA);
    }

    private static OffsetDateTime ahora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
