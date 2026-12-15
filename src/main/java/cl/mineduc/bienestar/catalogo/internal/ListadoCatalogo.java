package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.catalogo.internal.Campo.Tipo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Grilla genérica de PT-05 (D-P6-4): columnas, filtros, orden y paginación resueltos en la base. Como el servicio
 * genérico, arma el SQL solo con los nombres de {@link DefinicionCatalogo}; los valores van como parámetros.
 */
@Component
class ListadoCatalogo {

    static final int POR_PAGINA = 20;

    /** Filtros de la grilla; los valores fuera de lo permitido se ignoran. */
    record Filtro(String texto, String estado, Long padre, Long abuelo, String orden, String direccion, int pagina) {

        Filtro {
            texto = texto == null || texto.isBlank() ? null : texto.strip();
            estado = "inactivos".equals(estado) || "todos".equals(estado) ? estado : "activos";
            orden = "codigo".equals(orden) ? "codigo" : "nombre";
            direccion = "desc".equals(direccion) ? "desc" : "asc";
            pagina = Math.max(pagina, 1);
        }
    }

    /** Fila de la grilla: los valores para mostrar, en el orden de las columnas. */
    public record Fila(long id, List<String> valores, boolean activo) {
    }

    /** Página de resultados. */
    public record Pagina(List<String> columnas, List<Fila> filas, long total, int pagina) {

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

    ListadoCatalogo(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Pagina buscar(DefinicionCatalogo d, Filtro filtro) {
        Condiciones condiciones = condiciones(d, filtro);
        long total = condiciones.aplicar(jdbc.sql("select count(*) from catalogo." + d.tabla() + " t"
                + condiciones.where())).query(Long.class).single();
        int pagina = (int) Math.min(filtro.pagina(), Math.max(1, (total + POR_PAGINA - 1) / POR_PAGINA));
        return new Pagina(columnas(d), consultar(d, filtro, condiciones, POR_PAGINA,
                (long) (pagina - 1) * POR_PAGINA), total, pagina);
    }

    /** Cantidad de valores activos, para la lista de catálogos. */
    long activos(DefinicionCatalogo d) {
        return jdbc.sql("select count(*) from catalogo." + d.tabla() + " where activo").query(Long.class).single();
    }

    /** Todas las filas que cumplen el filtro, para exportar (RN-030). */
    List<Fila> todas(DefinicionCatalogo d, Filtro filtro) {
        return consultar(d, filtro, condiciones(d, filtro), Integer.MAX_VALUE, 0);
    }

    /** Encabezados: los campos, el nivel superior del padre (por ejemplo, la región de una comuna) y el estado. */
    static List<String> columnas(DefinicionCatalogo d) {
        List<String> columnas = new ArrayList<>();
        d.campos().forEach(c -> columnas.add(c.etiqueta()));
        abuelo(d).ifPresent(a -> columnas.add(a.etiqueta()));
        columnas.add("Estado");
        return columnas;
    }

    /** Campo padre del padre: la región de una comuna. */
    static Optional<Campo> abuelo(DefinicionCatalogo d) {
        return d.padre().flatMap(p -> DefinicionCatalogo.de(p.referencia()).padre());
    }

    private List<Fila> consultar(DefinicionCatalogo d, Filtro filtro, Condiciones condiciones, int limite,
            long desde) {
        List<String> expresiones = new ArrayList<>();
        for (Campo c : d.campos()) {
            expresiones.add(c.tipo() == Tipo.REFERENCIA ? nombreDe(c, "t." + c.columna(), "r" + expresiones.size())
                    : "t." + c.columna());
        }
        Campo padre = d.padre().orElse(null);
        abuelo(d).ifPresent(a -> {
            DefinicionCatalogo intermedio = DefinicionCatalogo.de(padre.referencia());
            DefinicionCatalogo superior = DefinicionCatalogo.de(a.referencia());
            expresiones.add("(select " + superior.expresionNombre().replace("t.", "a.") + " from catalogo."
                    + intermedio.tabla() + " p join catalogo." + superior.tabla() + " a on a.id = p." + a.columna()
                    + " where p.id = t." + padre.columna() + ")");
        });
        String columnaOrden = "codigo".equals(filtro.orden()) && d.columnaCodigo() != null ? "t." + d.columnaCodigo()
                : d.expresionNombre();
        StringBuilder sql = new StringBuilder("select t.id, t.activo");
        for (int i = 0; i < expresiones.size(); i++) {
            sql.append(", ").append(expresiones.get(i)).append(" as c").append(i);
        }
        sql.append(" from catalogo.").append(d.tabla()).append(" t").append(condiciones.where())
                .append(" order by ").append(columnaOrden).append(" ").append(filtro.direccion())
                .append(", t.id limit :limite offset :desde");
        int columnas = expresiones.size();
        return condiciones.aplicar(jdbc.sql(sql.toString())).param("limite", limite).param("desde", desde)
                .query((rs, n) -> {
                    List<String> valores = new ArrayList<>();
                    for (int i = 0; i < columnas; i++) {
                        String valor = rs.getString("c" + i);
                        Campo campo = i < d.campos().size() ? d.campos().get(i) : null;
                        valores.add(mostrar(campo, valor));
                    }
                    valores.add(rs.getBoolean("activo") ? "Activo" : "Inactivo");
                    return new Fila(rs.getLong("id"), valores, rs.getBoolean("activo"));
                })
                .list();
    }

    /** Texto de una celda: el nombre de la opción y «Sí» o «No» en las casillas. */
    static String mostrar(Campo campo, String valor) {
        if (campo == null || valor == null) {
            return valor;
        }
        return switch (campo.tipo()) {
            case OPCION -> campo.opciones().getOrDefault(valor, valor);
            case SINO -> "t".equals(valor) || "true".equals(valor) ? "Sí" : "No";
            default -> valor;
        };
    }

    /** Subconsulta con el nombre del valor referido. */
    private static String nombreDe(Campo campo, String columnaFk, String alias) {
        DefinicionCatalogo referida = DefinicionCatalogo.de(campo.referencia());
        return "(select " + referida.expresionNombre().replace("t.", alias + ".") + " from catalogo."
                + referida.tabla() + " " + alias + " where " + alias + ".id = " + columnaFk + ")";
    }

    private record Condiciones(String where, Map<String, Object> valores) {

        JdbcClient.StatementSpec aplicar(JdbcClient.StatementSpec sentencia) {
            valores.forEach(sentencia::param);
            return sentencia;
        }
    }

    private static Condiciones condiciones(DefinicionCatalogo d, Filtro filtro) {
        List<String> partes = new ArrayList<>();
        Map<String, Object> valores = new LinkedHashMap<>();
        if (filtro.texto() != null) {
            String busqueda = "lower(" + d.expresionNombre() + ") like :texto";
            if (d.columnaCodigo() != null) {
                busqueda = "(" + busqueda + " or lower(t." + d.columnaCodigo() + ") like :texto)";
            }
            partes.add(busqueda);
            valores.put("texto", "%" + filtro.texto().toLowerCase(Locale.ROOT).replace("%", "").replace("_", "")
                    + "%");
        }
        if ("activos".equals(filtro.estado())) {
            partes.add("t.activo");
        } else if ("inactivos".equals(filtro.estado())) {
            partes.add("not t.activo");
        }
        d.padre().ifPresent(padre -> {
            if (filtro.padre() != null) {
                partes.add("t." + padre.columna() + " = :padre");
                valores.put("padre", filtro.padre());
            }
            abuelo(d).ifPresent(a -> {
                if (filtro.abuelo() != null) {
                    partes.add("t." + padre.columna() + " in (select p.id from catalogo."
                            + DefinicionCatalogo.de(padre.referencia()).tabla() + " p where p." + a.columna()
                            + " = :abuelo)");
                    valores.put("abuelo", filtro.abuelo());
                }
            });
        });
        return new Condiciones(partes.isEmpty() ? "" : " where " + String.join(" and ", partes), valores);
    }
}
