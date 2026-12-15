package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Parametros;
import cl.mineduc.bienestar.comun.ExportadorTabular;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.AcuerdoRequeridoException;
import cl.mineduc.bienestar.consejo.Acuerdos;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Parámetros con vigencia que define el Consejo (RF-CAT-004, RN-056). Sin lista fija de códigos (S-5).
 *
 * <ul>
 * <li>S-2: un parámetro se modifica solo mientras su vigencia no empieza; uno vigente se cambia con una nueva
 * versión, que cierra la anterior el día previo (RN-008).</li>
 * <li>RN-037 y D-P6B-3: todo parámetro nuevo cita el acuerdo del Consejo que lo aprueba.</li>
 * <li>S-6: las vigencias de un código no se superponen; se valida con un bloqueo por código mientras se guarda.</li>
 * </ul>
 */
@Service
class ParametrosServicio implements Parametros {

    static final String ENTIDAD = "parametro";
    static final int POR_PAGINA = 20;
    static final int LARGO_CODIGO = 40;
    static final int LARGO_DEFINIDO_POR = 80;
    private static final Pattern CODIGO = Pattern.compile("[A-Z][A-Z0-9_]*");
    private static final BigDecimal MAXIMO = new BigDecimal("10000000000");

    /** Lo que llega del formulario, ya convertido. Al modificar o versionar, el código no cambia. */
    record DatosParametro(String codigo, BigDecimal valor, LocalDate vigenteDesde, LocalDate vigenteHasta,
            String definidoPor, Long acuerdoId) {
    }

    /** Parámetro guardado. Público porque lo usa la plantilla. */
    public record Parametro(long id, String codigo, BigDecimal valor, LocalDate vigenteDesde, LocalDate vigenteHasta,
            String definidoPor, Long acuerdoId) {

        boolean futuro(LocalDate hoy) {
            return vigenteDesde.isAfter(hoy);
        }
    }

    /** Filtros de la grilla. */
    public record Filtro(String texto, LocalDate vigentesAl, int pagina) {

        public Filtro {
            texto = texto == null || texto.isBlank() ? null : texto.strip();
            pagina = Math.max(pagina, 1);
        }
    }

    /** Página de la grilla. */
    public record Pagina(List<Parametro> filas, long total, int pagina) {

        public int paginas() {
            return (int) Math.max(1, (total + POR_PAGINA - 1) / POR_PAGINA);
        }

        public long desde() {
            return total == 0 ? 0 : (long) (pagina - 1) * POR_PAGINA + 1;
        }

        public long hasta() {
            return Math.min((long) pagina * POR_PAGINA, total);
        }
    }

    private final JdbcClient jdbc;
    private final Auditoria auditoria;
    private final Acuerdos acuerdos;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    ParametrosServicio(JdbcClient jdbc, Auditoria auditoria, Acuerdos acuerdos,
            ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.auditoria = auditoria;
        this.acuerdos = acuerdos;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametroVigente> vigente(String codigo, LocalDate fecha) {
        if (codigo == null) {
            return Optional.empty();
        }
        return jdbc.sql("select * from catalogo.parametro where codigo = :codigo and vigente_desde <= :fecha "
                        + "and (vigente_hasta is null or vigente_hasta >= :fecha)")
                .param("codigo", codigo.strip().toUpperCase(Locale.ROOT)).param("fecha", fecha)
                .query((rs, n) -> {
                    Parametro p = parametro(rs);
                    return new ParametroVigente(p.id(), p.codigo(), p.valor(), p.vigenteDesde(), p.vigenteHasta(),
                            p.acuerdoId());
                })
                .optional();
    }

    @Transactional(readOnly = true)
    public Parametro leer(long id) {
        return jdbc.sql("select * from catalogo.parametro where id = :id").param("id", id)
                .query((rs, n) -> parametro(rs)).optional()
                .orElseThrow(() -> new NoSuchElementException("No existe el parámetro " + id));
    }

    @Transactional(readOnly = true)
    public Pagina buscar(Filtro filtro) {
        Condiciones condiciones = condiciones(filtro);
        long total = condiciones.aplicar(jdbc.sql("select count(*) from catalogo.parametro" + condiciones.where()))
                .query(Long.class).single();
        int pagina = (int) Math.min(filtro.pagina(), Math.max(1, (total + POR_PAGINA - 1) / POR_PAGINA));
        return new Pagina(consultar(condiciones, POR_PAGINA, (long) (pagina - 1) * POR_PAGINA), total, pagina);
    }

    /** RN-030: exporta la grilla filtrada, con auditoría. */
    @Transactional
    public ExportadorTabular.Archivo exportar(Filtro filtro, String formato) {
        Map<Long, String> referencias = new LinkedHashMap<>();
        List<List<String>> filas = new ArrayList<>();
        for (Parametro p : consultar(condiciones(filtro), Integer.MAX_VALUE, 0)) {
            String acuerdo = p.acuerdoId() == null ? "" : referencias.computeIfAbsent(p.acuerdoId(),
                    id -> acuerdos.buscar(id).map(Acuerdo::referencia).orElse(""));
            filas.add(List.of(p.codigo(), Formatos.numero(p.valor()), Formatos.fecha(p.vigenteDesde()),
                    Formatos.fecha(p.vigenteHasta()), p.definidoPor() == null ? "" : p.definidoPor(), acuerdo));
        }
        ExportadorTabular.Formato elegido = ExportadorTabular.Formato.de(formato);
        ExportadorTabular.Archivo archivo = ExportadorTabular.exportar("catalogo-parametros", "Parámetros",
                List.of("Código", "Valor", "Vigente desde", "Vigente hasta", "Definido por", "Acuerdo"), filas,
                elegido);
        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("texto", filtro.texto());
        filtros.put("vigentesAl", filtro.vigentesAl() == null ? null : filtro.vigentesAl().toString());
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("formato", elegido.extension());
        detalle.put("filas", filas.size());
        detalle.put("filtros", filtros);
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, null, "EXPORTAR", null, detalle));
        return archivo;
    }

    @Transactional
    public long crear(DatosParametro datos) {
        String codigo = codigo(datos.codigo());
        bloquear(codigo);
        validar(codigo, datos, null);
        long id = insertar(codigo, datos);
        auditoria.registrar(NuevoEvento.creacion(CatalogosServicio.MODULO, ENTIDAD, id, valores(leer(id))));
        return id;
    }

    /** S-2: solo un parámetro cuya vigencia aún no empieza. El código no cambia. */
    @Transactional
    public void modificar(long id, DatosParametro datos) {
        Parametro actual = leer(id);
        if (!actual.futuro(Formatos.hoy())) {
            throw new CatalogoInvalidoException("general", "Este parámetro ya está vigente: use Nueva versión");
        }
        bloquear(actual.codigo());
        validar(actual.codigo(), datos, id);
        jdbc.sql("update catalogo.parametro set valor = :valor, vigente_desde = :desde, vigente_hasta = :hasta, "
                        + "definido_por = :definido, acuerdo_id = :acuerdo, actualizado_en = :ahora, "
                        + "actualizado_por = :usuario, version = version + 1 where id = :id")
                .param("valor", datos.valor()).param("desde", datos.vigenteDesde())
                .param("hasta", datos.vigenteHasta()).param("definido", definidoPor(datos.definidoPor()))
                .param("acuerdo", datos.acuerdoId()).param("ahora", CatalogosServicio.ahora())
                .param("usuario", usuario()).param("id", id).update();
        Map<String, Object> antes = valores(actual);
        Map<String, Object> despues = valores(leer(id));
        if (!antes.equals(despues)) {
            auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, id, "MODIFICAR", antes, despues));
        }
    }

    /** S-2: cierra el parámetro el día anterior a la nueva fecha y crea otro valor con su acuerdo. */
    @Transactional
    public long nuevaVersion(long id, DatosParametro datos) {
        Parametro actual = leer(id);
        bloquear(actual.codigo());
        LocalDate desde = datos.vigenteDesde();
        if (desde == null) {
            throw new CatalogoInvalidoException("vigente_desde", "Debe ingresar la fecha de inicio de la nueva versión");
        }
        boolean dentro = desde.isAfter(actual.vigenteDesde())
                && (actual.vigenteHasta() == null || !desde.isAfter(actual.vigenteHasta()));
        if (!dentro) {
            throw new CatalogoInvalidoException("vigente_desde", "La nueva versión debe empezar después del "
                    + Formatos.fecha(actual.vigenteDesde())
                    + (actual.vigenteHasta() == null ? "" : " y a más tardar el " + Formatos.fecha(actual.vigenteHasta())));
        }
        Map<String, Object> antes = valores(actual);
        jdbc.sql("update catalogo.parametro set vigente_hasta = :hasta, actualizado_en = :ahora, "
                        + "actualizado_por = :usuario, version = version + 1 where id = :id")
                .param("hasta", desde.minusDays(1)).param("ahora", CatalogosServicio.ahora())
                .param("usuario", usuario()).param("id", id).update();
        validar(actual.codigo(), datos, null);
        long nuevo = insertar(actual.codigo(), datos);
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, id, "MODIFICAR", antes,
                valores(leer(id))));
        Map<String, Object> despues = valores(leer(nuevo));
        despues.put("version_de", id);
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, nuevo, "NUEVA_VERSION", antes,
                despues));
        return nuevo;
    }

    // ------------------------------------------------------------------ validación

    /** S-5: letras mayúsculas, números y guion bajo; se guarda en mayúsculas. */
    static String codigo(String texto) {
        if (Formatos.vacio(texto)) {
            throw new CatalogoInvalidoException("codigo", "Debe ingresar el código");
        }
        String codigo = texto.strip().toUpperCase(Locale.ROOT);
        if (codigo.length() > LARGO_CODIGO) {
            throw new CatalogoInvalidoException("codigo", "El código admite hasta " + LARGO_CODIGO + " caracteres");
        }
        if (!CODIGO.matcher(codigo).matches()) {
            throw new CatalogoInvalidoException("codigo",
                    "El código empieza con una letra y admite solo letras, números y guion bajo");
        }
        return codigo;
    }

    private void validar(String codigo, DatosParametro d, Long excluir) {
        if (d.valor() == null) {
            throw new CatalogoInvalidoException("valor", "Debe ingresar el valor");
        }
        if (d.valor().abs().compareTo(MAXIMO) >= 0 || d.valor().stripTrailingZeros().scale() > 4) {
            throw new CatalogoInvalidoException("valor", "El valor admite hasta 10 dígitos enteros y 4 decimales");
        }
        if (d.vigenteDesde() == null) {
            throw new CatalogoInvalidoException("vigente_desde", "Debe ingresar la fecha de inicio de la vigencia");
        }
        if (d.vigenteHasta() != null && d.vigenteHasta().isBefore(d.vigenteDesde())) {
            throw new CatalogoInvalidoException("vigente_hasta", "La vigencia termina antes de empezar");
        }
        String definido = definidoPor(d.definidoPor());
        if (definido != null && definido.length() > LARGO_DEFINIDO_POR) {
            throw new CatalogoInvalidoException("definido_por",
                    "«Definido por» admite hasta " + LARGO_DEFINIDO_POR + " caracteres");
        }
        try {
            acuerdos.exigir(d.acuerdoId());
        } catch (AcuerdoRequeridoException e) {
            throw new CatalogoInvalidoException("acuerdo_id", e.getMessage());
        }
        boolean superpuesto = jdbc.sql("select exists (select 1 from catalogo.parametro where codigo = :codigo "
                        + "and id <> :id and vigente_desde <= :fin and (vigente_hasta is null or vigente_hasta >= :desde))")
                .param("codigo", codigo).param("id", excluir == null ? -1L : excluir)
                .param("fin", d.vigenteHasta() == null ? LocalDate.of(9999, 12, 31) : d.vigenteHasta())
                .param("desde", d.vigenteDesde()).query(Boolean.class).single();
        if (superpuesto) {
            throw new CatalogoInvalidoException("vigente_desde",
                    "La vigencia se superpone con otro valor del parámetro");
        }
    }

    /** S-6: bloqueo por código hasta el fin de la transacción; no requiere extensiones de PostgreSQL. */
    private void bloquear(String codigo) {
        jdbc.sql("select pg_advisory_xact_lock(hashtext('catalogo.parametro:' || :codigo))").param("codigo", codigo)
                .query().singleRow();
    }

    private static String definidoPor(String texto) {
        return Formatos.vacio(texto) ? null : texto.strip();
    }

    // ------------------------------------------------------------------ SQL

    private long insertar(String codigo, DatosParametro d) {
        return jdbc.sql("insert into catalogo.parametro (codigo, valor, vigente_desde, vigente_hasta, definido_por, "
                        + "acuerdo_id, creado_en, creado_por) values (:codigo, :valor, :desde, :hasta, :definido, "
                        + ":acuerdo, :ahora, :usuario) returning id")
                .param("codigo", codigo).param("valor", d.valor()).param("desde", d.vigenteDesde())
                .param("hasta", d.vigenteHasta()).param("definido", definidoPor(d.definidoPor()))
                .param("acuerdo", d.acuerdoId()).param("ahora", CatalogosServicio.ahora())
                .param("usuario", usuario()).query(Long.class).single();
    }

    private record Condiciones(String where, Map<String, Object> valores) {

        JdbcClient.StatementSpec aplicar(JdbcClient.StatementSpec sentencia) {
            valores.forEach(sentencia::param);
            return sentencia;
        }
    }

    private static Condiciones condiciones(Filtro filtro) {
        List<String> partes = new ArrayList<>();
        Map<String, Object> valores = new LinkedHashMap<>();
        if (filtro.texto() != null) {
            partes.add("codigo like :texto");
            valores.put("texto", "%" + filtro.texto().toUpperCase(Locale.ROOT).replace("%", "").replace("_", "\\_")
                    + "%");
        }
        if (filtro.vigentesAl() != null) {
            partes.add("vigente_desde <= :al and (vigente_hasta is null or vigente_hasta >= :al)");
            valores.put("al", filtro.vigentesAl());
        }
        return new Condiciones(partes.isEmpty() ? "" : " where " + String.join(" and ", partes), valores);
    }

    private List<Parametro> consultar(Condiciones condiciones, int limite, long desde) {
        return condiciones.aplicar(jdbc.sql("select * from catalogo.parametro" + condiciones.where()
                        + " order by codigo, vigente_desde, id limit :limite offset :desde"))
                .param("limite", limite).param("desde", desde).query((rs, n) -> parametro(rs)).list();
    }

    private static Parametro parametro(ResultSet rs) throws SQLException {
        return new Parametro(rs.getLong("id"), rs.getString("codigo"), rs.getBigDecimal("valor"),
                rs.getObject("vigente_desde", LocalDate.class), rs.getObject("vigente_hasta", LocalDate.class),
                rs.getString("definido_por"), rs.getObject("acuerdo_id", Long.class));
    }

    /** Valores para la auditoría (RF-ACC-005). */
    private static Map<String, Object> valores(Parametro p) {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("codigo", p.codigo());
        valores.put("valor", p.valor().stripTrailingZeros().toPlainString());
        valores.put("vigente_desde", p.vigenteDesde().toString());
        valores.put("vigente_hasta", p.vigenteHasta() == null ? null : p.vigenteHasta().toString());
        valores.put("definido_por", p.definidoPor());
        valores.put("acuerdo_id", p.acuerdoId());
        return valores;
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }
}
