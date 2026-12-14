package cl.mineduc.bienestar.consejo.internal;

import cl.mineduc.bienestar.consejo.TipoSesion;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Lista de sesiones de PT-16, con filtros, orden y paginación en el servidor (skill ux-ui). */
@Component
class ListadoSesiones {

    static final int POR_PAGINA = 20;
    static final Map<String, String> ESTADOS_ACTA = estadosActa();
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    /** Filtros de la lista; valores fuera de lo permitido se ignoran. */
    record Filtro(Integer anio, String tipo, String acta, String orden, String direccion, int pagina) {

        Filtro {
            tipo = tipo != null && List.of("ORDINARIA", "EXTRAORDINARIA").contains(tipo) ? tipo : null;
            acta = acta != null && ESTADOS_ACTA.containsKey(acta) ? acta : null;
            orden = "numero".equals(orden) ? "numero" : "fecha";
            direccion = "asc".equals(direccion) ? "asc" : "desc";
            pagina = Math.max(pagina, 1);
        }
    }

    /** Fila de la lista. */
    public record Fila(long id, int anio, int numero, LocalDate fecha, TipoSesion tipo, int integrantes,
            int asistentes, boolean conActa, boolean aprobada, long acuerdos) {

        public String nombreCorto() {
            return numero + "/" + anio;
        }

        public String fechaTexto() {
            return fecha.format(FECHA);
        }

        public boolean quorum() {
            return Quorum.tiene(integrantes, asistentes);
        }

        public String estadoActa() {
            return aprobada ? "Aprobada" : conActa ? "Pendiente de aprobación" : "Sin acta";
        }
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

    ListadoSesiones(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Pagina buscar(Filtro filtro) {
        Condiciones condiciones = condiciones(filtro);
        long total = condiciones.parametros(jdbc.sql("select count(*) from consejo.sesion s" + condiciones.where()))
                .query(Long.class).single();
        int pagina = (int) Math.min(filtro.pagina(), Math.max(1, (total + POR_PAGINA - 1) / POR_PAGINA));
        List<Fila> filas = consultar(filtro, condiciones, POR_PAGINA, (long) (pagina - 1) * POR_PAGINA);
        return new Pagina(filas, total, pagina);
    }

    /** Todas las filas que cumplen el filtro, para exportar (RN-030). */
    List<Fila> todas(Filtro filtro) {
        return consultar(filtro, condiciones(filtro), Integer.MAX_VALUE, 0);
    }

    /** Años con sesiones, del más reciente al más antiguo, para el filtro. */
    List<Integer> anios() {
        return jdbc.sql("select distinct anio from consejo.sesion order by anio desc").query(Integer.class).list();
    }

    private List<Fila> consultar(Filtro filtro, Condiciones condiciones, int limite, long desde) {
        String direccion = "asc".equals(filtro.direccion()) ? " asc" : " desc";
        String orden = "numero".equals(filtro.orden())
                ? "s.anio" + direccion + ", s.numero" + direccion
                : "s.fecha" + direccion + ", s.numero" + direccion;
        String sql = """
                select s.id, s.anio, s.numero, s.fecha, s.tipo, s.integrantes, s.asistentes,
                       s.acta_documento_id is not null as con_acta, s.aprobada_en_sesion_id is not null as aprobada,
                       (select count(*) from consejo.acuerdo a where a.sesion_id = s.id) as acuerdos
                from consejo.sesion s""" + condiciones.where() + " order by " + orden + " limit :limite offset :desde";
        return condiciones.parametros(jdbc.sql(sql)).param("limite", limite).param("desde", desde)
                .query((rs, n) -> new Fila(rs.getLong("id"), rs.getInt("anio"), rs.getInt("numero"),
                        rs.getObject("fecha", LocalDate.class), TipoSesion.valueOf(rs.getString("tipo")),
                        rs.getInt("integrantes"), rs.getInt("asistentes"), rs.getBoolean("con_acta"),
                        rs.getBoolean("aprobada"), rs.getLong("acuerdos")))
                .list();
    }

    private record Condiciones(String where, Map<String, Object> valores) {

        JdbcClient.StatementSpec parametros(JdbcClient.StatementSpec sentencia) {
            valores.forEach(sentencia::param);
            return sentencia;
        }
    }

    private static Condiciones condiciones(Filtro filtro) {
        List<String> partes = new ArrayList<>();
        Map<String, Object> valores = new LinkedHashMap<>();
        if (filtro.anio() != null) {
            partes.add("s.anio = :anio");
            valores.put("anio", filtro.anio());
        }
        if (filtro.tipo() != null) {
            partes.add("s.tipo = :tipo");
            valores.put("tipo", filtro.tipo());
        }
        if ("SIN_ACTA".equals(filtro.acta())) {
            partes.add("s.acta_documento_id is null");
        } else if ("PENDIENTE".equals(filtro.acta())) {
            partes.add("s.acta_documento_id is not null and s.aprobada_en_sesion_id is null");
        } else if ("APROBADA".equals(filtro.acta())) {
            partes.add("s.aprobada_en_sesion_id is not null");
        }
        return new Condiciones(partes.isEmpty() ? "" : " where " + String.join(" and ", partes), valores);
    }

    private static Map<String, String> estadosActa() {
        Map<String, String> estados = new LinkedHashMap<>();
        estados.put("SIN_ACTA", "Sin acta");
        estados.put("PENDIENTE", "Pendiente de aprobación");
        estados.put("APROBADA", "Aprobada");
        return estados;
    }
}
