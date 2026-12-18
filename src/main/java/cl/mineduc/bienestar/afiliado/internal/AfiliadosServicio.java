package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.comun.Alcance;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Direccion;
import cl.mineduc.bienestar.persona.Persona;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ficha de los afiliados (RF-AFI-002). Cada operación aplica el alcance del usuario de la sesión (RN-028, C-02), además
 * del permiso que valida la pantalla:
 *
 * <ul>
 * <li>Ver exige V. Una ficha fuera del alcance se informa igual que una que no existe, para no revelar que la persona
 * es afiliada.</li>
 * <li>Registrar a quien ya está afiliado exige crear y aprobar con un mismo perfil (D-E2-P1-1).</li>
 * <li>Modificar exige M, y anular exige N, sobre la región de la ficha.</li>
 * </ul>
 */
@Service
class AfiliadosServicio {

    static final String MODULO_MATRIZ = "AFI";
    static final String MODULO = "afiliado";
    static final String ENTIDAD = "afiliado";
    static final String YA_VIGENTE = "Esta persona ya es afiliada vigente";
    static final String FICHA_CAMBIADA = "Otra persona modificó esta ficha. Vuelva a abrirla antes de guardar";
    static final int LARGO_MOTIVO = 300;

    /** Nombre con que se informa cada dato de la afiliación en el aviso de cambio. */
    private static final Map<String, String> NOMBRES_DE_DATOS = Map.ofEntries(
            Map.entry("estadoCivil", "estado civil"), Map.entry("situacionLaboral", "situación laboral"),
            Map.entry("calidadJuridica", "calidad jurídica"), Map.entry("institucionId", "institución"),
            Map.entry("unidadId", "unidad"), Map.entry("programaId", "programa"), Map.entry("escalafon", "escalafón"),
            Map.entry("grado", "grado"), Map.entry("asignacionProfesional", "asignación profesional"),
            Map.entry("rolMineduc", "rol"), Map.entry("subRol", "subrol"), Map.entry("destacadoEn", "destacado en"),
            Map.entry("fechaIngresoInstitucion", "fecha de ingreso a la institución"),
            Map.entry("fechaAfiliacion", "fecha de afiliación"), Map.entry("fechaContinuidad", "fecha de continuidad"),
            Map.entry("afiliadoAntesDeJubilar", "afiliación anterior a la jubilación"),
            Map.entry("institucionPrevisionalId", "AFP o IPS"), Map.entry("institucionSaludId", "Fonasa o Isapre"));

    private final JdbcClient jdbc;
    private final Personas personas;
    private final Catalogos catalogos;
    private final ValidadorFicha validador;
    private final AlcanceActual alcances;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    AfiliadosServicio(JdbcClient jdbc, Personas personas, Catalogos catalogos, ValidadorFicha validador,
            AlcanceActual alcances, Auditoria auditoria, ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.personas = personas;
        this.catalogos = catalogos;
        this.validador = validador;
        this.alcances = alcances;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    /**
     * La persona con ese RUT, si ya está en el sistema, para partir de sus datos al registrarla como afiliada.
     *
     * @throws AccessDeniedException     si el usuario no puede registrar afiliados existentes
     * @throws AfiliadoInvalidoException si la persona ya es afiliada vigente
     */
    @Transactional(readOnly = true)
    public Optional<Persona> personaParaRegistrar(Rut rut) {
        alcanceDeRegistro();
        Optional<Persona> persona = personas.buscarPorRut(rut);
        persona.ifPresent(p -> exigirSinAfiliacionVigente(p.id()));
        return persona;
    }

    /**
     * Los datos con que parte la ficha al registrar a la persona de ese RUT: los suyos si ya está en el sistema, para
     * no borrar sus direcciones ni sus contactos, o vacíos.
     *
     * @throws AccessDeniedException     si el usuario no puede registrar afiliados existentes
     * @throws AfiliadoInvalidoException si la persona ya es afiliada vigente
     */
    @Transactional(readOnly = true)
    public DatosFicha datosParaRegistrar(Rut rut) {
        return personaParaRegistrar(rut)
                .map(p -> new DatosFicha(p.datos().nombres(), p.datos().apellidoPaterno(), p.datos().apellidoMaterno(),
                        p.datos().correoInstitucional(), personas.antecedentes(p.id()), null))
                .orElseGet(() -> new DatosFicha(null, null, null, null, Antecedentes.sinDatos(), null));
    }

    /**
     * D-E2-P1-1: registra a quien ya está afiliado hoy. Si la persona no existe, la crea; si existe, actualiza sus
     * datos con los de la ficha. Todo en una transacción.
     *
     * @return el id del afiliado
     */
    @Transactional
    public long registrarExistente(Rut rut, DatosFicha datos) {
        Alcance alcance = alcanceDeRegistro();
        validador.validar(datos, null);
        Long region = region(datos.afiliacion());
        if (!alcance.incluye(region)) {
            throw new AccessDeniedException("La región de la unidad está fuera del alcance del usuario");
        }
        DatosPersona identificacion = identificacion(rut, datos);
        Persona persona = personas.buscarPorRut(rut)
                .map(existente -> {
                    exigirSinAfiliacionVigente(existente.id());
                    return personas.actualizar(existente.id(), identificacion);
                })
                .orElseGet(() -> personas.registrar(identificacion));
        personas.guardarAntecedentes(persona.id(), datos.antecedentes());
        long id = insertar(persona, region, datos.afiliacion());
        Map<String, Object> valores = valores(region, datos.afiliacion());
        valores.put("personaId", persona.id());
        valores.put("estado", "VIGENTE");
        auditoria.registrar(NuevoEvento.creacion(MODULO, ENTIDAD, id, valores));
        return id;
    }

    /**
     * Crea la ficha de quien tiene una solicitud de incorporación aprobada (RN-050). Si la persona ya está en el
     * sistema, lo que la solicitud trae en blanco no borra lo que tenía, y sus contactos se conservan.
     *
     * <p>No valida permisos ni el estado de la solicitud: solo lo llama {@link SolicitudesServicio}, después de
     * hacerlo y dentro de su transacción.
     *
     * @return el id del afiliado
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public long registrarDesdeSolicitud(Rut rut, DatosFicha solicitados) {
        Optional<Persona> existente = personas.buscarPorRut(rut);
        existente.ifPresent(p -> exigirSinAfiliacionVigente(p.id()));
        DatosFicha datos = existente.map(p -> completarCon(solicitados, p)).orElse(solicitados);
        validador.validar(datos, null);
        DatosPersona identificacion = identificacion(rut, datos);
        Persona persona = existente.map(p -> personas.actualizar(p.id(), identificacion))
                .orElseGet(() -> personas.registrar(identificacion));
        personas.guardarAntecedentes(persona.id(), datos.antecedentes());
        Long region = region(datos.afiliacion());
        long id = insertar(persona, region, datos.afiliacion());
        Map<String, Object> valores = valores(region, datos.afiliacion());
        valores.put("personaId", persona.id());
        valores.put("estado", "VIGENTE");
        auditoria.registrar(NuevoEvento.creacion(MODULO, ENTIDAD, id, valores));
        return id;
    }

    private DatosFicha completarCon(DatosFicha nuevos, Persona persona) {
        DatosPersona p = persona.datos();
        Antecedentes antes = personas.antecedentes(persona.id());
        Antecedentes a = nuevos.antecedentes();
        return new DatosFicha(nuevos.nombres(), nuevos.apellidoPaterno(),
                o(nuevos.apellidoMaterno(), p.apellidoMaterno()), o(nuevos.correoInstitucional(), p.correoInstitucional()),
                new Antecedentes(o(a.fechaNacimiento(), antes.fechaNacimiento()), o(a.sexo(), antes.sexo()),
                        o(a.correoPersonal(), antes.correoPersonal()), completar(a.particular(), antes.particular()),
                        completar(a.laboral(), antes.laboral()), antes.contactos()),
                nuevos.afiliacion());
    }

    private static Direccion completar(Direccion nueva, Direccion anterior) {
        return new Direccion(o(nueva.calle(), anterior.calle()), o(nueva.comunaId(), anterior.comunaId()),
                o(nueva.telefono(), anterior.telefono()));
    }

    private static <T> T o(T nuevo, T anterior) {
        return nuevo != null ? nuevo : anterior;
    }

    /**
     * @throws NoSuchElementException si no existe, está anulada o queda fuera del alcance del usuario
     */
    @Transactional(readOnly = true)
    public Ficha ficha(long id) {
        Fila fila = fila(id);
        if (!alcances.de(MODULO_MATRIZ, "V").incluye(fila.regionId())) {
            throw noExiste(id);
        }
        Persona persona = personas.buscar(fila.personaId()).orElseThrow(() -> noExiste(id));
        DatosFicha datos = new DatosFicha(persona.datos().nombres(), persona.datos().apellidoPaterno(),
                persona.datos().apellidoMaterno(), persona.datos().correoInstitucional(),
                personas.antecedentes(persona.id()), fila.afiliacion());
        return new Ficha(id, fila.version(), persona.id(), persona.rut(), fila.estado(), fila.moroso(),
                fila.habilitado(), fila.regionId(), datos);
    }

    /**
     * Guarda la ficha completa. Sin cambios, no hace nada.
     *
     * @param version la de la ficha que se editó
     * @throws AfiliadoInvalidoException si otra persona la modificó entretanto, o algún dato no es válido
     */
    @Transactional
    public void modificar(long id, int version, DatosFicha datos) {
        Ficha actual = ficha(id);
        Alcance alcance = alcances.de(MODULO_MATRIZ, "M");
        if (!alcance.incluye(actual.regionId())) {
            throw new AccessDeniedException("Sin permiso para modificar esta ficha");
        }
        validador.validar(datos, actual.datos().afiliacion());
        Long region = region(datos.afiliacion());
        if (!alcance.incluye(region)) {
            throw new AccessDeniedException("La región de la unidad está fuera del alcance del usuario");
        }
        if (version != actual.version()) {
            throw new AfiliadoInvalidoException("general", FICHA_CAMBIADA);
        }
        if (datos.equals(actual.datos())) {
            return;
        }
        // Primero la fila del afiliado, con su versión: bloquea la ficha hasta el fin de la transacción
        if (actualizar(id, version, region, datos.afiliacion()) == 0) {
            throw new AfiliadoInvalidoException("general", FICHA_CAMBIADA);
        }
        Map<String, Object> antes = valores(actual.regionId(), actual.datos().afiliacion());
        Map<String, Object> despues = valores(region, datos.afiliacion());
        Set<String> cambiados = new LinkedHashSet<>();
        NOMBRES_DE_DATOS.forEach((dato, nombre) -> {
            if (!Objects.equals(antes.get(dato), despues.get(dato))) {
                cambiados.add(nombre);
            }
        });
        if (!cambiados.isEmpty()) {
            // D-E2-P1-4: lo que guarda este módulo también se avisa a la persona; lo de persona lo avisa persona
            personas.avisarCambio(actual.personaId(), cambiados);
        }
        personas.actualizar(actual.personaId(), identificacion(actual.rut(), datos));
        personas.guardarAntecedentes(actual.personaId(), datos.antecedentes());
        if (!antes.equals(despues)) {
            auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, id, "MODIFICAR", antes, despues));
        }
    }

    /**
     * S-2 y RN-032: anula una ficha registrada por error. No se elimina; deja de verse y la persona puede registrarse
     * de nuevo.
     */
    @Transactional
    public void anular(long id, String motivo) {
        Ficha actual = ficha(id);
        if (!alcances.de(MODULO_MATRIZ, "N").incluye(actual.regionId())) {
            throw new AccessDeniedException("Sin permiso para anular esta ficha");
        }
        String texto = motivo == null ? "" : motivo.strip();
        if (texto.isEmpty()) {
            throw new AfiliadoInvalidoException("motivo", "Debe ingresar el motivo de la anulación");
        }
        if (texto.length() > LARGO_MOTIVO) {
            throw new AfiliadoInvalidoException("motivo", "El motivo admite hasta " + LARGO_MOTIVO + " caracteres");
        }
        int filas = jdbc.sql("update afiliado.afiliado set eliminado_en = :ahora, eliminado_por = :usuario, "
                        + "motivo_anulacion = :motivo, version = version + 1 where id = :id and eliminado_en is null")
                .param("ahora", ahora()).param("usuario", usuario()).param("motivo", texto).param("id", id).update();
        if (filas == 0) {
            throw noExiste(id);
        }
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, id, "ANULAR", Map.of("anulado", false),
                Map.of("anulado", true, "motivo", texto)));
    }

    // ------------------------------------------------------------------ apoyo

    private Alcance alcanceDeRegistro() {
        Alcance alcance = alcances.de(MODULO_MATRIZ, "CX");
        if (alcance.esNinguno()) {
            throw new AccessDeniedException("Sin permiso para registrar afiliados existentes");
        }
        return alcance;
    }

    private void exigirSinAfiliacionVigente(long personaId) {
        boolean vigente = jdbc.sql("select exists (select 1 from afiliado.afiliado where persona_id = :persona "
                        + "and estado_afiliacion = 'VIGENTE' and eliminado_en is null)")
                .param("persona", personaId).query(Boolean.class).single();
        if (vigente) {
            throw new AfiliadoInvalidoException("rut", YA_VIGENTE);
        }
    }

    private Long region(DatosAfiliacion datos) {
        return datos.unidadId() == null ? null : catalogos.regionDeUnidad(datos.unidadId()).orElse(null);
    }

    private static DatosPersona identificacion(Rut rut, DatosFicha datos) {
        return new DatosPersona(rut, datos.nombres(), datos.apellidoPaterno(), datos.apellidoMaterno(),
                datos.correoInstitucional());
    }

    // ------------------------------------------------------------------ SQL

    /** Fila de afiliado.afiliado. */
    private record Fila(long personaId, int version, String estado, boolean moroso, boolean habilitado, Long regionId,
            DatosAfiliacion afiliacion) {
    }

    private Fila fila(long id) {
        return jdbc.sql("select * from afiliado.afiliado where id = :id and eliminado_en is null").param("id", id)
                .query((rs, n) -> fila(rs)).optional().orElseThrow(() -> noExiste(id));
    }

    private static Fila fila(ResultSet rs) throws SQLException {
        Integer grado = rs.getObject("grado", Integer.class);
        DatosAfiliacion afiliacion = new DatosAfiliacion(rs.getString("estado_civil"), rs.getString("situacion_laboral"),
                rs.getString("calidad_juridica"), rs.getObject("institucion_id", Long.class),
                rs.getObject("unidad_id", Long.class), rs.getObject("programa_id", Long.class),
                rs.getString("escalafon"), grado, rs.getObject("asignacion_profesional", Boolean.class),
                rs.getString("rol_mineduc"), rs.getString("sub_rol"), rs.getString("destacado_en"),
                rs.getObject("fecha_ingreso_institucion", LocalDate.class),
                rs.getObject("fecha_afiliacion", LocalDate.class), rs.getObject("fecha_continuidad", LocalDate.class),
                rs.getObject("afiliado_antes_de_jubilar", Boolean.class),
                rs.getObject("institucion_previsional_id", Long.class), rs.getObject("institucion_salud_id", Long.class));
        return new Fila(rs.getLong("persona_id"), rs.getInt("version"), rs.getString("estado_afiliacion"),
                rs.getBoolean("moroso"), rs.getBoolean("habilitado"), rs.getObject("region_id", Long.class), afiliacion);
    }

    /** El RUT y el nombre son una copia de persona, para buscar; la mantiene al día {@link NombreDeAfiliados}. */
    private long insertar(Persona persona, Long region, DatosAfiliacion datos) {
        JdbcClient.StatementSpec sentencia = jdbc.sql("insert into afiliado.afiliado (persona_id, rut, nombres, "
                + "apellido_paterno, apellido_materno, estado_afiliacion, "
                + "region_id, estado_civil, situacion_laboral, calidad_juridica, institucion_id, unidad_id, programa_id, "
                + "escalafon, grado, asignacion_profesional, rol_mineduc, sub_rol, destacado_en, "
                + "fecha_ingreso_institucion, fecha_afiliacion, fecha_continuidad, afiliado_antes_de_jubilar, "
                + "institucion_previsional_id, institucion_salud_id, creado_en, creado_por) values (:persona, :rutCopia, "
                + ":nombres, :paterno, :materno, 'VIGENTE', "
                + ":region, :estadoCivil, :situacion, :calidad, :institucion, :unidad, :programa, :escalafon, :grado, "
                + ":asignacion, :rol, :subRol, :destacado, :ingreso, :afiliacion, :continuidad, :antesDeJubilar, "
                + ":prevision, :salud, :ahora, :usuario) returning id").param("persona", persona.id())
                .param("rutCopia", persona.rut().valor()).param("nombres", persona.datos().nombres())
                .param("paterno", persona.datos().apellidoPaterno()).param("materno", persona.datos().apellidoMaterno());
        try {
            return conDatos(sentencia, region, datos).query(Long.class).single();
        } catch (DuplicateKeyException e) {
            // Otra sesión registró a la misma persona entre la comprobación y la inserción
            throw new AfiliadoInvalidoException("rut", YA_VIGENTE);
        }
    }

    private int actualizar(long id, int version, Long region, DatosAfiliacion datos) {
        JdbcClient.StatementSpec sentencia = jdbc.sql("update afiliado.afiliado set region_id = :region, "
                        + "estado_civil = :estadoCivil, situacion_laboral = :situacion, calidad_juridica = :calidad, "
                        + "institucion_id = :institucion, unidad_id = :unidad, programa_id = :programa, "
                        + "escalafon = :escalafon, grado = :grado, asignacion_profesional = :asignacion, "
                        + "rol_mineduc = :rol, sub_rol = :subRol, destacado_en = :destacado, "
                        + "fecha_ingreso_institucion = :ingreso, fecha_afiliacion = :afiliacion, "
                        + "fecha_continuidad = :continuidad, afiliado_antes_de_jubilar = :antesDeJubilar, "
                        + "institucion_previsional_id = :prevision, institucion_salud_id = :salud, "
                        + "actualizado_en = :ahora, actualizado_por = :usuario, version = version + 1 "
                        + "where id = :id and version = :version and eliminado_en is null")
                .param("id", id).param("version", version);
        return conDatos(sentencia, region, datos).update();
    }

    private JdbcClient.StatementSpec conDatos(JdbcClient.StatementSpec sentencia, Long region, DatosAfiliacion d) {
        return sentencia.param("region", region).param("estadoCivil", d.estadoCivil())
                .param("situacion", d.situacionLaboral()).param("calidad", d.calidadJuridica())
                .param("institucion", d.institucionId()).param("unidad", d.unidadId()).param("programa", d.programaId())
                .param("escalafon", d.escalafon()).param("grado", d.grado())
                .param("asignacion", d.asignacionProfesional()).param("rol", d.rolMineduc()).param("subRol", d.subRol())
                .param("destacado", d.destacadoEn()).param("ingreso", d.fechaIngresoInstitucion())
                .param("afiliacion", d.fechaAfiliacion()).param("continuidad", d.fechaContinuidad())
                .param("antesDeJubilar", d.afiliadoAntesDeJubilar()).param("prevision", d.institucionPrevisionalId())
                .param("salud", d.institucionSaludId()).param("ahora", ahora()).param("usuario", usuario());
    }

    /** Valores para la auditoría (RF-ACC-005). La identificación y los antecedentes los audita persona. */
    private static Map<String, Object> valores(Long region, DatosAfiliacion d) {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("regionId", region);
        valores.put("estadoCivil", d.estadoCivil());
        valores.put("situacionLaboral", d.situacionLaboral());
        valores.put("calidadJuridica", d.calidadJuridica());
        valores.put("institucionId", d.institucionId());
        valores.put("unidadId", d.unidadId());
        valores.put("programaId", d.programaId());
        valores.put("escalafon", d.escalafon());
        valores.put("grado", d.grado());
        valores.put("asignacionProfesional", d.asignacionProfesional());
        valores.put("rolMineduc", d.rolMineduc());
        valores.put("subRol", d.subRol());
        valores.put("destacadoEn", d.destacadoEn());
        valores.put("fechaIngresoInstitucion", texto(d.fechaIngresoInstitucion()));
        valores.put("fechaAfiliacion", texto(d.fechaAfiliacion()));
        valores.put("fechaContinuidad", texto(d.fechaContinuidad()));
        valores.put("afiliadoAntesDeJubilar", d.afiliadoAntesDeJubilar());
        valores.put("institucionPrevisionalId", d.institucionPrevisionalId());
        valores.put("institucionSaludId", d.institucionSaludId());
        return valores;
    }

    private static String texto(LocalDate fecha) {
        return fecha == null ? null : fecha.toString();
    }

    private static NoSuchElementException noExiste(long id) {
        return new NoSuchElementException("No existe el afiliado " + id);
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    private static OffsetDateTime ahora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
