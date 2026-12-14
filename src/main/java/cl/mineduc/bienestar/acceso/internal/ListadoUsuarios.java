package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutInvalidoException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * PT-03: lista de usuarios con filtros, orden y paginación en el servidor (skill ux-ui). Usa solo tablas de acceso:
 * el RUT está en acceso.usuario.run (A-5).
 */
@Component
class ListadoUsuarios {

    static final int TAMANO_PAGINA = 20;

    /** Filtros de la lista; los vacíos no filtran. */
    record Filtro(String rut, String texto, Long perfil, String estado, String orden, String direccion, int pagina) {

        Filtro {
            pagina = Math.max(pagina, 1);
            orden = COLUMNAS.containsKey(orden) ? orden : "nombre";
            direccion = "desc".equals(direccion) ? "desc" : "asc";
        }
    }

    record Fila(long id, String rut, String nombre, String login, String perfiles, String estado) {

        public String rutFormateado() {
            return rut == null ? "" : new Rut(rut).formateado();
        }
    }

    record Pagina(List<Fila> filas, long total, int pagina, int paginas) {

        public int desde() {
            return total == 0 ? 0 : (pagina - 1) * TAMANO_PAGINA + 1;
        }

        public int hasta() {
            return (int) Math.min((long) pagina * TAMANO_PAGINA, total);
        }
    }

    private static final Map<String, String> COLUMNAS = Map.of("rut", "u.run", "nombre", "u.nombre",
            "usuario", "u.login");

    private static final Map<String, String> ESTADOS = Map.of(
            "Inactivo", "u.activo = false",
            "Por aprobar", "u.activo and u.aprobado_en is null",
            "Bloqueado", "u.activo and u.aprobado_en is not null and u.bloqueado_hasta > now()",
            "Activo", "u.activo and u.aprobado_en is not null and (u.bloqueado_hasta is null or u.bloqueado_hasta <= now())");

    private final JdbcClient jdbc;

    ListadoUsuarios(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Pagina buscar(Filtro filtro) {
        Map<String, Object> parametros = new LinkedHashMap<>();
        String condiciones = condiciones(filtro, parametros);
        long total = consulta("select count(*) from acceso.usuario u where " + condiciones, parametros)
                .query(Long.class).single();
        int paginas = (int) Math.max(1, (total + TAMANO_PAGINA - 1) / TAMANO_PAGINA);
        int pagina = Math.min(filtro.pagina(), paginas);
        parametros.put("limite", TAMANO_PAGINA);
        parametros.put("desde", (pagina - 1) * TAMANO_PAGINA);
        List<Fila> filas = consulta("""
                select u.id, u.run, u.nombre, u.login, u.activo, u.aprobado_en, u.bloqueado_hasta,
                       coalesce((select string_agg(p.nombre, ', ' order by p.nombre)
                                 from acceso.usuario_perfil up join acceso.perfil p on p.id = up.perfil_id
                                 where up.usuario_id = u.id), '') as perfiles
                from acceso.usuario u
                where %s
                order by %s %s, u.id
                limit :limite offset :desde
                """.formatted(condiciones, COLUMNAS.get(filtro.orden()), filtro.direccion()), parametros)
                .query(this::fila).list();
        return new Pagina(filas, total, pagina, paginas);
    }

    /** Todas las filas que cumplen el filtro, para exportar (sin paginar). */
    @Transactional(readOnly = true)
    public List<Fila> todas(Filtro filtro) {
        Map<String, Object> parametros = new LinkedHashMap<>();
        String condiciones = condiciones(filtro, parametros);
        return consulta("""
                select u.id, u.run, u.nombre, u.login, u.activo, u.aprobado_en, u.bloqueado_hasta,
                       coalesce((select string_agg(p.nombre, ', ' order by p.nombre)
                                 from acceso.usuario_perfil up join acceso.perfil p on p.id = up.perfil_id
                                 where up.usuario_id = u.id), '') as perfiles
                from acceso.usuario u
                where %s
                order by %s %s, u.id
                """.formatted(condiciones, COLUMNAS.get(filtro.orden()), filtro.direccion()), parametros)
                .query(this::fila).list();
    }

    private static String condiciones(Filtro filtro, Map<String, Object> parametros) {
        StringBuilder where = new StringBuilder("u.eliminado_en is null");
        if (filtro.rut() != null && !filtro.rut().isBlank()) {
            String rut;
            try {
                rut = Rut.de(filtro.rut()).valor();
            } catch (RutInvalidoException e) {
                rut = filtro.rut().strip();
            }
            where.append(" and u.run = :rut");
            parametros.put("rut", rut);
        }
        if (filtro.texto() != null && !filtro.texto().isBlank()) {
            where.append(" and (lower(u.nombre) like :texto or lower(u.login) like :texto)");
            parametros.put("texto", "%" + filtro.texto().strip().toLowerCase().replace("%", "\\%").replace("_", "\\_") + "%");
        }
        if (filtro.perfil() != null) {
            where.append(" and exists (select 1 from acceso.usuario_perfil up where up.usuario_id = u.id"
                    + " and up.perfil_id = :perfil)");
            parametros.put("perfil", filtro.perfil());
        }
        if (filtro.estado() != null && ESTADOS.containsKey(filtro.estado())) {
            where.append(" and ").append(ESTADOS.get(filtro.estado()));
        }
        return where.toString();
    }

    private JdbcClient.StatementSpec consulta(String sql, Map<String, Object> parametros) {
        JdbcClient.StatementSpec consulta = jdbc.sql(sql);
        parametros.forEach(consulta::param);
        return consulta;
    }

    private Fila fila(ResultSet fila, int numero) throws SQLException {
        OffsetDateTime bloqueado = fila.getObject("bloqueado_hasta", OffsetDateTime.class);
        String estado;
        if (!fila.getBoolean("activo")) {
            estado = "Inactivo";
        } else if (fila.getObject("aprobado_en") == null) {
            estado = "Por aprobar";
        } else if (bloqueado != null && bloqueado.isAfter(OffsetDateTime.now())) {
            estado = "Bloqueado";
        } else {
            estado = "Activo";
        }
        return new Fila(fila.getLong("id"), fila.getString("run"), fila.getString("nombre"), fila.getString("login"),
                fila.getString("perfiles"), estado);
    }

    static List<String> estados() {
        return List.of("Activo", "Por aprobar", "Bloqueado", "Inactivo");
    }
}
