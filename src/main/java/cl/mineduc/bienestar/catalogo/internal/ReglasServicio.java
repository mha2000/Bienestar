package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.ReglaVigente;
import cl.mineduc.bienestar.catalogo.ReglasDeBeneficio;
import cl.mineduc.bienestar.comun.ExportadorTabular;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.AcuerdoRequeridoException;
import cl.mineduc.bienestar.consejo.Acuerdos;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas y topes anuales por beneficio y sistema de salud, con sus códigos contables (RF-CAT-002, RF-CAT-004).
 *
 * <ul>
 * <li>RN-008 y S-2: una regla se modifica solo mientras su vigencia no empieza; una vigente se cambia con una nueva
 * versión, que cierra la anterior el día previo. Lo aplicado no cambia.</li>
 * <li>RN-037 y D-P6B-3: toda regla nueva cita el acuerdo del Consejo que la aprueba.</li>
 * <li>S-6: las vigencias de un beneficio y sistema no se superponen; se valida con la fila del beneficio
 * bloqueada.</li>
 * </ul>
 */
@Service
class ReglasServicio implements ReglasDeBeneficio {

    static final String ENTIDAD = "beneficio_regla";
    static final Map<String, String> SISTEMAS = Map.of("FONASA", "Fonasa", "ISAPRE", "Isapre");
    static final int POR_PAGINA = 20;

    /** Código contable de una regla; uno solo es el predeterminado. */
    public record Cuenta(long codigoContableId, boolean predeterminada) {
    }

    /** Lo que llega del formulario, ya convertido. Al modificar, beneficio y sistema no cambian. */
    record DatosRegla(Long beneficioId, String sistemaSalud, BigDecimal porcentaje, BigDecimal topeBeneficio,
            BigDecimal topeAnual, boolean topePorValorPagado, LocalDate vigenteDesde, LocalDate vigenteHasta,
            Long acuerdoId, List<Cuenta> cuentas) {
    }

    /** Regla guardada, con su beneficio y nemónico. Pública porque la usa la plantilla. */
    public record Regla(long id, long beneficioId, String beneficio, String nemonico, String tipoBeneficio,
            String sistemaSalud, int anio, BigDecimal porcentaje, BigDecimal topeBeneficio, BigDecimal topeAnual,
            boolean topePorValorPagado, LocalDate vigenteDesde, LocalDate vigenteHasta, Long acuerdoId,
            List<Cuenta> cuentas) {

        /** Último día de vigencia: el hasta, o el 31 de diciembre del año. */
        LocalDate fin() {
            return vigenteHasta != null ? vigenteHasta : LocalDate.of(anio, 12, 31);
        }

        /** S-2: todavía no empieza, y se puede modificar. */
        boolean futura(LocalDate hoy) {
            return vigenteDesde.isAfter(hoy);
        }

        Regla conCuentas(List<Cuenta> otras) {
            return new Regla(id, beneficioId, beneficio, nemonico, tipoBeneficio, sistemaSalud, anio, porcentaje,
                    topeBeneficio, topeAnual, topePorValorPagado, vigenteDesde, vigenteHasta, acuerdoId, otras);
        }
    }

    /** Filtros de la grilla; un sistema fuera de lo permitido se ignora. NINGUNO es «sin sistema». */
    public record Filtro(Integer anio, Long nemonicoId, String sistema, LocalDate vigentesAl, int pagina) {

        public Filtro {
            sistema = sistema != null && (SISTEMAS.containsKey(sistema) || "NINGUNO".equals(sistema)) ? sistema
                    : null;
            pagina = Math.max(pagina, 1);
        }
    }

    /** Fila de la grilla y de la exportación. */
    public record Fila(long id, String nemonico, String beneficio, String sistemaSalud, BigDecimal porcentaje,
            BigDecimal topeBeneficio, BigDecimal topeAnual, boolean topePorValorPagado, LocalDate vigenteDesde,
            LocalDate vigenteHasta, Long acuerdoId, String codigoContable) {
    }

    /** Página de la grilla. */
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

    /** Resultado de copiar las reglas de un año a otro (S-3). */
    record Copia(int copiadas, int omitidas) {
    }

    /** Beneficio para la lista de selección: «Consulta médica (CMEDI)». */
    record OpcionBeneficio(long id, String etiqueta, boolean activo) {
    }

    private static final String DESDE_GRILLA = " from catalogo.beneficio_regla r "
            + "join catalogo.beneficio b on b.id = r.beneficio_id join catalogo.nemonico n on n.id = b.nemonico_id";

    private static final String CODIGO_PREDETERMINADO = "(select c.codigo from catalogo.beneficio_regla_cuenta rc "
            + "join catalogo.codigo_contable c on c.id = rc.codigo_contable_id "
            + "where rc.beneficio_regla_id = r.id and rc.predeterminada)";

    private static final String FIN_VIGENCIA = "coalesce(r.vigente_hasta, make_date(r.anio, 12, 31))";

    private final JdbcClient jdbc;
    private final Auditoria auditoria;
    private final Acuerdos acuerdos;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    ReglasServicio(JdbcClient jdbc, Auditoria auditoria, Acuerdos acuerdos,
            ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.auditoria = auditoria;
        this.acuerdos = acuerdos;
        this.usuarioActual = usuarioActual;
    }

    // ------------------------------------------------------------------ interfaz pública

    @Override
    @Transactional(readOnly = true)
    public Optional<ReglaVigente> vigente(long beneficioId, String sistemaSalud, LocalDate fecha) {
        return jdbc.sql("select r.*, " + CODIGO_PREDETERMINADO + " as codigo_contable from catalogo.beneficio_regla r "
                        + "where r.beneficio_id = :beneficio and r.sistema_salud is not distinct from :sistema "
                        + "and r.vigente_desde <= :fecha and " + FIN_VIGENCIA + " >= :fecha")
                .param("beneficio", beneficioId).param("sistema", sistemaSalud).param("fecha", fecha)
                .query((rs, n) -> new ReglaVigente(rs.getLong("id"), rs.getLong("beneficio_id"),
                        rs.getString("sistema_salud"), rs.getInt("anio"), rs.getBigDecimal("porcentaje"),
                        rs.getBigDecimal("tope_beneficio"), rs.getBigDecimal("tope_anual"),
                        rs.getBoolean("tope_por_valor_pagado"), rs.getObject("vigente_desde", LocalDate.class),
                        rs.getObject("vigente_hasta", LocalDate.class), rs.getObject("acuerdo_id", Long.class),
                        rs.getString("codigo_contable")))
                .optional();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean solicitable(long beneficioId, String sistemaSalud, LocalDate fecha) {
        boolean activo = jdbc.sql("select activo from catalogo.beneficio where id = :id").param("id", beneficioId)
                .query(Boolean.class).optional().orElse(false);
        return activo && vigente(beneficioId, sistemaSalud, fecha).map(r -> r.codigoContable() != null).orElse(false);
    }

    // ------------------------------------------------------------------ consulta

    @Transactional(readOnly = true)
    public Regla leer(long id) {
        Regla regla = jdbc.sql("select r.*, b.nombre as beneficio, b.tipo, n.codigo as nemonico" + DESDE_GRILLA
                        + " where r.id = :id")
                .param("id", id).query((rs, n) -> regla(rs)).optional()
                .orElseThrow(() -> new NoSuchElementException("No existe la regla " + id));
        return regla.conCuentas(cuentas(id));
    }

    @Transactional(readOnly = true)
    public Pagina buscar(Filtro filtro) {
        Condiciones condiciones = condiciones(filtro);
        long total = condiciones.aplicar(jdbc.sql("select count(*)" + DESDE_GRILLA + condiciones.where()))
                .query(Long.class).single();
        int pagina = (int) Math.min(filtro.pagina(), Math.max(1, (total + POR_PAGINA - 1) / POR_PAGINA));
        return new Pagina(consultar(condiciones, POR_PAGINA, (long) (pagina - 1) * POR_PAGINA), total, pagina);
    }

    /** RN-030: exporta la grilla filtrada, con auditoría. */
    @Transactional
    public ExportadorTabular.Archivo exportar(Filtro filtro, String formato) {
        Map<Long, String> referencias = new LinkedHashMap<>();
        List<List<String>> filas = new ArrayList<>();
        for (Fila f : consultar(condiciones(filtro), Integer.MAX_VALUE, 0)) {
            String acuerdo = f.acuerdoId() == null ? "" : referencias.computeIfAbsent(f.acuerdoId(),
                    id -> acuerdos.buscar(id).map(Acuerdo::referencia).orElse(""));
            filas.add(List.of(f.nemonico(), f.beneficio(), sistema(f.sistemaSalud()), Formatos.numero(f.porcentaje()),
                    monto(f.topeBeneficio()), monto(f.topeAnual()), f.topePorValorPagado() ? "Sí" : "No",
                    Formatos.fecha(f.vigenteDesde()), Formatos.fecha(f.vigenteHasta()), acuerdo,
                    f.codigoContable() == null ? "" : f.codigoContable()));
        }
        ExportadorTabular.Formato elegido = ExportadorTabular.Formato.de(formato);
        ExportadorTabular.Archivo archivo = ExportadorTabular.exportar("catalogo-reglas", "Reglas y topes",
                List.of("Nemónico", "Beneficio", "Sistema", "Porcentaje", "Tope por beneficio", "Tope anual",
                        "Tope sobre el valor pagado", "Vigente desde", "Vigente hasta", "Acuerdo", "Código contable"),
                filas, elegido);
        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("anio", filtro.anio());
        filtros.put("nemonico", filtro.nemonicoId());
        filtros.put("sistema", filtro.sistema());
        filtros.put("vigentesAl", filtro.vigentesAl() == null ? null : filtro.vigentesAl().toString());
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("formato", elegido.extension());
        detalle.put("filas", filas.size());
        detalle.put("filtros", filtros);
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, null, "EXPORTAR", null, detalle));
        return archivo;
    }

    /** Beneficios para elegir: los activos, y el indicado aunque esté inactivo. */
    @Transactional(readOnly = true)
    public List<OpcionBeneficio> opcionesBeneficio(Long incluir) {
        return jdbc.sql("select b.id, b.nombre || ' (' || n.codigo || ')' as etiqueta, b.activo "
                        + "from catalogo.beneficio b join catalogo.nemonico n on n.id = b.nemonico_id "
                        + "where b.activo or b.id = :incluir order by n.codigo, lower(b.nombre)")
                .param("incluir", incluir == null ? -1L : incluir)
                .query((rs, n) -> new OpcionBeneficio(rs.getLong("id"), rs.getString("etiqueta"),
                        rs.getBoolean("activo")))
                .list();
    }

    /** Reglas vigentes en la fecha de los beneficios de un nemónico, para su ficha (RF-CAT-002). */
    @Transactional(readOnly = true)
    public List<ReglaVigente> vigentesDelNemonico(long nemonicoId, LocalDate fecha) {
        List<Long> beneficios = jdbc.sql("select id from catalogo.beneficio where nemonico_id = :n order by id")
                .param("n", nemonicoId).query(Long.class).list();
        List<ReglaVigente> reglas = new ArrayList<>();
        for (long beneficio : beneficios) {
            for (String sistema : new String[] {"FONASA", "ISAPRE", null}) {
                vigente(beneficio, sistema, fecha).ifPresent(reglas::add);
            }
        }
        return reglas;
    }

    // ------------------------------------------------------------------ cambios

    @Transactional
    public long crear(DatosRegla datos) {
        if (datos.beneficioId() == null) {
            throw new CatalogoInvalidoException("beneficio_id", "Debe elegir el beneficio");
        }
        String tipo = bloquearBeneficio(datos.beneficioId(), true);
        validar(datos, datos.beneficioId(), datos.sistemaSalud(), tipo, null, List.of());
        long id = insertar(datos.beneficioId(), datos.sistemaSalud(), datos);
        auditoria.registrar(NuevoEvento.creacion(CatalogosServicio.MODULO, ENTIDAD, id, valores(leer(id))));
        return id;
    }

    /** S-2: solo una regla cuya vigencia aún no empieza. Beneficio y sistema no cambian. */
    @Transactional
    public void modificar(long id, DatosRegla datos) {
        Regla actual = leer(id);
        if (!actual.futura(Formatos.hoy())) {
            throw new CatalogoInvalidoException("general", "Esta regla ya está vigente: use Nueva versión");
        }
        String tipo = bloquearBeneficio(actual.beneficioId(), false);
        validar(datos, actual.beneficioId(), actual.sistemaSalud(), tipo, id, actual.cuentas());
        jdbc.sql("update catalogo.beneficio_regla set anio = :anio, porcentaje = :porcentaje, "
                        + "tope_beneficio = :tope, tope_anual = :anual, tope_por_valor_pagado = :pagado, "
                        + "vigente_desde = :desde, vigente_hasta = :hasta, acuerdo_id = :acuerdo, "
                        + "actualizado_en = :ahora, actualizado_por = :usuario, version = version + 1 where id = :id")
                .param("anio", datos.vigenteDesde().getYear()).param("porcentaje", datos.porcentaje())
                .param("tope", datos.topeBeneficio()).param("anual", datos.topeAnual())
                .param("pagado", datos.topePorValorPagado()).param("desde", datos.vigenteDesde())
                .param("hasta", datos.vigenteHasta()).param("acuerdo", datos.acuerdoId())
                .param("ahora", CatalogosServicio.ahora()).param("usuario", usuario()).param("id", id).update();
        jdbc.sql("delete from catalogo.beneficio_regla_cuenta where beneficio_regla_id = :id").param("id", id)
                .update();
        insertarCuentas(id, datos.cuentas());
        Map<String, Object> antes = valores(actual);
        Map<String, Object> despues = valores(leer(id));
        if (!antes.equals(despues)) {
            auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, id, "MODIFICAR", antes, despues));
        }
    }

    /**
     * S-2: cierra la regla el día anterior a {@code datos.vigenteDesde()} y crea otra con los valores nuevos y su
     * acuerdo, para el mismo beneficio, sistema y año.
     */
    @Transactional
    public long nuevaVersion(long id, DatosRegla datos) {
        Regla actual = leer(id);
        String tipo = bloquearBeneficio(actual.beneficioId(), false);
        LocalDate desde = datos.vigenteDesde();
        if (desde == null) {
            throw new CatalogoInvalidoException("vigente_desde", "Debe ingresar la fecha de inicio de la nueva versión");
        }
        if (!desde.isAfter(actual.vigenteDesde()) || desde.isAfter(actual.fin())) {
            throw new CatalogoInvalidoException("vigente_desde", "La nueva versión debe empezar después del "
                    + Formatos.fecha(actual.vigenteDesde()) + " y a más tardar el " + Formatos.fecha(actual.fin()));
        }
        Map<String, Object> antes = valores(actual);
        jdbc.sql("update catalogo.beneficio_regla set vigente_hasta = :hasta, actualizado_en = :ahora, "
                        + "actualizado_por = :usuario, version = version + 1 where id = :id")
                .param("hasta", desde.minusDays(1)).param("ahora", CatalogosServicio.ahora())
                .param("usuario", usuario()).param("id", id).update();
        validar(datos, actual.beneficioId(), actual.sistemaSalud(), tipo, null, actual.cuentas());
        long nueva = insertar(actual.beneficioId(), actual.sistemaSalud(), datos);
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, id, "MODIFICAR", antes,
                valores(leer(id))));
        Map<String, Object> despues = valores(leer(nueva));
        despues.put("version_de", id);
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, nueva, "NUEVA_VERSION", antes,
                despues));
        return nueva;
    }

    /**
     * S-3: copia las reglas vigentes al 31-12 del año de origen, con sus cuentas, desde el 01-01 del destino, con el
     * acuerdo indicado. Omite las de beneficios inactivos y las que ya tienen regla en el destino.
     */
    @Transactional
    public Copia copiarAnio(Integer origen, Integer destino, Long acuerdoId) {
        if (origen == null) {
            throw new CatalogoInvalidoException("origen", "Debe ingresar el año de origen");
        }
        if (destino == null) {
            throw new CatalogoInvalidoException("destino", "Debe ingresar el año de destino");
        }
        if (destino <= origen) {
            throw new CatalogoInvalidoException("destino", "El año de destino debe ser posterior al de origen");
        }
        exigirAcuerdo(acuerdoId);
        LocalDate cierre = LocalDate.of(origen, 12, 31);
        List<Long> ids = jdbc.sql("select r.id" + DESDE_GRILLA + " where b.activo and r.anio = :origen "
                        + "and r.vigente_desde <= :cierre and " + FIN_VIGENCIA + " >= :cierre "
                        + "order by r.beneficio_id, r.sistema_salud nulls first")
                .param("origen", origen).param("cierre", cierre).query(Long.class).list();
        int copiadas = 0;
        int omitidas = 0;
        for (long id : ids) {
            Regla regla = leer(id);
            bloquearBeneficio(regla.beneficioId(), false);
            boolean existe = jdbc.sql("select exists (select 1 from catalogo.beneficio_regla where beneficio_id = :b "
                            + "and sistema_salud is not distinct from :s and anio = :anio)")
                    .param("b", regla.beneficioId()).param("s", regla.sistemaSalud()).param("anio", destino)
                    .query(Boolean.class).single();
            if (existe) {
                omitidas++;
                continue;
            }
            DatosRegla copia = new DatosRegla(regla.beneficioId(), regla.sistemaSalud(), regla.porcentaje(),
                    regla.topeBeneficio(), regla.topeAnual(), regla.topePorValorPagado(), LocalDate.of(destino, 1, 1),
                    null, acuerdoId, regla.cuentas());
            long nueva = insertar(regla.beneficioId(), regla.sistemaSalud(), copia);
            Map<String, Object> valores = valores(leer(nueva));
            valores.put("copiada_de", id);
            auditoria.registrar(NuevoEvento.creacion(CatalogosServicio.MODULO, ENTIDAD, nueva, valores));
            copiadas++;
        }
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("origen", origen);
        detalle.put("destino", destino);
        detalle.put("acuerdo_id", acuerdoId);
        detalle.put("copiadas", copiadas);
        detalle.put("omitidas", omitidas);
        auditoria.registrar(new NuevoEvento(CatalogosServicio.MODULO, ENTIDAD, null, "COPIAR_ANIO", null, detalle));
        return new Copia(copiadas, omitidas);
    }

    // ------------------------------------------------------------------ validación

    private void validar(DatosRegla d, long beneficioId, String sistema, String tipoBeneficio, Long excluir,
            List<Cuenta> anteriores) {
        if (sistema != null && !SISTEMAS.containsKey(sistema)) {
            throw new CatalogoInvalidoException("sistema_salud", "Debe elegir el sistema de salud");
        }
        if (sistema == null && "MEDICO".equals(tipoBeneficio)) {
            throw new CatalogoInvalidoException("sistema_salud", "Los beneficios médicos exigen el sistema de salud");
        }
        if (d.porcentaje() != null) {
            if (d.porcentaje().signum() < 0 || d.porcentaje().compareTo(new BigDecimal(100)) > 0) {
                throw new CatalogoInvalidoException("porcentaje", "El porcentaje debe estar entre 0 y 100");
            }
            if (d.porcentaje().stripTrailingZeros().scale() > 2) {
                throw new CatalogoInvalidoException("porcentaje", "El porcentaje admite hasta dos decimales");
            }
        }
        noNegativo("tope_beneficio", d.topeBeneficio());
        noNegativo("tope_anual", d.topeAnual());
        if (d.vigenteDesde() == null) {
            throw new CatalogoInvalidoException("vigente_desde", "Debe ingresar la fecha de inicio de la vigencia");
        }
        if (d.vigenteHasta() != null) {
            if (d.vigenteHasta().isBefore(d.vigenteDesde())) {
                throw new CatalogoInvalidoException("vigente_hasta", "La vigencia termina antes de empezar");
            }
            if (d.vigenteHasta().getYear() != d.vigenteDesde().getYear()) {
                throw new CatalogoInvalidoException("vigente_hasta",
                        "La vigencia debe estar dentro del año de la regla");
            }
        }
        exigirAcuerdo(d.acuerdoId());
        validarCuentas(d.cuentas(), anteriores);
        LocalDate fin = d.vigenteHasta() != null ? d.vigenteHasta()
                : LocalDate.of(d.vigenteDesde().getYear(), 12, 31);
        boolean superpuesta = jdbc.sql("select exists (select 1 from catalogo.beneficio_regla r "
                        + "where r.beneficio_id = :b and r.sistema_salud is not distinct from :s and r.id <> :id "
                        + "and r.vigente_desde <= :fin and " + FIN_VIGENCIA + " >= :desde)")
                .param("b", beneficioId).param("s", sistema).param("id", excluir == null ? -1L : excluir)
                .param("fin", fin).param("desde", d.vigenteDesde()).query(Boolean.class).single();
        if (superpuesta) {
            throw new CatalogoInvalidoException("vigente_desde", "La vigencia se superpone con otra regla");
        }
    }

    private void exigirAcuerdo(Long acuerdoId) {
        try {
            acuerdos.exigir(acuerdoId);
        } catch (AcuerdoRequeridoException e) {
            throw new CatalogoInvalidoException("acuerdo_id", e.getMessage());
        }
    }

    private void validarCuentas(List<Cuenta> cuentas, List<Cuenta> anteriores) {
        Set<Long> vistas = new HashSet<>();
        Set<Long> yaTenia = new HashSet<>();
        anteriores.forEach(c -> yaTenia.add(c.codigoContableId()));
        for (Cuenta cuenta : cuentas) {
            if (!vistas.add(cuenta.codigoContableId())) {
                throw new CatalogoInvalidoException("cuentas", "El código contable está repetido");
            }
            Optional<Boolean> activo = jdbc.sql("select activo from catalogo.codigo_contable where id = :id")
                    .param("id", cuenta.codigoContableId()).query(Boolean.class).optional();
            if (activo.isEmpty()) {
                throw new CatalogoInvalidoException("cuentas", "Debe elegir el código contable");
            }
            if (!activo.get() && !yaTenia.contains(cuenta.codigoContableId())) {
                throw new CatalogoInvalidoException("cuentas", "El código contable elegido está inactivo");
            }
        }
        long predeterminadas = cuentas.stream().filter(Cuenta::predeterminada).count();
        if (!cuentas.isEmpty() && predeterminadas != 1) {
            throw new CatalogoInvalidoException("cuentas", "Debe marcar un código contable predeterminado");
        }
    }

    private static void noNegativo(String campo, BigDecimal monto) {
        if (monto != null && monto.signum() < 0) {
            throw new CatalogoInvalidoException(campo, "Los montos no pueden ser negativos");
        }
    }

    /** Bloquea la fila del beneficio mientras se guarda (S-6) y devuelve su tipo. */
    private String bloquearBeneficio(long beneficioId, boolean exigirActivo) {
        record Beneficio(String tipo, boolean activo) {
        }
        Beneficio beneficio = jdbc.sql("select tipo, activo from catalogo.beneficio where id = :id for update")
                .param("id", beneficioId)
                .query((rs, n) -> new Beneficio(rs.getString("tipo"), rs.getBoolean("activo"))).optional()
                .orElseThrow(() -> new CatalogoInvalidoException("beneficio_id", "Debe elegir el beneficio"));
        if (exigirActivo && !beneficio.activo()) {
            throw new CatalogoInvalidoException("beneficio_id", "El beneficio elegido está inactivo");
        }
        return beneficio.tipo();
    }

    // ------------------------------------------------------------------ SQL

    private long insertar(long beneficioId, String sistema, DatosRegla d) {
        long id = jdbc.sql("insert into catalogo.beneficio_regla (beneficio_id, sistema_salud, anio, porcentaje, "
                        + "tope_beneficio, tope_anual, tope_por_valor_pagado, vigente_desde, vigente_hasta, "
                        + "acuerdo_id, creado_en, creado_por) values (:beneficio, :sistema, :anio, :porcentaje, "
                        + ":tope, :anual, :pagado, :desde, :hasta, :acuerdo, :ahora, :usuario) returning id")
                .param("beneficio", beneficioId).param("sistema", sistema).param("anio", d.vigenteDesde().getYear())
                .param("porcentaje", d.porcentaje()).param("tope", d.topeBeneficio()).param("anual", d.topeAnual())
                .param("pagado", d.topePorValorPagado()).param("desde", d.vigenteDesde())
                .param("hasta", d.vigenteHasta()).param("acuerdo", d.acuerdoId())
                .param("ahora", CatalogosServicio.ahora()).param("usuario", usuario())
                .query(Long.class).single();
        insertarCuentas(id, d.cuentas());
        return id;
    }

    private void insertarCuentas(long reglaId, List<Cuenta> cuentas) {
        for (Cuenta cuenta : cuentas) {
            jdbc.sql("insert into catalogo.beneficio_regla_cuenta (beneficio_regla_id, codigo_contable_id, "
                            + "predeterminada) values (:regla, :codigo, :predeterminada)")
                    .param("regla", reglaId).param("codigo", cuenta.codigoContableId())
                    .param("predeterminada", cuenta.predeterminada()).update();
        }
    }

    private List<Cuenta> cuentas(long reglaId) {
        return jdbc.sql("select rc.codigo_contable_id, rc.predeterminada from catalogo.beneficio_regla_cuenta rc "
                        + "join catalogo.codigo_contable c on c.id = rc.codigo_contable_id "
                        + "where rc.beneficio_regla_id = :id order by rc.predeterminada desc, c.codigo")
                .param("id", reglaId)
                .query((rs, n) -> new Cuenta(rs.getLong("codigo_contable_id"), rs.getBoolean("predeterminada")))
                .list();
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
        if (filtro.anio() != null) {
            partes.add("r.anio = :anio");
            valores.put("anio", filtro.anio());
        }
        if (filtro.nemonicoId() != null) {
            partes.add("b.nemonico_id = :nemonico");
            valores.put("nemonico", filtro.nemonicoId());
        }
        if ("NINGUNO".equals(filtro.sistema())) {
            partes.add("r.sistema_salud is null");
        } else if (filtro.sistema() != null) {
            partes.add("r.sistema_salud = :sistema");
            valores.put("sistema", filtro.sistema());
        }
        if (filtro.vigentesAl() != null) {
            partes.add("r.vigente_desde <= :al and " + FIN_VIGENCIA + " >= :al");
            valores.put("al", filtro.vigentesAl());
        }
        return new Condiciones(partes.isEmpty() ? "" : " where " + String.join(" and ", partes), valores);
    }

    private List<Fila> consultar(Condiciones condiciones, int limite, long desde) {
        return condiciones.aplicar(jdbc.sql("select r.*, n.codigo as nemonico, b.nombre as beneficio, "
                        + CODIGO_PREDETERMINADO + " as codigo_contable" + DESDE_GRILLA + condiciones.where()
                        + " order by n.codigo, lower(b.nombre), r.sistema_salud nulls first, r.vigente_desde, r.id "
                        + "limit :limite offset :desde"))
                .param("limite", limite).param("desde", desde)
                .query((rs, n) -> new Fila(rs.getLong("id"), rs.getString("nemonico"), rs.getString("beneficio"),
                        rs.getString("sistema_salud"), rs.getBigDecimal("porcentaje"),
                        rs.getBigDecimal("tope_beneficio"), rs.getBigDecimal("tope_anual"),
                        rs.getBoolean("tope_por_valor_pagado"), rs.getObject("vigente_desde", LocalDate.class),
                        rs.getObject("vigente_hasta", LocalDate.class), rs.getObject("acuerdo_id", Long.class),
                        rs.getString("codigo_contable")))
                .list();
    }

    private static Regla regla(ResultSet rs) throws SQLException {
        return new Regla(rs.getLong("id"), rs.getLong("beneficio_id"), rs.getString("beneficio"),
                rs.getString("nemonico"), rs.getString("tipo"), rs.getString("sistema_salud"), rs.getInt("anio"),
                rs.getBigDecimal("porcentaje"), rs.getBigDecimal("tope_beneficio"), rs.getBigDecimal("tope_anual"),
                rs.getBoolean("tope_por_valor_pagado"), rs.getObject("vigente_desde", LocalDate.class),
                rs.getObject("vigente_hasta", LocalDate.class), rs.getObject("acuerdo_id", Long.class), List.of());
    }

    /** Valores para la auditoría (RF-ACC-005). */
    private static Map<String, Object> valores(Regla r) {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("beneficio_id", r.beneficioId());
        valores.put("sistema_salud", r.sistemaSalud());
        valores.put("anio", r.anio());
        valores.put("porcentaje", r.porcentaje() == null ? null : r.porcentaje().stripTrailingZeros().toPlainString());
        valores.put("tope_beneficio", r.topeBeneficio() == null ? null : r.topeBeneficio().toPlainString());
        valores.put("tope_anual", r.topeAnual() == null ? null : r.topeAnual().toPlainString());
        valores.put("tope_por_valor_pagado", r.topePorValorPagado());
        valores.put("vigente_desde", r.vigenteDesde().toString());
        valores.put("vigente_hasta", r.vigenteHasta() == null ? null : r.vigenteHasta().toString());
        valores.put("acuerdo_id", r.acuerdoId());
        valores.put("cuentas", r.cuentas().stream()
                .map(c -> c.codigoContableId() + (c.predeterminada() ? " (predeterminada)" : "")).toList());
        return valores;
    }

    /** «Fonasa», «Isapre» o «Sin sistema». */
    static String sistema(String codigo) {
        return codigo == null ? "Sin sistema" : SISTEMAS.getOrDefault(codigo, codigo);
    }

    private static String monto(BigDecimal monto) {
        return monto == null ? "" : Formatos.entero(monto);
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }
}
