package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Folios;
import cl.mineduc.bienestar.catalogo.ProcesoAnualNoAbiertoException;
import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import cl.mineduc.bienestar.catalogo.ProcesosAnuales;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Proceso anual y folios (RF-CAT-004, RN-011, PA-18). Abrir un año crea una fila de folios en 0 por cada proceso;
 * los años anteriores no se tocan. Puede haber dos años abiertos a la vez y abrir o cerrar exige M (S-4).
 */
@Service
class ProcesosAnualesServicio implements ProcesosAnuales, Folios {

    static final String ENTIDAD = "proceso_anual";

    /** Año de la lista, con sus fechas, la cantidad de reglas y los folios emitidos. Público por la plantilla. */
    public record Proceso(int anio, LocalDate abiertoEn, LocalDate cerradoEn, long reglas, long folios) {

        public boolean abierto() {
            return abiertoEn != null && cerradoEn == null;
        }

        public String estado() {
            return cerradoEn != null ? "Cerrado" : abiertoEn != null ? "Abierto" : "Sin abrir";
        }
    }

    private final JdbcClient jdbc;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    ProcesosAnualesServicio(JdbcClient jdbc, Auditoria auditoria, ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean abierto(int anio) {
        return buscar(anio).map(Proceso::abierto).orElse(false);
    }

    /**
     * Incrementa el contador con un solo {@code update ... returning}: la fila queda bloqueada hasta el fin de la
     * transacción de quien pide el folio, y otra transacción espera y recibe el número siguiente.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int siguiente(ProcesoFolio proceso, int anio) {
        return jdbc.sql("update catalogo.folio_secuencia f set ultimo = f.ultimo + 1 from catalogo.proceso_anual p "
                        + "where p.anio = f.anio and f.proceso = :proceso and f.anio = :anio "
                        + "and p.abierto_en is not null and p.cerrado_en is null returning f.ultimo")
                .param("proceso", proceso.name()).param("anio", anio).query(Integer.class).optional()
                .orElseThrow(() -> new ProcesoAnualNoAbiertoException(anio));
    }

    /** Los años registrados, el más reciente primero. */
    @Transactional(readOnly = true)
    public List<Proceso> listar() {
        return jdbc.sql("select p.anio, p.abierto_en, p.cerrado_en, "
                        + "(select count(*) from catalogo.beneficio_regla r where r.anio = p.anio) as reglas, "
                        + "(select coalesce(sum(f.ultimo), 0) from catalogo.folio_secuencia f where f.anio = p.anio) "
                        + "as folios from catalogo.proceso_anual p order by p.anio desc")
                .query((rs, n) -> new Proceso(rs.getInt("anio"), rs.getObject("abierto_en", LocalDate.class),
                        rs.getObject("cerrado_en", LocalDate.class), rs.getLong("reglas"), rs.getLong("folios")))
                .list();
    }

    /** Último folio emitido de cada proceso en el año, en el orden del enum. */
    @Transactional(readOnly = true)
    public Map<ProcesoFolio, Integer> folios(int anio) {
        Map<ProcesoFolio, Integer> folios = new LinkedHashMap<>();
        Arrays.stream(ProcesoFolio.values()).forEach(p -> folios.put(p, 0));
        jdbc.sql("select proceso, ultimo from catalogo.folio_secuencia where anio = :anio").param("anio", anio)
                .query((rs, n) -> Map.entry(ProcesoFolio.valueOf(rs.getString("proceso")), rs.getInt("ultimo")))
                .list().forEach(e -> folios.put(e.getKey(), e.getValue()));
        return folios;
    }

    /** El año que se propone abrir: el actual si no existe; si no, el siguiente al último registrado. */
    @Transactional(readOnly = true)
    public int siguienteAnio() {
        int actual = Formatos.hoy().getYear();
        if (buscar(actual).isEmpty()) {
            return actual;
        }
        return jdbc.sql("select max(anio) from catalogo.proceso_anual").query(Integer.class).single() + 1;
    }

    /** RN-011, RF-CAT-004: abre el año y deja los folios de todos los procesos en 0. */
    @Transactional
    public void abrir(Integer anio) {
        validarAnio(anio);
        jdbc.sql("select pg_advisory_xact_lock(hashtext('catalogo.proceso_anual'))").query().singleRow();
        Optional<Proceso> existente = buscar(anio);
        if (existente.isPresent()) {
            throw new CatalogoInvalidoException("anio", existente.get().cerradoEn() != null
                    ? "El proceso anual " + anio + " ya fue cerrado"
                    : "El proceso anual " + anio + " ya está abierto");
        }
        LocalDate hoy = Formatos.hoy();
        long id = jdbc.sql("insert into catalogo.proceso_anual (anio, abierto_en, creado_en, creado_por) "
                        + "values (:anio, :hoy, :ahora, :usuario) returning id")
                .param("anio", anio).param("hoy", hoy).param("ahora", CatalogosServicio.ahora())
                .param("usuario", usuario()).query(Long.class).single();
        for (ProcesoFolio proceso : ProcesoFolio.values()) {
            jdbc.sql("insert into catalogo.folio_secuencia (proceso, anio, ultimo) values (:proceso, :anio, 0)")
                    .param("proceso", proceso.name()).param("anio", anio).update();
        }
        Map<String, Object> despues = new LinkedHashMap<>();
        despues.put("anio", anio);
        despues.put("abierto_en", hoy.toString());
        despues.put("folios", Arrays.stream(ProcesoFolio.values()).map(Enum::name).toList());
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, id, "ABRIR", null, despues));
    }

    /** Cierra un año abierto; sus folios se conservan y ya no se asignan nuevos. */
    @Transactional
    public void cerrar(int anio) {
        Proceso proceso = buscar(anio).filter(Proceso::abierto)
                .orElseThrow(() -> new CatalogoInvalidoException("general",
                        "El proceso anual " + anio + " no está abierto"));
        LocalDate hoy = Formatos.hoy();
        long id = jdbc.sql("update catalogo.proceso_anual set cerrado_en = :hoy, actualizado_en = :ahora, "
                        + "actualizado_por = :usuario, version = version + 1 where anio = :anio returning id")
                .param("hoy", hoy).param("ahora", CatalogosServicio.ahora()).param("usuario", usuario())
                .param("anio", anio).query(Long.class).single();
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, id, "CERRAR",
                Map.of("cerrado_en", "—"), Map.of("cerrado_en", hoy.toString(), "abierto_en",
                        proceso.abiertoEn().toString())));
    }

    private Optional<Proceso> buscar(int anio) {
        return jdbc.sql("select anio, abierto_en, cerrado_en from catalogo.proceso_anual where anio = :anio")
                .param("anio", anio)
                .query((rs, n) -> new Proceso(rs.getInt("anio"), rs.getObject("abierto_en", LocalDate.class),
                        rs.getObject("cerrado_en", LocalDate.class), 0, 0))
                .optional();
    }

    private static void validarAnio(Integer anio) {
        if (anio == null) {
            throw new CatalogoInvalidoException("anio", "Debe ingresar el año");
        }
        if (anio < 2000 || anio > 2100) {
            throw new CatalogoInvalidoException("anio", "Ingrese un año entre 2000 y 2100");
        }
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }
}
