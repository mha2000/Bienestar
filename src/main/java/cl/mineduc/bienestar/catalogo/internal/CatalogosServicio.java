package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.RegionDeUnidadesModificada;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.catalogo.internal.Campo.Tipo;
import cl.mineduc.bienestar.catalogo.internal.DefinicionCatalogo.Unico;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio genérico de los catálogos simples (RF-CAT-001, D-P6-3, D-P6-4). El SQL se arma solo con los nombres de
 * tabla y columna de {@link DefinicionCatalogo}; los valores van siempre como parámetros. Nada se elimina: se
 * desactiva (RN-032). Cada cambio queda auditado con la tabla como entidad.
 */
@Service
class CatalogosServicio implements Catalogos {

    static final String MODULO = "catalogo";

    /** Valor guardado, para la ficha. */
    record Registro(long id, Map<String, Object> valores, boolean activo, int version) {
    }

    private final JdbcClient jdbc;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;
    private final ApplicationEventPublisher eventos;

    CatalogosServicio(JdbcClient jdbc, Auditoria auditoria, ObjectProvider<UsuarioActual> usuarioActual,
            ApplicationEventPublisher eventos) {
        this.eventos = eventos;
        this.jdbc = jdbc;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ValorCatalogo> vigentes(Catalogo catalogo) {
        DefinicionCatalogo d = DefinicionCatalogo.de(catalogo);
        return jdbc.sql(seleccionValor(d) + " where t.activo order by 3, 1").query((rs, n) -> valor(rs)).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ValorCatalogo> buscar(Catalogo catalogo, long id) {
        DefinicionCatalogo d = DefinicionCatalogo.de(catalogo);
        return jdbc.sql(seleccionValor(d) + " where t.id = :id").param("id", id).query((rs, n) -> valor(rs))
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> regionDeUnidad(long unidadId) {
        return jdbc.sql("select p.region_id from catalogo.unidad u join catalogo.comuna c on c.id = u.comuna_id "
                        + "join catalogo.provincia p on p.id = c.provincia_id where u.id = :id")
                .param("id", unidadId).query(Long.class).optional();
    }

    /** Avisa a quienes guardan la región de una unidad si el cambio pudo moverla (D-E2-3). */
    private void avisarCambioDeRegion(Catalogo catalogo, long id, Map<String, Object> antes,
            Map<String, Object> despues) {
        String columna;
        String unidades;
        switch (catalogo) {
            case UNIDAD -> {
                columna = "comuna_id";
                unidades = "select id from catalogo.unidad where id = :id";
            }
            case COMUNA -> {
                columna = "provincia_id";
                unidades = "select id from catalogo.unidad where comuna_id = :id";
            }
            case PROVINCIA -> {
                columna = "region_id";
                unidades = "select u.id from catalogo.unidad u join catalogo.comuna c on c.id = u.comuna_id "
                        + "where c.provincia_id = :id";
            }
            default -> {
                return;
            }
        }
        if (!Objects.equals(normalizar(antes).get(columna), normalizar(despues).get(columna))) {
            List<Long> afectadas = jdbc.sql(unidades).param("id", id).query(Long.class).list();
            if (!afectadas.isEmpty()) {
                eventos.publishEvent(new RegionDeUnidadesModificada(afectadas));
            }
        }
    }

    /** Valores activos cuyo padre es el indicado, por ejemplo las provincias de una región. */
    @Transactional(readOnly = true)
    public List<ValorCatalogo> vigentesDe(Catalogo catalogo, long padreId) {
        DefinicionCatalogo d = DefinicionCatalogo.de(catalogo);
        Campo padre = d.padre().orElseThrow(() -> new IllegalArgumentException(catalogo + " no tiene padre"));
        return jdbc.sql(seleccionValor(d) + " where t.activo and t." + padre.columna() + " = :padre order by 3, 1")
                .param("padre", padreId).query((rs, n) -> valor(rs)).list();
    }

    @Transactional(readOnly = true)
    public Registro leer(Catalogo catalogo, long id) {
        DefinicionCatalogo d = DefinicionCatalogo.de(catalogo);
        Map<String, Object> fila = jdbc.sql("select * from catalogo." + d.tabla() + " where id = :id")
                .param("id", id).query().listOfRows().stream().findFirst()
                .orElseThrow(() -> new NoSuchElementException("No existe el valor " + id + " de " + d.tabla()));
        Map<String, Object> valores = new LinkedHashMap<>();
        d.campos().forEach(c -> valores.put(c.columna(), fila.get(c.columna())));
        return new Registro(id, valores, (Boolean) fila.get("activo"), ((Number) fila.get("version")).intValue());
    }

    /** Beneficio de un nemónico, para su ficha (RF-CAT-002). */
    record BeneficioDeNemonico(long id, String nombre, String tipo, boolean catastrofe, int carenciaMeses,
            boolean activo) {
    }

    /** Los beneficios que agrupa un nemónico, activos e inactivos, por nombre (RF-CAT-002). */
    @Transactional(readOnly = true)
    public List<BeneficioDeNemonico> beneficiosDe(long nemonicoId) {
        return jdbc.sql("select id, nombre, tipo, es_catastrofe, carencia_meses, activo from catalogo.beneficio "
                        + "where nemonico_id = :nemonico order by activo desc, lower(nombre), id")
                .param("nemonico", nemonicoId)
                .query((rs, n) -> new BeneficioDeNemonico(rs.getLong("id"), rs.getString("nombre"),
                        DefinicionCatalogo.TIPOS_BENEFICIO.getOrDefault(rs.getString("tipo"), rs.getString("tipo")),
                        rs.getBoolean("es_catastrofe"), rs.getInt("carencia_meses"), rs.getBoolean("activo")))
                .list();
    }

    @Transactional
    public long crear(Catalogo catalogo, Map<String, String> entrada) {
        DefinicionCatalogo d = DefinicionCatalogo.de(catalogo);
        Map<String, Object> valores = validar(d, entrada, null);
        String columnas = String.join(", ", valores.keySet());
        String parametros = valores.keySet().stream().map(c -> ":" + c).collect(Collectors.joining(", "));
        JdbcClient.StatementSpec sentencia = jdbc.sql("insert into catalogo." + d.tabla() + " (" + columnas
                + ", creado_en, creado_por) values (" + parametros + ", :ahora, :usuario) returning id");
        valores.forEach(sentencia::param);
        long id = sentencia.param("ahora", ahora()).param("usuario", usuario()).query(Long.class).single();
        Map<String, Object> despues = new LinkedHashMap<>(valores);
        despues.put("activo", true);
        auditoria.registrar(NuevoEvento.creacion(MODULO, d.tabla(), id, despues));
        return id;
    }

    @Transactional
    public void actualizar(Catalogo catalogo, long id, Map<String, String> entrada) {
        DefinicionCatalogo d = DefinicionCatalogo.de(catalogo);
        Registro actual = leer(catalogo, id);
        Map<String, Object> valores = validar(d, entrada, actual);
        String asignaciones = valores.keySet().stream().map(c -> c + " = :" + c).collect(Collectors.joining(", "));
        JdbcClient.StatementSpec sentencia = jdbc.sql("update catalogo." + d.tabla() + " set " + asignaciones
                + ", actualizado_en = :ahora, actualizado_por = :usuario, version = version + 1 where id = :id");
        valores.forEach(sentencia::param);
        sentencia.param("ahora", ahora()).param("usuario", usuario()).param("id", id).update();
        if (!normalizar(actual.valores()).equals(normalizar(valores))) {
            auditoria.registrar(new NuevoEvento(MODULO, d.tabla(), id, "MODIFICAR", actual.valores(), valores));
            avisarCambioDeRegion(catalogo, id, actual.valores(), valores);
        }
    }

    /** RN-032: desactivar en lugar de eliminar. S-4: no si otro valor activo depende de este. */
    @Transactional
    public void desactivar(Catalogo catalogo, long id) {
        DefinicionCatalogo d = DefinicionCatalogo.de(catalogo);
        Registro actual = leer(catalogo, id);
        if (!actual.activo()) {
            throw new CatalogoInvalidoException("general", "El valor ya está inactivo");
        }
        for (DefinicionCatalogo otra : DefinicionCatalogo.todas()) {
            for (Campo campo : otra.campos()) {
                if (campo.tipo() == Tipo.REFERENCIA && campo.referencia() == catalogo && Boolean.TRUE.equals(
                        jdbc.sql("select exists (select 1 from catalogo." + otra.tabla() + " where activo and "
                                + campo.columna() + " = :id)").param("id", id).query(Boolean.class).single())) {
                    throw new CatalogoInvalidoException("general", "Primero desactive los valores que dependen de este");
                }
            }
        }
        cambiarActivo(d, id, false, "DESACTIVAR");
    }

    /** Reactiva un valor, si los valores de los que depende están activos. */
    @Transactional
    public void reactivar(Catalogo catalogo, long id) {
        DefinicionCatalogo d = DefinicionCatalogo.de(catalogo);
        Registro actual = leer(catalogo, id);
        if (actual.activo()) {
            throw new CatalogoInvalidoException("general", "El valor ya está activo");
        }
        for (Campo campo : d.campos()) {
            Object referido = actual.valores().get(campo.columna());
            if (campo.tipo() == Tipo.REFERENCIA && referido != null
                    && !buscar(campo.referencia(), ((Number) referido).longValue()).map(ValorCatalogo::activo)
                            .orElse(false)) {
                throw new CatalogoInvalidoException("general", "Primero reactive " + campo.conArticulo());
            }
        }
        cambiarActivo(d, id, true, "REACTIVAR");
    }

    private void cambiarActivo(DefinicionCatalogo d, long id, boolean activo, String accion) {
        jdbc.sql("update catalogo." + d.tabla() + " set activo = :activo, actualizado_en = :ahora, "
                        + "actualizado_por = :usuario, version = version + 1 where id = :id")
                .param("activo", activo).param("ahora", ahora()).param("usuario", usuario()).param("id", id).update();
        auditoria.registrar(new NuevoEvento(MODULO, d.tabla(), id, accion, Map.of("activo", !activo),
                Map.of("activo", activo)));
    }

    /** Valida y convierte lo que llega del formulario; devuelve los valores por columna, en orden. */
    private Map<String, Object> validar(DefinicionCatalogo d, Map<String, String> entrada, Registro actual) {
        Map<String, Object> valores = new LinkedHashMap<>();
        for (Campo campo : d.campos()) {
            String texto = entrada.get(campo.columna());
            texto = texto == null || texto.isBlank() ? null : texto.strip();
            if (campo.tipo() == Tipo.SINO) {
                valores.put(campo.columna(), texto != null && !"false".equals(texto));
                continue;
            }
            if (texto == null) {
                if (campo.obligatorio()) {
                    throw new CatalogoInvalidoException(campo.columna(), campo.mensajeObligatorio());
                }
                valores.put(campo.columna(), null);
                continue;
            }
            valores.put(campo.columna(), switch (campo.tipo()) {
                case TEXTO -> {
                    if (texto.length() > campo.largo()) {
                        throw new CatalogoInvalidoException(campo.columna(), campo.mensajeLargo());
                    }
                    yield campo.mayusculas() ? texto.toUpperCase(Locale.ROOT) : texto;
                }
                case ENTERO -> entero(campo, texto);
                case SINO -> throw new IllegalStateException("SINO se resuelve antes");
                case OPCION -> {
                    if (!campo.opciones().containsKey(texto)) {
                        throw new CatalogoInvalidoException(campo.columna(), campo.mensajeObligatorio());
                    }
                    yield texto;
                }
                case REFERENCIA -> referencia(campo, texto, actual);
            });
        }
        if (d.catalogo() == Catalogo.BENEFICIO && valores.get("carencia_meses") == null) {
            valores.put("carencia_meses", carenciaPorOmision(valores));
        }
        for (Unico unico : d.unicos()) {
            if (repetido(d, unico, valores, actual == null ? null : actual.id())) {
                throw new CatalogoInvalidoException(unico.campo(), unico.mensaje());
            }
        }
        return valores;
    }

    private static Integer entero(Campo campo, String texto) {
        try {
            int numero = Integer.parseInt(texto);
            if (numero >= 0 && numero <= campo.largo()) {
                return numero;
            }
        } catch (NumberFormatException e) {
            // se informa abajo
        }
        throw new CatalogoInvalidoException(campo.columna(), campo.mensajeEntero());
    }

    /**
     * RN-004: los beneficios médicos y de catástrofe se entregan desde el mes siguiente a la afiliación (carencia de
     * 1 mes); los demás, tras 6 meses. Es la carencia que se propone si no se indica otra.
     */
    static int carenciaPorOmision(Map<String, Object> valores) {
        boolean medico = "MEDICO".equals(valores.get("tipo"));
        boolean catastrofe = Boolean.TRUE.equals(valores.get("es_catastrofe"));
        return medico || catastrofe ? 1 : 6;
    }

    /** La referencia debe existir y estar activa, salvo que sea la que el valor ya tenía (D-P6-3). */
    private Long referencia(Campo campo, String texto, Registro actual) {
        long id;
        try {
            id = Long.parseLong(texto);
        } catch (NumberFormatException e) {
            throw new CatalogoInvalidoException(campo.columna(), campo.mensajeObligatorio());
        }
        ValorCatalogo referido = buscar(campo.referencia(), id)
                .orElseThrow(() -> new CatalogoInvalidoException(campo.columna(), campo.mensajeObligatorio()));
        Object anterior = actual == null ? null : actual.valores().get(campo.columna());
        boolean mismo = anterior instanceof Number n && n.longValue() == id;
        if (!referido.activo() && !mismo) {
            throw new CatalogoInvalidoException(campo.columna(), campo.mensajeInactivo());
        }
        return id;
    }

    /** Los textos se comparan sin distinguir mayúsculas; las referencias y opciones, exactos. */
    private boolean repetido(DefinicionCatalogo d, Unico unico, Map<String, Object> valores, Long id) {
        List<String> condiciones = new ArrayList<>();
        for (String columna : unico.columnas()) {
            boolean esTexto = d.campo(columna).map(c -> c.tipo() == Tipo.TEXTO).orElse(false);
            condiciones.add(esTexto ? "lower(" + columna + ") = lower(:" + columna + ")" : columna + " = :" + columna);
        }
        if (unico.columnas().stream().anyMatch(c -> valores.get(c) == null)) {
            return false;
        }
        JdbcClient.StatementSpec sentencia = jdbc.sql("select exists (select 1 from catalogo." + d.tabla()
                + " where " + String.join(" and ", condiciones) + " and id <> :id)");
        unico.columnas().forEach(c -> sentencia.param(c, valores.get(c)));
        return Boolean.TRUE.equals(sentencia.param("id", id == null ? -1L : id).query(Boolean.class).single());
    }

    private static Map<String, Object> normalizar(Map<String, Object> valores) {
        Map<String, Object> normal = new LinkedHashMap<>();
        valores.forEach((k, v) -> normal.put(k, v instanceof Number n ? (Object) n.longValue() : v));
        return normal;
    }

    private static String seleccionValor(DefinicionCatalogo d) {
        return "select t.id, " + (d.columnaCodigo() == null ? "null" : "t." + d.columnaCodigo()) + " as codigo, "
                + d.expresionNombre() + " as nombre, t.activo from catalogo." + d.tabla() + " t";
    }

    private static ValorCatalogo valor(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new ValorCatalogo(rs.getLong("id"), rs.getString("codigo"), rs.getString("nombre"),
                rs.getBoolean("activo"));
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    /** El driver de PostgreSQL recibe la fecha y hora como OffsetDateTime, no como Instant. */
    static OffsetDateTime ahora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
