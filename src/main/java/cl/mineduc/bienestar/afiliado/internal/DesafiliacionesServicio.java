package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Folios;
import cl.mineduc.bienestar.catalogo.ProcesoAnualNoAbiertoException;
import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.Acuerdos;
import cl.mineduc.bienestar.documento.ArchivoNoValidoException;
import cl.mineduc.bienestar.documento.Documentos;
import cl.mineduc.bienestar.documento.NuevoDocumento;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Desafiliación de un afiliado (RF-AFI-004; RN-007, RN-034, RN-035, RN-037; plan E2-P3).
 *
 * <ul>
 * <li><b>Renuncia:</b> la solicitud escrita, con su fecha y respaldo, la registra quien tiene crear (Beneficios o la
 * Jefatura, S-2). La resolución y la baja son de la Jefatura: enlaza el acuerdo del Consejo, registra «acepta» o
 * «rechaza» y, si acepta, la fecha de baja. Mientras no hay resolución, el afiliado sigue vigente.</li>
 * <li><b>Otros motivos</b> (fallecimiento, desvinculación, no pago de aporte, permiso sin goce de sueldo, otro): los
 * registra la Jefatura, sin Consejo, con motivo, fecha y, para «otro», detalle.</li>
 * <li>Resolver y dar de baja exigen modificar y aprobar con un mismo perfil. Una baja no se deshace (S-3): se corrige
 * anulando el registro.</li>
 * <li>La baja no puede ser futura ni anterior a la fecha de afiliación (S-5). Fallecimiento deja al afiliado
 * «Fallecido»; la renuncia aceptada, «Renunciado»; los demás motivos, «Desafiliado» (S-1).</li>
 * </ul>
 */
@Service
class DesafiliacionesServicio {

    static final String ENTIDAD = "desafiliacion";
    static final String RENUNCIA = "RENUNCIA";
    static final String FALLECIMIENTO = "FALLECIMIENTO";
    static final String OTRO = "OTRO";
    static final Set<String> MOTIVOS_BAJA = Set.of(FALLECIMIENTO, "DESVINCULACION", "NO_PAGO_APORTE",
            "PERMISO_SIN_GOCE", OTRO);
    static final String TIPO_RESPALDO = "SOLICITUD_RENUNCIA";
    static final String CAMBIADA = "Otra persona modificó este registro. Vuelva a abrirlo antes de continuar";
    static final int LARGO_DETALLE = 300;

    /** Una desafiliación. Pública porque la usan las plantillas. */
    public record Desafiliacion(long id, int version, long afiliadoId, String folio, String motivo, String detalle,
            LocalDate fechaSolicitud, Long documentoId, Long acuerdoId, String resolucion, LocalDate fecha) {

        /** Renuncia solicitada que el Consejo todavía no resuelve. */
        public boolean pendiente() {
            return RENUNCIA.equals(motivo) && resolucion == null;
        }
    }

    private final JdbcClient jdbc;
    private final Folios folios;
    private final Documentos documentos;
    private final Acuerdos acuerdos;
    private final AfiliadosServicio afiliados;
    private final EstadosServicio estados;
    private final AlcanceActual alcances;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    @SuppressWarnings("java:S107")
    DesafiliacionesServicio(JdbcClient jdbc, Folios folios, Documentos documentos, Acuerdos acuerdos,
            AfiliadosServicio afiliados, EstadosServicio estados, AlcanceActual alcances, Auditoria auditoria,
            ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.folios = folios;
        this.documentos = documentos;
        this.acuerdos = acuerdos;
        this.afiliados = afiliados;
        this.estados = estados;
        this.alcances = alcances;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    /**
     * Las desafiliaciones del afiliado, la más reciente primero.
     *
     * @throws NoSuchElementException si la ficha no existe o está fuera del alcance del usuario
     */
    @Transactional(readOnly = true)
    public List<Desafiliacion> listar(long afiliadoId) {
        afiliados.ficha(afiliadoId);
        return jdbc.sql("select * from afiliado.desafiliacion where afiliado_id = :id order by id desc")
                .param("id", afiliadoId).query((rs, n) -> desafiliacion(rs)).list();
    }

    /**
     * El respaldo de la solicitud de renuncia; la descarga queda auditada por el módulo de documentos.
     *
     * @throws NoSuchElementException si no existe, no tiene respaldo o el afiliado está fuera del alcance del usuario
     */
    @Transactional
    public AdjuntosServicio.Descarga respaldo(long id) {
        Desafiliacion d = leer(id);
        afiliados.ficha(d.afiliadoId());
        if (d.documentoId() == null) {
            throw new NoSuchElementException("La desafiliación " + id + " no tiene respaldo");
        }
        var documento = documentos.buscar(d.documentoId())
                .orElseThrow(() -> new NoSuchElementException("La desafiliación " + id + " no tiene respaldo"));
        return new AdjuntosServicio.Descarga(documento, documentos.leerContenido(documento.id()));
    }

    /**
     * Registra la solicitud escrita de renuncia. El afiliado sigue vigente hasta que el Consejo resuelva.
     *
     * @return el id de la desafiliación
     */
    @Transactional
    public long solicitarRenuncia(long afiliadoId, LocalDate fechaSolicitud, String nombreArchivo, byte[] respaldo) {
        Ficha ficha = afiliados.ficha(afiliadoId);
        exigir("C");
        exigirVigente(ficha);
        fecha("fecha_solicitud", fechaSolicitud, ficha, "La fecha de la solicitud");
        if (respaldo == null || respaldo.length == 0) {
            throw new AfiliadoInvalidoException("respaldo", "Debe adjuntar la solicitud escrita");
        }
        long id = insertar(afiliadoId, RENUNCIA, null, fechaSolicitud, null);
        try {
            long documento = documentos.guardar(new NuevoDocumento(TIPO_RESPALDO,
                    nombreArchivo == null || nombreArchivo.isBlank() ? "solicitud" : nombreArchivo.strip(), ENTIDAD, id),
                    respaldo).id();
            jdbc.sql("update afiliado.desafiliacion set documento_id = :documento where id = :id")
                    .param("documento", documento).param("id", id).update();
        } catch (ArchivoNoValidoException e) {
            throw new AfiliadoInvalidoException("respaldo", e.getMessage());
        }
        auditoria.registrar(NuevoEvento.creacion(AfiliadosServicio.MODULO, ENTIDAD, id,
                Map.of("afiliadoId", afiliadoId, "motivo", RENUNCIA, "fechaSolicitud", fechaSolicitud.toString())));
        return id;
    }

    /**
     * RN-034: la resolución del Consejo sobre una renuncia. Si acepta, el afiliado queda «Renunciado» en la fecha de
     * baja; si rechaza, sigue vigente.
     *
     * @param version la de la desafiliación que se tenía a la vista
     */
    @Transactional
    public void resolverRenuncia(long id, int version, Long acuerdoId, boolean acepta, LocalDate fechaBaja) {
        Desafiliacion actual = leer(id);
        Ficha ficha = afiliados.ficha(actual.afiliadoId());
        exigir("MX");
        if (!actual.pendiente()) {
            throw new AfiliadoInvalidoException("general", "La renuncia ya está resuelta");
        }
        Acuerdo acuerdo = acuerdoId == null ? null : acuerdos.buscar(acuerdoId).orElse(null);
        if (acuerdo == null) {
            throw new AfiliadoInvalidoException("acuerdo", "La renuncia requiere la resolución del Consejo");
        }
        if (acuerdo.fechaSesion().isBefore(actual.fechaSolicitud())) {
            throw new AfiliadoInvalidoException("acuerdo", "El acuerdo debe ser de una sesión posterior a la solicitud");
        }
        if (acepta) {
            exigirVigente(ficha);
            fecha("fecha", fechaBaja, ficha, "La fecha de baja");
        }
        int filas = jdbc.sql("update afiliado.desafiliacion set acuerdo_id = :acuerdo, resolucion = :resolucion, "
                        + "fecha = :fecha, actualizado_en = :ahora, actualizado_por = :usuario, version = version + 1 "
                        + "where id = :id and version = :version")
                .param("acuerdo", acuerdo.id()).param("resolucion", acepta ? "ACEPTA" : "RECHAZA")
                .param("fecha", acepta ? fechaBaja : null).param("ahora", ahora()).param("usuario", usuario())
                .param("id", id).param("version", version).update();
        if (filas == 0) {
            throw new AfiliadoInvalidoException("general", CAMBIADA);
        }
        Map<String, Object> despues = new LinkedHashMap<>();
        despues.put("resolucion", acepta ? "ACEPTA" : "RECHAZA");
        despues.put("acuerdo", acuerdo.referencia());
        despues.put("fecha", acepta ? fechaBaja.toString() : null);
        auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, ENTIDAD, id, "RESOLVER",
                Map.of("resolucion", "PENDIENTE"), despues));
        if (acepta) {
            aplicarBaja(ficha, -1, "RENUNCIADO", fechaBaja, "Renuncia aceptada por el Consejo");
        }
    }

    /**
     * Baja por un motivo que no es renuncia: no pasa por el Consejo.
     *
     * @param version la de la ficha que se tenía a la vista
     * @return el id de la desafiliación
     */
    @Transactional
    public long darDeBaja(long afiliadoId, int version, String motivo, String detalle, LocalDate fecha) {
        Ficha ficha = afiliados.ficha(afiliadoId);
        exigir("MX");
        if (RENUNCIA.equals(motivo)) {
            throw new AfiliadoInvalidoException("motivo", "La renuncia requiere la resolución del Consejo");
        }
        if (motivo == null || !MOTIVOS_BAJA.contains(motivo)) {
            throw new AfiliadoInvalidoException("motivo", "Debe elegir el motivo");
        }
        String texto = detalle == null || detalle.isBlank() ? null : detalle.strip();
        if (OTRO.equals(motivo) && texto == null) {
            throw new AfiliadoInvalidoException("detalle", "Debe detallar el motivo");
        }
        if (texto != null && texto.length() > LARGO_DETALLE) {
            throw new AfiliadoInvalidoException("detalle", "El detalle admite hasta " + LARGO_DETALLE + " caracteres");
        }
        exigirVigente(ficha);
        fecha("fecha", fecha, ficha, "La fecha de baja");
        if (version != ficha.version()) {
            throw new AfiliadoInvalidoException("general", AfiliadosServicio.FICHA_CAMBIADA);
        }
        long id = insertar(afiliadoId, motivo, texto, null, fecha);
        auditoria.registrar(NuevoEvento.creacion(AfiliadosServicio.MODULO, ENTIDAD, id,
                Map.of("afiliadoId", afiliadoId, "motivo", motivo, "fecha", fecha.toString())));
        aplicarBaja(ficha, version, FALLECIMIENTO.equals(motivo) ? "FALLECIDO" : "DESAFILIADO", fecha,
                "Baja por " + motivo.toLowerCase().replace('_', ' '));
        return id;
    }

    // ------------------------------------------------------------------ apoyo

    /** Cambia el estado de la afiliación, recalcula la habilitación y anota el historial. */
    private void aplicarBaja(Ficha ficha, int version, String estadoNuevo, LocalDate fecha, String motivo) {
        int filas = jdbc.sql("update afiliado.afiliado set estado_afiliacion = :estado, habilitado = false, "
                        + "fecha_renuncia = case when :estado = 'RENUNCIADO' then :fecha else fecha_renuncia end, "
                        + "actualizado_en = :ahora, actualizado_por = :usuario, version = version + 1 "
                        + "where id = :id and estado_afiliacion = 'VIGENTE' and eliminado_en is null "
                        + "and (:version < 0 or version = :version)")
                .param("estado", estadoNuevo).param("fecha", fecha).param("ahora", ahora())
                .param("usuario", usuario()).param("id", ficha.id()).param("version", version).update();
        if (filas == 0) {
            throw new AfiliadoInvalidoException("general", AfiliadosServicio.FICHA_CAMBIADA);
        }
        estados.anotar(ficha.id(), EstadosServicio.ESTADO, ficha.estado(), estadoNuevo, motivo);
        if (ficha.habilitado()) {
            estados.anotar(ficha.id(), EstadosServicio.HABILITACION, EstadosServicio.SI, EstadosServicio.NO,
                    "Por la baja");
        }
        auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, AfiliadosServicio.ENTIDAD, ficha.id(),
                "MODIFICAR", Map.of("estado", ficha.estado(), "habilitado", ficha.habilitado()),
                Map.of("estado", estadoNuevo, "habilitado", false, "fechaBaja", fecha.toString(), "motivo", motivo)));
    }

    private long insertar(long afiliadoId, String motivo, String detalle, LocalDate fechaSolicitud, LocalDate fecha) {
        LocalDate hoy = LocalDate.now(ValidadorFicha.ZONA);
        int folio;
        try {
            folio = folios.siguiente(ProcesoFolio.DESAFILIACION, hoy.getYear());
        } catch (ProcesoAnualNoAbiertoException e) {
            throw new AfiliadoInvalidoException("general", e.getMessage());
        }
        try {
            return jdbc.sql("insert into afiliado.desafiliacion (folio_anio, folio, afiliado_id, motivo, detalle, "
                            + "fecha_solicitud, fecha, creado_en, creado_por) values (:anio, :folio, :afiliado, :motivo, "
                            + ":detalle, :solicitud, :fecha, :ahora, :usuario) returning id")
                    .param("anio", hoy.getYear()).param("folio", folio).param("afiliado", afiliadoId)
                    .param("motivo", motivo).param("detalle", detalle).param("solicitud", fechaSolicitud)
                    .param("fecha", fecha).param("ahora", ahora()).param("usuario", usuario())
                    .query(Long.class).single();
        } catch (DuplicateKeyException e) {
            // El índice único parcial: ya hay una renuncia pendiente de resolución
            throw new AfiliadoInvalidoException("general", "Este afiliado ya tiene una renuncia pendiente de resolución");
        }
    }

    private Desafiliacion leer(long id) {
        return jdbc.sql("select * from afiliado.desafiliacion where id = :id").param("id", id)
                .query((rs, n) -> desafiliacion(rs)).optional()
                .orElseThrow(() -> new NoSuchElementException("No existe la desafiliación " + id));
    }

    private static Desafiliacion desafiliacion(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Desafiliacion(rs.getLong("id"), rs.getInt("version"), rs.getLong("afiliado_id"),
                rs.getInt("folio_anio") + "-" + rs.getInt("folio"), rs.getString("motivo"), rs.getString("detalle"),
                rs.getObject("fecha_solicitud", LocalDate.class), rs.getObject("documento_id", Long.class),
                rs.getObject("acuerdo_id", Long.class), rs.getString("resolucion"),
                rs.getObject("fecha", LocalDate.class));
    }

    private void exigir(String acciones) {
        if (!alcances.de(AfiliadosServicio.MODULO_MATRIZ, acciones).esTotal()) {
            throw new AccessDeniedException("Sin permiso para registrar desafiliaciones");
        }
    }

    private static void exigirVigente(Ficha ficha) {
        if (!"VIGENTE".equals(ficha.estado())) {
            throw new AfiliadoInvalidoException("general", "El afiliado ya no tiene una afiliación vigente");
        }
    }

    /** S-5: ni futura ni anterior a la afiliación. */
    private static void fecha(String campo, LocalDate fecha, Ficha ficha, String sujeto) {
        if (fecha == null) {
            throw new AfiliadoInvalidoException(campo, "Debe ingresar " + sujeto.toLowerCase());
        }
        if (fecha.isAfter(LocalDate.now(ValidadorFicha.ZONA))) {
            throw new AfiliadoInvalidoException(campo, sujeto + " no puede ser futura");
        }
        LocalDate afiliacion = ficha.datos().afiliacion() == null ? null : ficha.datos().afiliacion().fechaAfiliacion();
        if (afiliacion != null && fecha.isBefore(afiliacion)) {
            throw new AfiliadoInvalidoException(campo, sujeto + " no puede ser anterior a la afiliación");
        }
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    private static OffsetDateTime ahora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
