package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.documento.ArchivoNoValidoException;
import cl.mineduc.bienestar.documento.DocumentoGuardado;
import cl.mineduc.bienestar.documento.Documentos;
import cl.mineduc.bienestar.documento.NuevoDocumento;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Persona;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutInvalidoException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cargas del afiliado (RF-CAR-001; RN-012, RN-032; plan E2-P5).
 *
 * <ul>
 * <li>Una carga es una persona que depende de un afiliado vigente, con parentesco, REX, inicio y término, todos
 * obligatorios (D-E2-P5-2 y 4). El respaldo, el documento de la REX, es obligatorio.</li>
 * <li>Nace «pendiente» y no se puede usar en un beneficio hasta que la apruebe la Jefatura. Una carga rechazada se
 * corrige y vuelve a «pendiente». Una aprobada no cambia sus datos de vigencia (S-8).</li>
 * <li>La persona se crea o se reutiliza por RUT con el módulo persona. Una persona es carga de un solo afiliado a la
 * vez, mientras esté pendiente o aprobada (S-6).</li>
 * <li>Registrar exige crear (C) y corregir exige modificar (M), con alcance total; ver exige poder ver al afiliado.</li>
 * </ul>
 */
@Service
class CargasServicio {

    static final String ENTIDAD = "beneficiario";
    static final String MODULO_MATRIZ = "CAR";
    static final String TIPO_RESPALDO = "REX_CARGA";
    static final String PENDIENTE = "PENDIENTE";
    static final String APROBADA = "APROBADA";
    static final String RECHAZADA = "RECHAZADA";
    static final int LARGO_REX = 60;
    static final String CAMBIADA = "Otra persona modificó esta carga. Vuelva a abrirla antes de continuar";

    /** Los datos que se ingresan; el RUT se escribe como en la pantalla. */
    public record DatosCarga(String rut, String nombres, String apellidoPaterno, String apellidoMaterno, String sexo,
            LocalDate nacimiento, Long parentescoId, String rex, LocalDate inicio, LocalDate termino) {
    }

    /** Una carga. Pública porque la usan las plantillas. */
    public record Carga(long id, int version, long afiliadoId, long personaId, Rut rut, String nombres,
            String apellidoPaterno, String apellidoMaterno, String sexo, LocalDate nacimiento, long parentescoId,
            String parentesco, String estado, String rex, LocalDate inicio, LocalDate termino, String motivo,
            Long resueltaPor, OffsetDateTime resueltaEn, Long registradaPor, OffsetDateTime registradaEn) {
    }

    private final JdbcClient jdbc;
    private final AfiliadosServicio afiliados;
    private final Personas personas;
    private final Catalogos catalogos;
    private final Documentos documentos;
    private final AlcanceActual alcances;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    @SuppressWarnings("java:S107")
    CargasServicio(JdbcClient jdbc, AfiliadosServicio afiliados, Personas personas, Catalogos catalogos,
            Documentos documentos, AlcanceActual alcances, Auditoria auditoria,
            ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.afiliados = afiliados;
        this.personas = personas;
        this.catalogos = catalogos;
        this.documentos = documentos;
        this.alcances = alcances;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    /** Las cargas del afiliado, las más recientes primero. */
    @Transactional(readOnly = true)
    public List<Carga> listar(long afiliadoId) {
        afiliados.ficha(afiliadoId);
        return jdbc.sql(SELECT + " where b.afiliado_id = :id order by b.id desc").param("id", afiliadoId)
                .query((rs, n) -> fila(rs)).list().stream().map(this::completar).toList();
    }

    /**
     * @throws NoSuchElementException si no existe o el afiliado queda fuera del alcance del usuario
     */
    @Transactional(readOnly = true)
    public Carga leer(long id) {
        Carga carga = completar(sinCompletar(id));
        afiliados.ficha(carga.afiliadoId());
        return carga;
    }

    /** El respaldo más reciente de la carga; la descarga queda auditada por el módulo de documentos. */
    @Transactional
    public AdjuntosServicio.Descarga respaldo(long id) {
        Carga carga = leer(id);
        DocumentoGuardado documento = documentos.listarPorEntidad(ENTIDAD, carga.id()).stream()
                .filter(d -> TIPO_RESPALDO.equals(d.tipo())).max(Comparator.comparingLong(DocumentoGuardado::id))
                .orElseThrow(() -> new NoSuchElementException("La carga " + id + " no tiene respaldo"));
        return new AdjuntosServicio.Descarga(documento, documentos.leerContenido(documento.id()));
    }

    /**
     * Registra una carga; queda pendiente de aprobación.
     *
     * @return el id de la carga
     */
    @Transactional
    public long registrar(long afiliadoId, DatosCarga datos, String nombreArchivo, byte[] respaldo) {
        Ficha afiliado = afiliados.ficha(afiliadoId);
        exigir("C");
        if (!"VIGENTE".equals(afiliado.estado())) {
            throw new AfiliadoInvalidoException("general", "El afiliado ya no tiene una afiliación vigente");
        }
        Rut rut = rut(datos.rut());
        Datos limpios = validar(datos);
        exigirRespaldo(respaldo);
        if (rut.equals(afiliado.rut())) {
            throw new AfiliadoInvalidoException("rut", "El afiliado no puede ser carga de sí mismo");
        }
        Persona persona = personas.buscarPorRut(rut).orElseGet(() -> personas.registrar(identificacion(rut, limpios)));
        completarAntecedentes(persona.id(), limpios);
        long id = insertar(afiliadoId, persona.id(), limpios);
        guardarRespaldo(id, nombreArchivo, respaldo);
        auditoria.registrar(NuevoEvento.creacion(AfiliadosServicio.MODULO, ENTIDAD, id,
                valores(afiliadoId, persona.id(), limpios, PENDIENTE)));
        return id;
    }

    /**
     * Corrige una carga pendiente o rechazada; vuelve a quedar pendiente. El RUT no se cambia: si está mal, se registra
     * la carga de nuevo. Con respaldo nuevo, queda como el más reciente.
     *
     * @param version la de la carga que se tenía a la vista
     */
    @Transactional
    public void corregir(long id, int version, DatosCarga datos, String nombreArchivo, byte[] respaldo) {
        Carga actual = leer(id);
        exigir("M");
        if (APROBADA.equals(actual.estado())) {
            throw new AfiliadoInvalidoException("general",
                    "Una carga aprobada no cambia sus datos de vigencia: amplíela con una prórroga");
        }
        if (actual.version() != version) {
            throw new AfiliadoInvalidoException("general", CAMBIADA);
        }
        Datos limpios = validar(datos);
        boolean nuevoRespaldo = respaldo != null && respaldo.length > 0;
        if (nuevoRespaldo) {
            exigirRespaldo(respaldo);
        }
        completarAntecedentes(actual.personaId(), limpios);
        int filas = jdbc.sql("update afiliado.beneficiario set parentesco_id = :parentesco, rex = :rex, "
                        + "fecha_inicio = :inicio, fecha_termino = :termino, estado = 'PENDIENTE', motivo = null, "
                        + "resuelta_por = null, resuelta_en = null, actualizado_en = :ahora, "
                        + "actualizado_por = :usuario, version = version + 1 where id = :id and version = :version")
                .param("parentesco", limpios.parentesco.id()).param("rex", limpios.rex).param("inicio", limpios.inicio)
                .param("termino", limpios.termino).param("ahora", ahora()).param("usuario", usuario()).param("id", id)
                .param("version", version).update();
        if (filas == 0) {
            throw new AfiliadoInvalidoException("general", CAMBIADA);
        }
        if (nuevoRespaldo) {
            guardarRespaldo(id, nombreArchivo, respaldo);
        }
        auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, ENTIDAD, id, "MODIFICAR",
                valores(actual.afiliadoId(), actual.personaId(), actual), valores(actual.afiliadoId(),
                        actual.personaId(), limpios, PENDIENTE)));
    }

    // ------------------------------------------------------------------ apoyo

    private static final String SELECT = "select b.* from afiliado.beneficiario b";

    /** La fila de la tabla, antes de sumarle los datos de la persona y el nombre del parentesco. */
    private record Fila(long id, int version, long afiliadoId, long personaId, long parentescoId, String estado,
            String rex, LocalDate inicio, LocalDate termino, String motivo, Long resueltaPor,
            OffsetDateTime resueltaEn, Long registradaPor, OffsetDateTime registradaEn) {
    }

    private Fila sinCompletar(long id) {
        return jdbc.sql(SELECT + " where b.id = :id").param("id", id).query((rs, n) -> fila(rs)).optional()
                .orElseThrow(() -> new NoSuchElementException("No existe la carga " + id));
    }

    /** Suma los datos de la persona (módulo persona) y el nombre del parentesco (módulo catalogo). */
    private Carga completar(Fila f) {
        Persona persona = personas.buscar(f.personaId()).orElseThrow();
        Antecedentes antecedentes = personas.antecedentes(f.personaId());
        String parentesco = catalogos.buscar(Catalogo.PARENTESCO, f.parentescoId()).map(ValorCatalogo::nombre)
                .orElse("");
        DatosPersona d = persona.datos();
        return new Carga(f.id(), f.version(), f.afiliadoId(), f.personaId(), d.rut(), d.nombres(),
                d.apellidoPaterno(), d.apellidoMaterno(), antecedentes.sexo(), antecedentes.fechaNacimiento(),
                f.parentescoId(), parentesco, f.estado(), f.rex(), f.inicio(), f.termino(), f.motivo(),
                f.resueltaPor(), f.resueltaEn(), f.registradaPor(), f.registradaEn());
    }

    private static Fila fila(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Fila(rs.getLong("id"), rs.getInt("version"), rs.getLong("afiliado_id"), rs.getLong("persona_id"),
                rs.getLong("parentesco_id"), rs.getString("estado"), rs.getString("rex"),
                rs.getObject("fecha_inicio", LocalDate.class), rs.getObject("fecha_termino", LocalDate.class),
                rs.getString("motivo"), rs.getObject("resuelta_por", Long.class),
                rs.getObject("resuelta_en", OffsetDateTime.class), rs.getObject("creado_por", Long.class),
                rs.getObject("creado_en", OffsetDateTime.class));
    }

    /** Datos ya validados y limpios. */
    private record Datos(String nombres, String apellidoPaterno, String apellidoMaterno, String sexo,
            LocalDate nacimiento, ValorCatalogo parentesco, String rex, LocalDate inicio, LocalDate termino) {
    }

    private Datos validar(DatosCarga d) {
        String nombres = texto(d.nombres(), "nombres", "Debe ingresar los nombres", 100);
        String paterno = texto(d.apellidoPaterno(), "apellido_paterno", "Debe ingresar el apellido paterno", 60);
        String materno = d.apellidoMaterno() == null || d.apellidoMaterno().isBlank() ? null
                : texto(d.apellidoMaterno(), "apellido_materno", "", 60);
        String sexo = d.sexo() == null ? "" : d.sexo().strip().toUpperCase();
        if (!sexo.equals("F") && !sexo.equals("M")) {
            throw new AfiliadoInvalidoException("sexo", "Debe elegir el sexo");
        }
        LocalDate hoy = LocalDate.now(ValidadorFicha.ZONA);
        if (d.nacimiento() == null) {
            throw new AfiliadoInvalidoException("fecha_nacimiento", "Debe ingresar la fecha de nacimiento");
        }
        if (d.nacimiento().isAfter(hoy)) {
            throw new AfiliadoInvalidoException("fecha_nacimiento", "La fecha de nacimiento no puede ser futura");
        }
        ValorCatalogo parentesco = d.parentescoId() == null ? null
                : catalogos.buscar(Catalogo.PARENTESCO, d.parentescoId()).orElse(null);
        if (parentesco == null || !parentesco.activo()) {
            throw new AfiliadoInvalidoException("parentesco_id", "Debe elegir el parentesco");
        }
        String rex = d.rex() == null ? "" : d.rex().strip();
        if (rex.isEmpty()) {
            throw new AfiliadoInvalidoException("rex", "Debe ingresar el número de la resolución (REX)");
        }
        if (rex.length() > LARGO_REX) {
            throw new AfiliadoInvalidoException("rex", "La REX admite hasta " + LARGO_REX + " caracteres");
        }
        if (d.inicio() == null) {
            throw new AfiliadoInvalidoException("fecha_inicio", "Debe ingresar la fecha de inicio");
        }
        if (d.termino() == null) {
            throw new AfiliadoInvalidoException("fecha_termino", "Debe ingresar la fecha de término");
        }
        if (d.termino().isBefore(d.inicio())) {
            throw new AfiliadoInvalidoException("fecha_termino", "La fecha de término es anterior al inicio");
        }
        return new Datos(nombres, paterno, materno, sexo, d.nacimiento(), parentesco, rex, d.inicio(), d.termino());
    }

    private static String texto(String valor, String campo, String faltante, int largo) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty()) {
            throw new AfiliadoInvalidoException(campo, faltante);
        }
        if (limpio.length() > largo) {
            throw new AfiliadoInvalidoException(campo, "Admite hasta " + largo + " caracteres");
        }
        return limpio;
    }

    private static Rut rut(String texto) {
        try {
            return Rut.de(texto);
        } catch (RutInvalidoException e) {
            throw new AfiliadoInvalidoException("rut", "El RUT no es válido");
        }
    }

    private static DatosPersona identificacion(Rut rut, Datos d) {
        return new DatosPersona(rut, d.nombres, d.apellidoPaterno, d.apellidoMaterno, null);
    }

    /** Si la persona ya estaba en el sistema, solo se completa el sexo o el nacimiento que le faltaban. */
    private void completarAntecedentes(long personaId, Datos d) {
        Antecedentes a = personas.antecedentes(personaId);
        if (a.sexo() != null && a.fechaNacimiento() != null) {
            return;
        }
        personas.guardarAntecedentes(personaId, new Antecedentes(
                a.fechaNacimiento() != null ? a.fechaNacimiento() : d.nacimiento,
                a.sexo() != null ? a.sexo() : d.sexo, a.correoPersonal(), a.particular(), a.laboral(),
                a.contactos()));
    }

    private long insertar(long afiliadoId, long personaId, Datos d) {
        try {
            return jdbc.sql("insert into afiliado.beneficiario (afiliado_id, persona_id, parentesco_id, estado, rex, "
                            + "fecha_inicio, fecha_termino, creado_en, creado_por) values (:afiliado, :persona, "
                            + ":parentesco, 'PENDIENTE', :rex, :inicio, :termino, :ahora, :usuario) returning id")
                    .param("afiliado", afiliadoId).param("persona", personaId).param("parentesco", d.parentesco.id())
                    .param("rex", d.rex).param("inicio", d.inicio).param("termino", d.termino).param("ahora", ahora())
                    .param("usuario", usuario()).query(Long.class).single();
        } catch (DuplicateKeyException e) {
            throw new AfiliadoInvalidoException("rut", "Esa persona ya es carga de un afiliado");
        }
    }

    private static void exigirRespaldo(byte[] respaldo) {
        if (respaldo == null || respaldo.length == 0) {
            throw new AfiliadoInvalidoException("respaldo", "Debe adjuntar la resolución (REX)");
        }
    }

    private void guardarRespaldo(long id, String nombreArchivo, byte[] respaldo) {
        try {
            documentos.guardar(new NuevoDocumento(TIPO_RESPALDO,
                    nombreArchivo == null || nombreArchivo.isBlank() ? "rex" : nombreArchivo.strip(), ENTIDAD, id),
                    respaldo);
        } catch (ArchivoNoValidoException e) {
            throw new AfiliadoInvalidoException("respaldo", e.getMessage());
        }
    }

    private static Map<String, Object> valores(long afiliadoId, long personaId, Datos d, String estado) {
        Map<String, Object> v = base(afiliadoId, personaId, d.parentesco.nombre(), d.rex, d.inicio, d.termino);
        v.put("estado", estado);
        return v;
    }

    private static Map<String, Object> valores(long afiliadoId, long personaId, Carga c) {
        Map<String, Object> v = base(afiliadoId, personaId, c.parentesco(), c.rex(), c.inicio(), c.termino());
        v.put("estado", c.estado());
        return v;
    }

    private static Map<String, Object> base(long afiliadoId, long personaId, String parentesco, String rex,
            LocalDate inicio, LocalDate termino) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("afiliadoId", afiliadoId);
        v.put("personaId", personaId);
        v.put("parentesco", parentesco);
        v.put("rex", rex);
        v.put("fechaInicio", inicio.toString());
        v.put("fechaTermino", termino.toString());
        return v;
    }

    private void exigir(String acciones) {
        if (!alcances.de(MODULO_MATRIZ, acciones).esTotal()) {
            throw new AccessDeniedException("Sin permiso para registrar cargas");
        }
    }

    private Long usuario() {
        Optional<Long> id = Optional.ofNullable(usuarioActual.getIfAvailable()).flatMap(UsuarioActual::id);
        return id.orElse(null);
    }

    private static OffsetDateTime ahora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
