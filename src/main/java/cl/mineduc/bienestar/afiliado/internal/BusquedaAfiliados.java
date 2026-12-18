package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.comun.Alcance;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.comun.ExportadorTabular;
import cl.mineduc.bienestar.persona.Rut;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * PT-06: búsqueda y exportación de afiliados (RF-AFI-005, RN-030). El alcance del usuario es una condición de la
 * consulta: lo que queda fuera de su región no se cuenta, no se lista y no se exporta (RN-028). Las fichas anuladas no
 * aparecen.
 */
@Service
class BusquedaAfiliados {

    static final int POR_PAGINA = 20;
    static final String TODOS = "TODOS";
    static final Map<String, String> ESTADOS = ordenado("VIGENTE", "Vigente", "RENUNCIADO", "Renunciado", "FALLECIDO",
            "Fallecido");
    static final Map<String, String> SITUACIONES = ordenado("ACTIVO", "Activo", "JUBILADO", "Jubilado");
    /** S-4: la exportación lleva solo las columnas de la grilla. */
    static final List<String> COLUMNAS = List.of("RUT", "Nombre", "Situación", "Unidad", "Región", "Estado");

    /** Lo que parece un RUT o su comienzo: de 5 a 8 dígitos y, quizás, el verificador. */
    private static final Pattern COMO_RUT = Pattern.compile("^\\d{5,8}[\\dK]?$");
    private static final int PALABRAS_MAXIMAS = 8;
    private static final String SIN_TILDES = "'áàäâéèëêíìïîóòöôúùüûñÁÀÄÂÉÈËÊÍÌÏÎÓÒÖÔÚÙÜÛÑ', "
            + "'aaaaeeeeiiiioooouuuunaaaaeeeeiiiioooouuuun'";

    /** Filtros de la grilla. Los valores fuera de lo permitido se ignoran. Público porque lo usa la plantilla. */
    public record Filtro(String texto, String estado, String situacion, Long institucionId, Long unidadId,
            Long regionId, String direccion, int pagina) {

        public Filtro {
            texto = texto == null || texto.isBlank() ? null : texto.strip();
            estado = TODOS.equals(estado) || (estado != null && ESTADOS.containsKey(estado)) ? estado : "VIGENTE";
            situacion = situacion != null && SITUACIONES.containsKey(situacion) ? situacion : null;
            direccion = "desc".equals(direccion) ? "desc" : "asc";
            pagina = Math.max(pagina, 1);
        }

        static Filtro inicial() {
            return new Filtro(null, null, null, null, null, null, null, 1);
        }
    }

    /** Fila de la grilla, con los valores listos para mostrar. */
    public record Fila(long id, String rut, String nombre, String situacion, String unidad, String region,
            String estado) {
    }

    /** Página de resultados. */
    public record Pagina(List<Fila> filas, long total, int pagina) {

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
    private final Catalogos catalogos;
    private final AlcanceActual alcances;
    private final Auditoria auditoria;

    BusquedaAfiliados(JdbcClient jdbc, Catalogos catalogos, AlcanceActual alcances, Auditoria auditoria) {
        this.jdbc = jdbc;
        this.catalogos = catalogos;
        this.alcances = alcances;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public Pagina buscar(Filtro filtro) {
        Alcance alcance = alcances.de(AfiliadosServicio.MODULO_MATRIZ, "V");
        if (alcance.esNinguno()) {
            return new Pagina(List.of(), 0, 1);
        }
        Condiciones condiciones = condiciones(filtro, alcance);
        long total = condiciones.aplicar(jdbc.sql("select count(*) from afiliado.afiliado a" + condiciones.where()))
                .query(Long.class).single();
        int pagina = (int) Math.min(filtro.pagina(), Math.max(1, (total + POR_PAGINA - 1) / POR_PAGINA));
        return new Pagina(consultar(condiciones, filtro, POR_PAGINA, (long) (pagina - 1) * POR_PAGINA), total, pagina);
    }

    /**
     * RN-030: exporta todos los afiliados que cumplen el filtro, dentro del alcance con que el usuario puede exportar,
     * y lo deja auditado.
     */
    @Transactional
    public ExportadorTabular.Archivo exportar(Filtro filtro, String formato) {
        Alcance alcance = alcances.de(AfiliadosServicio.MODULO_MATRIZ, "VE");
        if (alcance.esNinguno()) {
            throw new AccessDeniedException("Sin permiso para exportar afiliados");
        }
        List<List<String>> filas = consultar(condiciones(filtro, alcance), filtro, Integer.MAX_VALUE, 0).stream()
                .map(f -> List.of(f.rut(), f.nombre(), f.situacion(), f.unidad(), f.region(), f.estado())).toList();
        ExportadorTabular.Formato elegido = ExportadorTabular.Formato.de(formato);
        ExportadorTabular.Archivo archivo = ExportadorTabular.exportar("afiliados", "Afiliados", COLUMNAS, filas,
                elegido);
        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("texto", filtro.texto());
        filtros.put("estado", filtro.estado());
        filtros.put("situacion", filtro.situacion());
        filtros.put("institucionId", filtro.institucionId());
        filtros.put("unidadId", filtro.unidadId());
        filtros.put("regionId", filtro.regionId());
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("formato", elegido.extension());
        detalle.put("filas", filas.size());
        detalle.put("filtros", filtros);
        auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, AfiliadosServicio.ENTIDAD, null, "EXPORTAR", null,
                detalle));
        return archivo;
    }

    // ------------------------------------------------------------------ SQL

    private record Condiciones(String where, Map<String, Object> valores) {

        JdbcClient.StatementSpec aplicar(JdbcClient.StatementSpec sentencia) {
            valores.forEach(sentencia::param);
            return sentencia;
        }
    }

    private static Condiciones condiciones(Filtro filtro, Alcance alcance) {
        List<String> partes = new ArrayList<>();
        Map<String, Object> valores = new LinkedHashMap<>();
        partes.add("a.eliminado_en is null");
        if (!alcance.esTotal()) {
            partes.add("a.region_id = :alcance");
            valores.put("alcance", alcance.regionId());
        }
        if (!TODOS.equals(filtro.estado())) {
            partes.add("a.estado_afiliacion = :estado");
            valores.put("estado", filtro.estado());
        }
        igual(partes, valores, "situacion_laboral", "situacion", filtro.situacion());
        igual(partes, valores, "institucion_id", "institucion", filtro.institucionId());
        igual(partes, valores, "unidad_id", "unidad", filtro.unidadId());
        igual(partes, valores, "region_id", "region", filtro.regionId());
        if (filtro.texto() != null) {
            texto(partes, valores, filtro.texto());
        }
        return new Condiciones(" where " + String.join(" and ", partes), valores);
    }

    private static void igual(List<String> partes, Map<String, Object> valores, String columna, String parametro,
            Object valor) {
        if (valor != null) {
            partes.add("a." + columna + " = :" + parametro);
            valores.put(parametro, valor);
        }
    }

    /** Si parece un RUT, busca por su comienzo; si no, exige cada palabra en el nombre, sin mayúsculas ni tildes. */
    private static void texto(List<String> partes, Map<String, Object> valores, String texto) {
        String comoRut = texto.replace(".", "").replace("-", "").replace(" ", "").toUpperCase();
        if (COMO_RUT.matcher(comoRut).matches()) {
            partes.add("replace(a.rut, '-', '') like :rut");
            valores.put("rut", comoRut + "%");
            return;
        }
        String[] palabras = texto.split("\\s+");
        for (int i = 0; i < Math.min(palabras.length, PALABRAS_MAXIMAS); i++) {
            partes.add("a.nombre_busqueda like '%' || translate(lower(:palabra" + i + "), " + SIN_TILDES + ") || '%'");
            valores.put("palabra" + i, palabras[i].replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_"));
        }
    }

    private List<Fila> consultar(Condiciones condiciones, Filtro filtro, int limite, long desde) {
        Map<Long, String> unidades = new HashMap<>();
        Map<Long, String> regiones = new HashMap<>();
        return condiciones.aplicar(jdbc.sql("select a.id, a.rut, a.nombres, a.apellido_paterno, a.apellido_materno, "
                        + "a.situacion_laboral, a.unidad_id, a.region_id, a.estado_afiliacion "
                        + "from afiliado.afiliado a" + condiciones.where()
                        + " order by a.nombre_busqueda " + filtro.direccion() + ", a.id limit :limite offset :desde"))
                .param("limite", limite).param("desde", desde)
                .query((rs, n) -> new Fila(rs.getLong("id"), new Rut(rs.getString("rut")).formateado(),
                        nombre(rs.getString("apellido_paterno"), rs.getString("apellido_materno"),
                                rs.getString("nombres")),
                        nombreDe(SITUACIONES, rs.getString("situacion_laboral")),
                        valor(unidades, Catalogo.UNIDAD, rs.getObject("unidad_id", Long.class)),
                        valor(regiones, Catalogo.REGION, rs.getObject("region_id", Long.class)),
                        nombreDe(ESTADOS, rs.getString("estado_afiliacion"))))
                .list();
    }

    /** «Pérez Inventada, Ana»: apellidos primero, que es como se ordena la grilla. */
    private static String nombre(String paterno, String materno, String nombres) {
        String apellidos = String.join(" ", List.of(paterno == null ? "" : paterno, materno == null ? "" : materno))
                .strip();
        return apellidos.isEmpty() ? nombres : apellidos + ", " + nombres;
    }

    private static String nombreDe(Map<String, String> nombres, String codigo) {
        return codigo == null ? "" : nombres.getOrDefault(codigo, codigo);
    }

    private String valor(Map<Long, String> conocidos, Catalogo catalogo, Long id) {
        if (id == null) {
            return "";
        }
        return conocidos.computeIfAbsent(id,
                clave -> catalogos.buscar(catalogo, clave).map(ValorCatalogo::nombre).orElse(""));
    }

    private static Map<String, String> ordenado(String... pares) {
        Map<String, String> mapa = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            mapa.put(pares[i], pares[i + 1]);
        }
        return mapa;
    }
}
