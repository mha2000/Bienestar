package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.comun.AlcanceActual;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Morosidad, habilitación e historial de un afiliado (RF-AFI-003; RN-003, RN-005; D-E2-2).
 *
 * <ul>
 * <li>Habilitado si y solo si la afiliación está vigente y no es morosa. No hay habilitación manual (S-2 de E2).</li>
 * <li>Marcar o quitar la morosidad exige modificar y aprobar con un mismo perfil: la Jefatura de Bienestar. Siempre con
 * motivo. En E4 la marcará el proceso de descuentos.</li>
 * <li>Cada cambio deja su fila de historial y su evento de auditoría, en la misma transacción.</li>
 * <li>Ver el historial exige poder ver la ficha, con su alcance por región.</li>
 * </ul>
 */
@Service
class EstadosServicio {

    static final String MOROSIDAD = "MOROSIDAD";
    static final String HABILITACION = "HABILITACION";
    static final String ESTADO = "ESTADO";
    static final String SI = "SI";
    static final String NO = "NO";

    /** Un cambio del historial. Público porque lo usan las plantillas. */
    public record Cambio(OffsetDateTime cambiadoEn, String atributo, String anterior, String nuevo, String motivo,
            Long cambiadoPor) {
    }

    private final JdbcClient jdbc;
    private final AfiliadosServicio afiliados;
    private final AlcanceActual alcances;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    EstadosServicio(JdbcClient jdbc, AfiliadosServicio afiliados, AlcanceActual alcances, Auditoria auditoria,
            ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.afiliados = afiliados;
        this.alcances = alcances;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    /** RN-003 y RN-005. */
    static boolean habilitado(String estadoAfiliacion, boolean moroso) {
        return "VIGENTE".equals(estadoAfiliacion) && !moroso;
    }

    /**
     * Marca o quita la morosidad y recalcula la habilitación.
     *
     * @param version la de la ficha que se tenía a la vista
     * @throws java.util.NoSuchElementException si la ficha no existe o está fuera del alcance del usuario
     * @throws AfiliadoInvalidoException        si falta el motivo, la afiliación no está vigente, no hay cambio o
     *                                          otra persona modificó la ficha
     */
    @Transactional
    public void cambiarMorosidad(long id, int version, boolean moroso, String motivo) {
        Ficha actual = afiliados.ficha(id);
        if (!alcances.de(AfiliadosServicio.MODULO_MATRIZ, "MX").esTotal()) {
            throw new AccessDeniedException("Sin permiso para cambiar la morosidad");
        }
        String texto = motivo == null ? "" : motivo.strip();
        if (texto.isEmpty()) {
            throw new AfiliadoInvalidoException("motivo", "Debe ingresar el motivo");
        }
        if (texto.length() > AfiliadosServicio.LARGO_MOTIVO) {
            throw new AfiliadoInvalidoException("motivo",
                    "El motivo admite hasta " + AfiliadosServicio.LARGO_MOTIVO + " caracteres");
        }
        if (!"VIGENTE".equals(actual.estado())) {
            throw new AfiliadoInvalidoException("general", "Solo se cambia la morosidad de una afiliación vigente");
        }
        if (actual.moroso() == moroso) {
            throw new AfiliadoInvalidoException("general",
                    moroso ? "El afiliado ya está marcado como moroso" : "El afiliado no está marcado como moroso");
        }
        boolean habilitado = habilitado(actual.estado(), moroso);
        int filas = jdbc.sql("update afiliado.afiliado set moroso = :moroso, habilitado = :habilitado, "
                        + "actualizado_en = :ahora, actualizado_por = :usuario, version = version + 1 "
                        + "where id = :id and version = :version and estado_afiliacion = 'VIGENTE' "
                        + "and eliminado_en is null")
                .param("moroso", moroso).param("habilitado", habilitado).param("ahora", ahora())
                .param("usuario", usuario()).param("id", id).param("version", version).update();
        if (filas == 0) {
            throw new AfiliadoInvalidoException("general", AfiliadosServicio.FICHA_CAMBIADA);
        }
        anotar(id, MOROSIDAD, siNo(actual.moroso()), siNo(moroso), texto);
        if (actual.habilitado() != habilitado) {
            anotar(id, HABILITACION, siNo(actual.habilitado()), siNo(habilitado),
                    moroso ? "Por morosidad" : "Se quitó la morosidad");
        }
        auditoria.registrar(new NuevoEvento(AfiliadosServicio.MODULO, AfiliadosServicio.ENTIDAD, id, "MODIFICAR",
                Map.of("moroso", actual.moroso(), "habilitado", actual.habilitado()),
                Map.of("moroso", moroso, "habilitado", habilitado, "motivo", texto)));
    }

    /**
     * El historial de la ficha, del cambio más reciente al más antiguo.
     *
     * @throws java.util.NoSuchElementException si la ficha no existe o está fuera del alcance del usuario
     */
    @Transactional(readOnly = true)
    public List<Cambio> historial(long id) {
        afiliados.ficha(id);
        return jdbc.sql("select cambiado_en, atributo, valor_anterior, valor_nuevo, motivo, cambiado_por "
                        + "from afiliado.estado_historial where afiliado_id = :id order by cambiado_en desc, id desc")
                .param("id", id)
                .query((rs, n) -> new Cambio(rs.getObject("cambiado_en", OffsetDateTime.class),
                        rs.getString("atributo"), rs.getString("valor_anterior"), rs.getString("valor_nuevo"),
                        rs.getString("motivo"), rs.getObject("cambiado_por", Long.class)))
                .list();
    }

    /** Agrega una fila al historial; también la usan los cambios de estado de la desafiliación (E2-P3.2). */
    void anotar(long afiliadoId, String atributo, String anterior, String nuevo, String motivo) {
        jdbc.sql("insert into afiliado.estado_historial (afiliado_id, atributo, valor_anterior, valor_nuevo, motivo, "
                        + "cambiado_en, cambiado_por) values (:afiliado, :atributo, :anterior, :nuevo, :motivo, :ahora, "
                        + ":usuario)")
                .param("afiliado", afiliadoId).param("atributo", atributo).param("anterior", anterior)
                .param("nuevo", nuevo).param("motivo", motivo).param("ahora", ahora()).param("usuario", usuario())
                .update();
    }

    private static String siNo(boolean valor) {
        return valor ? SI : NO;
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    private static OffsetDateTime ahora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
