package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.persona.Personas;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cuenta bancaria de transferencia del afiliado (RF-AFI-006; RN-040, RN-046, RN-055; plan E2-P4).
 *
 * <ul>
 * <li>La registran Finanzas y la Jefatura de Bienestar (S-2). Queda «pendiente» y no entra en una nómina (RN-040)
 * hasta que la apruebe el Jefe de Finanzas (RN-046), que no puede ser quien la registró (S-3). Mientras tanto sigue en
 * uso la cuenta aprobada anterior.</li>
 * <li>Al aprobar una cuenta, la anterior queda «reemplazada»: es el historial (S-1). Rechazar exige motivo.</li>
 * <li>El número solo lo ven completo Finanzas y el Jefe de Finanzas; a los demás se les muestra con los últimos cuatro
 * dígitos (S-5). La auditoría guarda siempre el número enmascarado.</li>
 * <li>Se valida el formato, no la cuenta en el banco (S-7).</li>
 * </ul>
 */
@Service
class CuentasBancariasServicio {

    static final String ENTIDAD = "cuenta_bancaria";
    static final String PERFIL_FINANZAS = "PERFIL_Finanzas";
    static final String PERFIL_JEFE_FINANZAS = "PERFIL_Jefe de Finanzas";
    static final String PENDIENTE = "PENDIENTE";
    static final String APROBADA = "APROBADA";
    static final String RECHAZADA = "RECHAZADA";
    static final String REEMPLAZADA = "REEMPLAZADA";
    static final Map<String, String> TIPOS = Map.of("CORRIENTE", "Corriente", "VISTA", "Vista", "AHORRO", "Ahorro",
            "CUENTA_RUT", "Cuenta RUT");
    static final int LARGO_MOTIVO = 300;
    static final String AVISO_REGISTRO = "cuenta bancaria de transferencia: se registró una cuenta nueva, pendiente de aprobación";
    static final String AVISO_APROBACION = "cuenta bancaria de transferencia: se aprobó la cuenta para los pagos";
    static final String CAMBIADA = "Otra persona modificó esta cuenta. Vuelva a abrir la pantalla antes de continuar";

    /** Una cuenta; el número viene completo o enmascarado según quien consulta. Pública porque la usan las plantillas. */
    public record Cuenta(long id, int version, long afiliadoId, long bancoId, String banco, String tipo, String numero,
            String estado, Long registradaPor, OffsetDateTime registradaEn, Long resueltaPor,
            OffsetDateTime resueltaEn, String motivo) {
    }

    private final JdbcClient jdbc;
    private final AfiliadosServicio afiliados;
    private final Catalogos catalogos;
    private final AlcanceActual alcances;
    private final Personas personas;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    @SuppressWarnings("java:S107")
    CuentasBancariasServicio(JdbcClient jdbc, AfiliadosServicio afiliados, Catalogos catalogos,
            AlcanceActual alcances, Personas personas, Auditoria auditoria,
            ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.afiliados = afiliados;
        this.catalogos = catalogos;
        this.alcances = alcances;
        this.personas = personas;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    /** Las cuentas del afiliado, la más reciente primero. */
    @Transactional(readOnly = true)
    public List<Cuenta> listar(long afiliadoId) {
        afiliados.ficha(afiliadoId);
        boolean completo = veNumeroCompleto();
        return jdbc.sql("select c.*, b.nombre as banco from afiliado.cuenta_bancaria c "
                        + "join catalogo.banco b on b.id = c.banco_id where c.afiliado_id = :id order by c.id desc")
                .param("id", afiliadoId).query((rs, n) -> cuenta(rs, completo)).list();
    }

    /** La cuenta aprobada en uso, si hay. */
    @Transactional(readOnly = true)
    public java.util.Optional<Cuenta> enUso(long afiliadoId) {
        return listar(afiliadoId).stream().filter(c -> APROBADA.equals(c.estado())).findFirst();
    }

    /** Quién puede ver el número completo. */
    boolean veNumeroCompleto() {
        return tienePerfil(PERFIL_FINANZAS) || tienePerfil(PERFIL_JEFE_FINANZAS);
    }

    /** Quién puede registrar una cuenta. */
    boolean puedeRegistrar() {
        return tienePerfil(PERFIL_FINANZAS) || alcances.de(AfiliadosServicio.MODULO_MATRIZ, "MX").esTotal();
    }

    /** Quién puede aprobar o rechazar una cuenta (RN-046). */
    boolean puedeAprobar() {
        return tienePerfil(PERFIL_JEFE_FINANZAS);
    }

    /**
     * Registra una cuenta nueva o un cambio de cuenta; queda pendiente de aprobación.
     *
     * @return el id de la cuenta
     */
    @Transactional
    public long registrar(long afiliadoId, Long bancoId, String tipo, String numero) {
        Ficha ficha = afiliados.ficha(afiliadoId);
        if (!puedeRegistrar()) {
            throw new AccessDeniedException("Sin permiso para registrar cuentas bancarias");
        }
        ValorCatalogo banco = bancoId == null ? null : catalogos.buscar(Catalogo.BANCO, bancoId).orElse(null);
        if (banco == null || !banco.activo()) {
            throw new AfiliadoInvalidoException("banco_id", "Debe elegir el banco");
        }
        if (tipo == null || !TIPOS.containsKey(tipo)) {
            throw new AfiliadoInvalidoException("tipo", "Debe elegir el tipo de cuenta");
        }
        String digitos = numero == null ? "" : numero.replaceAll("[\\s-]", "");
        if (!digitos.matches("[0-9]{6,20}")) {
            throw new AfiliadoInvalidoException("numero", "El número de cuenta debe tener de 6 a 20 dígitos");
        }
        boolean igual = jdbc.sql("select count(*) from afiliado.cuenta_bancaria where afiliado_id = :id "
                        + "and estado in ('PENDIENTE', 'APROBADA') and banco_id = :banco and tipo = :tipo "
                        + "and numero = :numero")
                .param("id", afiliadoId).param("banco", banco.id()).param("tipo", tipo).param("numero", digitos)
                .query(Long.class).single() > 0;
        if (igual) {
            throw new AfiliadoInvalidoException("numero", "Esa cuenta ya está registrada para el afiliado");
        }
        long id;
        try {
            id = jdbc.sql("insert into afiliado.cuenta_bancaria (afiliado_id, banco_id, tipo, numero, estado, "
                            + "creado_en, creado_por) values (:afiliado, :banco, :tipo, :numero, 'PENDIENTE', :ahora, "
                            + ":usuario) returning id")
                    .param("afiliado", afiliadoId).param("banco", banco.id()).param("tipo", tipo)
                    .param("numero", digitos).param("ahora", ahora()).param("usuario", usuario())
                    .query(Long.class).single();
        } catch (DuplicateKeyException e) {
            throw new AfiliadoInvalidoException("general", "El afiliado ya tiene una cuenta pendiente de aprobación");
        }
        auditoria.registrar(NuevoEvento.creacion(AfiliadosServicio.MODULO, ENTIDAD, id,
                valores(afiliadoId, banco.nombre(), tipo, digitos, PENDIENTE)));
        personas.avisarCambio(ficha.personaId(), Set.of(AVISO_REGISTRO));
        return id;
    }

    /** RN-046: el Jefe de Finanzas aprueba la cuenta; la que estaba en uso queda reemplazada. */
    @Transactional
    public void aprobar(long id, int version) {
        Cuenta cuenta = resolver(id, version);
        jdbc.sql("update afiliado.cuenta_bancaria set estado = 'REEMPLAZADA', actualizado_en = :ahora, "
                        + "actualizado_por = :usuario, version = version + 1 "
                        + "where afiliado_id = :afiliado and estado = 'APROBADA'")
                .param("ahora", ahora()).param("usuario", usuario()).param("afiliado", cuenta.afiliadoId()).update();
        cerrar(id, version, APROBADA, null);
        auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, ENTIDAD, id, "APROBAR",
                Map.of("estado", PENDIENTE), Map.of("estado", APROBADA)));
        personas.avisarCambio(afiliados.ficha(cuenta.afiliadoId()).personaId(), Set.of(AVISO_APROBACION));
    }

    /** El Jefe de Finanzas rechaza la cuenta, con motivo; sigue en uso la anterior. */
    @Transactional
    public void rechazar(long id, int version, String motivo) {
        String texto = motivo == null ? "" : motivo.strip();
        if (texto.isEmpty()) {
            throw new AfiliadoInvalidoException("motivo", "Debe ingresar el motivo");
        }
        if (texto.length() > LARGO_MOTIVO) {
            throw new AfiliadoInvalidoException("motivo", "El motivo admite hasta " + LARGO_MOTIVO + " caracteres");
        }
        resolver(id, version);
        cerrar(id, version, RECHAZADA, texto);
        auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, ENTIDAD, id, "RECHAZAR",
                Map.of("estado", PENDIENTE), Map.of("estado", RECHAZADA, "motivo", texto)));
    }

    // ------------------------------------------------------------------ apoyo

    /** Comprueba permiso, alcance y que quien resuelve no sea quien registró; devuelve la cuenta pendiente. */
    private Cuenta resolver(long id, int version) {
        Cuenta cuenta = jdbc.sql("select c.*, b.nombre as banco from afiliado.cuenta_bancaria c "
                        + "join catalogo.banco b on b.id = c.banco_id where c.id = :id")
                .param("id", id).query((rs, n) -> cuenta(rs, false)).optional()
                .orElseThrow(() -> new NoSuchElementException("No existe la cuenta " + id));
        afiliados.ficha(cuenta.afiliadoId());
        if (!puedeAprobar()) {
            throw new AccessDeniedException("Sin permiso para aprobar cuentas bancarias");
        }
        if (!PENDIENTE.equals(cuenta.estado())) {
            throw new AfiliadoInvalidoException("general", "La cuenta ya fue resuelta");
        }
        if (cuenta.version() != version) {
            throw new AfiliadoInvalidoException("general", CAMBIADA);
        }
        if (Objects.equals(cuenta.registradaPor(), usuario())) {
            throw new AfiliadoInvalidoException("general", "Quien registró la cuenta no puede aprobarla");
        }
        return cuenta;
    }

    private void cerrar(long id, int version, String estado, String motivo) {
        int filas = jdbc.sql("update afiliado.cuenta_bancaria set estado = :estado, motivo = :motivo, "
                        + "resuelta_por = :usuario, resuelta_en = :ahora, actualizado_en = :ahora, "
                        + "actualizado_por = :usuario, version = version + 1 "
                        + "where id = :id and version = :version and estado = 'PENDIENTE'")
                .param("estado", estado).param("motivo", motivo).param("usuario", usuario()).param("ahora", ahora())
                .param("id", id).param("version", version).update();
        if (filas == 0) {
            throw new AfiliadoInvalidoException("general", CAMBIADA);
        }
    }

    private static Map<String, Object> valores(long afiliadoId, String banco, String tipo, String numero,
            String estado) {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("afiliadoId", afiliadoId);
        valores.put("banco", banco);
        valores.put("tipo", tipo);
        valores.put("numero", enmascarar(numero));
        valores.put("estado", estado);
        return valores;
    }

    /** Deja a la vista solo los últimos cuatro dígitos. */
    static String enmascarar(String numero) {
        int largo = numero.length();
        return "•".repeat(Math.max(0, largo - 4)) + numero.substring(Math.max(0, largo - 4));
    }

    private static Cuenta cuenta(java.sql.ResultSet rs, boolean completo) throws java.sql.SQLException {
        String numero = rs.getString("numero");
        return new Cuenta(rs.getLong("id"), rs.getInt("version"), rs.getLong("afiliado_id"), rs.getLong("banco_id"),
                rs.getString("banco"), rs.getString("tipo"), completo ? numero : enmascarar(numero),
                rs.getString("estado"), rs.getObject("creado_por", Long.class),
                rs.getObject("creado_en", OffsetDateTime.class), rs.getObject("resuelta_por", Long.class),
                rs.getObject("resuelta_en", OffsetDateTime.class), rs.getString("motivo"));
    }

    private static boolean tienePerfil(String autorizacion) {
        Authentication sesion = SecurityContextHolder.getContext().getAuthentication();
        return sesion != null && sesion.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(autorizacion));
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    private static OffsetDateTime ahora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
