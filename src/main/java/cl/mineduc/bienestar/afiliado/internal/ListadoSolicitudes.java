package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.Solicitud.Estado;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.documento.Documentos;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutInvalidoException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lista de solicitudes de incorporación, con filtro por estado y búsqueda por RUT o nombre (E2-P2.3). */
@Service
class ListadoSolicitudes {

    static final int POR_PAGINA = 20;
    private static final String SIN_TILDES = "lower(translate(%s, 'ÁÉÍÓÚÜÑáéíóúüñ', 'AEIOUUNaeiouun'))";
    private static final String CONDICION = " where (cast(:estado as varchar) is null or estado = :estado)"
            + " and (cast(:texto as varchar) is null or rut = :rut or "
            + SIN_TILDES.formatted("concat_ws(' ', nombres, apellido_paterno, apellido_materno)")
            + " like " + SIN_TILDES.formatted("cast(:texto as varchar)") + ")";

    /** Fila de la grilla. Pública porque la usa la plantilla. */
    public record Fila(long id, String folio, String recibida, String rut, String nombre, String estado,
            String adjuntos) {
    }

    /** Página de resultados. Pública porque la usa la plantilla. */
    public record Resultado(List<Fila> filas, long total, int pagina) {

        public int paginas() {
            return (int) ((total + POR_PAGINA - 1) / POR_PAGINA);
        }

        public long desde() {
            return total == 0 ? 0 : (long) (pagina - 1) * POR_PAGINA + 1;
        }

        public long hasta() {
            return Math.min(total, (long) pagina * POR_PAGINA);
        }
    }

    private final JdbcClient jdbc;
    private final Documentos documentos;
    private final AlcanceActual alcances;

    ListadoSolicitudes(JdbcClient jdbc, Documentos documentos, AlcanceActual alcances) {
        this.jdbc = jdbc;
        this.documentos = documentos;
        this.alcances = alcances;
    }

    /**
     * @param estado nulo para todos
     * @param texto  RUT o parte del nombre; nulo o en blanco para no filtrar
     * @throws NoSuchElementException si el usuario no puede ver solicitudes (S-5)
     */
    @Transactional(readOnly = true)
    public Resultado buscar(Estado estado, String texto, int pagina) {
        if (!alcances.de(AfiliadosServicio.MODULO_MATRIZ, "V").esTotal()) {
            throw new NoSuchElementException("Sin acceso a las solicitudes de incorporación");
        }
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("estado", estado == null ? null : estado.name());
        boolean sinTexto = texto == null || texto.isBlank();
        parametros.put("texto", sinTexto ? null : "%" + escapar(texto.strip()) + "%");
        parametros.put("rut", sinTexto ? null : rut(texto));
        long total = jdbc.sql("select count(*) from afiliado.solicitud_incorporacion" + CONDICION)
                .params(parametros).query(Long.class).single();
        int paginas = (int) Math.max(1, (total + POR_PAGINA - 1) / POR_PAGINA);
        int actual = Math.min(Math.max(1, pagina), paginas);
        parametros.put("limite", POR_PAGINA);
        parametros.put("salto", (actual - 1) * POR_PAGINA);
        List<Fila> filas = jdbc.sql("select id, folio_anio, folio, fecha_recepcion, rut, nombres, apellido_paterno, "
                        + "apellido_materno, estado from afiliado.solicitud_incorporacion" + CONDICION
                        + " order by folio_anio desc, folio desc limit :limite offset :salto")
                .params(parametros)
                .query((rs, n) -> {
                    long id = rs.getLong("id");
                    String materno = rs.getString("apellido_materno");
                    String apellidos = rs.getString("apellido_paterno") + (materno == null ? "" : " " + materno);
                    return new Fila(id, rs.getInt("folio_anio") + "-" + rs.getInt("folio"),
                            rs.getObject("fecha_recepcion", LocalDate.class)
                                    .format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
                            new Rut(rs.getString("rut")).formateado(), apellidos + ", " + rs.getString("nombres"),
                            Estado.valueOf(rs.getString("estado")).nombre(), adjuntos(id));
                }).list();
        return new Resultado(filas, total, actual);
    }

    private String adjuntos(long id) {
        Set<String> obligatorios = Arrays.stream(Adjunto.values()).filter(Adjunto::obligatorio).map(Adjunto::name)
                .collect(Collectors.toSet());
        long presentes = documentos.listarPorEntidad(Adjunto.ENTIDAD, id).stream()
                .filter(d -> obligatorios.contains(d.tipo())).count();
        return presentes + " de " + obligatorios.size();
    }

    private static String rut(String texto) {
        try {
            return Rut.de(texto).valor();
        } catch (RutInvalidoException e) {
            return null;
        }
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
