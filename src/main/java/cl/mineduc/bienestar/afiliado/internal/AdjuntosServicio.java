package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.Solicitud.Estado;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.documento.ArchivoNoValidoException;
import cl.mineduc.bienestar.documento.DocumentoGuardado;
import cl.mineduc.bienestar.documento.Documentos;
import cl.mineduc.bienestar.documento.NuevoDocumento;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adjuntos de una solicitud de incorporación (D-E2-P2-2). Hay a lo más un documento vigente de cada clase; el que se
 * reemplaza o se quita se conserva con borrado lógico (RN-032).
 *
 * <p>Ver y descargar exigen poder ver la solicitud. Adjuntar, reemplazar y quitar exigen M y que la solicitud esté en
 * preparación: lo que la Jefatura revisa no cambia mientras lo revisa. Cada cambio sube la versión de la solicitud.
 */
@Service
class AdjuntosServicio {

    static final String CAMPO = "adjuntos";
    private static final int LARGO_NOMBRE = 200;

    /** Archivo para descargar, con sus datos. */
    record Descarga(DocumentoGuardado documento, byte[] contenido) {
    }

    private final JdbcClient jdbc;
    private final SolicitudesServicio solicitudes;
    private final Documentos documentos;
    private final AlcanceActual alcances;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    AdjuntosServicio(JdbcClient jdbc, SolicitudesServicio solicitudes, Documentos documentos, AlcanceActual alcances,
            ObjectProvider<UsuarioActual> usuarioActual) {
        this.jdbc = jdbc;
        this.solicitudes = solicitudes;
        this.documentos = documentos;
        this.alcances = alcances;
        this.usuarioActual = usuarioActual;
    }

    /** El documento vigente de cada clase que la solicitud tiene. */
    @Transactional(readOnly = true)
    public Map<Adjunto, DocumentoGuardado> listar(long solicitudId) {
        solicitudes.leer(solicitudId);
        return vigentes(solicitudId);
    }

    /**
     * Adjunta un archivo, o reemplaza al que había de la misma clase.
     *
     * @param version la de la solicitud que se tenía a la vista
     * @throws AfiliadoInvalidoException si el archivo no es válido, la solicitud no está en preparación u otra persona
     *                                   la modificó
     */
    @Transactional
    public void adjuntar(long solicitudId, int version, Adjunto clase, String nombreArchivo, byte[] contenido) {
        prepararCambio(solicitudId, version);
        if (contenido == null || contenido.length == 0) {
            throw new AfiliadoInvalidoException(CAMPO, "Debe elegir un archivo");
        }
        DocumentoGuardado anterior = vigentes(solicitudId).get(clase);
        try {
            documentos.guardar(new NuevoDocumento(clase.name(), nombre(nombreArchivo), Adjunto.ENTIDAD, solicitudId),
                    contenido);
        } catch (ArchivoNoValidoException e) {
            throw new AfiliadoInvalidoException(CAMPO, e.getMessage());
        }
        if (anterior != null) {
            documentos.eliminar(anterior.id());
        }
    }

    @Transactional
    public void quitar(long solicitudId, int version, Adjunto clase) {
        prepararCambio(solicitudId, version);
        DocumentoGuardado actual = vigentes(solicitudId).get(clase);
        if (actual == null) {
            throw new NoSuchElementException("La solicitud " + solicitudId + " no tiene " + clase);
        }
        documentos.eliminar(actual.id());
    }

    /**
     * El archivo de esa clase; la descarga queda auditada por el módulo de documentos. Se pide por solicitud y clase,
     * nunca por id de documento, para que no se pueda alcanzar un archivo de otra entidad.
     */
    @Transactional
    public Descarga descargar(long solicitudId, Adjunto clase) {
        DocumentoGuardado documento = listar(solicitudId).get(clase);
        if (documento == null) {
            throw new NoSuchElementException("La solicitud " + solicitudId + " no tiene " + clase);
        }
        return new Descarga(documento, documentos.leerContenido(documento.id()));
    }

    private void prepararCambio(long solicitudId, int version) {
        Solicitud solicitud = solicitudes.leer(solicitudId);
        if (!alcances.de(AfiliadosServicio.MODULO_MATRIZ, "M").esTotal()) {
            throw new AccessDeniedException("Sin permiso para cambiar los adjuntos de una solicitud");
        }
        if (solicitud.estado() != Estado.EN_PREPARACION) {
            throw new AfiliadoInvalidoException(CAMPO,
                    "Solo se pueden cambiar los adjuntos de una solicitud en preparación");
        }
        // Sube la versión y bloquea la fila: un envío simultáneo espera, y ve los adjuntos definitivos
        int filas = jdbc.sql("update afiliado.solicitud_incorporacion set version = version + 1, "
                        + "actualizado_en = :ahora, actualizado_por = :usuario "
                        + "where id = :id and version = :version and estado = 'EN_PREPARACION'")
                .param("ahora", OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS))
                .param("usuario", usuario()).param("id", solicitudId).param("version", version).update();
        if (filas == 0) {
            throw new AfiliadoInvalidoException("general", SolicitudesServicio.CAMBIADA);
        }
    }

    private Map<Adjunto, DocumentoGuardado> vigentes(long solicitudId) {
        Map<Adjunto, DocumentoGuardado> porClase = new EnumMap<>(Adjunto.class);
        documentos.listarPorEntidad(Adjunto.ENTIDAD, solicitudId)
                .forEach(d -> porClase.put(Adjunto.valueOf(d.tipo()), d));
        return porClase;
    }

    /** El nombre original solo se muestra; se recorta a lo que admite documento y se evita que quede en blanco. */
    static String nombre(String original) {
        if (original == null || original.isBlank()) {
            return "adjunto";
        }
        String limpio = original.strip();
        return limpio.length() <= LARGO_NOMBRE ? limpio : limpio.substring(limpio.length() - LARGO_NOMBRE);
    }

    private Long usuario() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }
}
