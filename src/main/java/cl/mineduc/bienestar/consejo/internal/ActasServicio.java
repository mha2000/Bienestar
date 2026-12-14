package cl.mineduc.bienestar.consejo.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.documento.ArchivoNoValidoException;
import cl.mineduc.bienestar.documento.DocumentoGuardado;
import cl.mineduc.bienestar.documento.Documentos;
import cl.mineduc.bienestar.documento.NuevoDocumento;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Acta firmada de cada sesión y su aprobación en una sesión posterior (RF-CSJ-001, RN-036, S-3). */
@Service
class ActasServicio {

    static final String TIPO_DOCUMENTO = "ACTA_CONSEJO";

    /** Archivo del acta para descargar. */
    record ActaDescargada(DocumentoGuardado documento, byte[] contenido) {
    }

    /** Sesión que puede aprobar un acta. */
    public record OpcionSesion(long id, String nombre) {
    }

    private final SesionesServicio sesiones;
    private final SesionRepositorio repositorio;
    private final Documentos documentos;
    private final Auditoria auditoria;

    ActasServicio(SesionesServicio sesiones, SesionRepositorio repositorio, Documentos documentos,
            Auditoria auditoria) {
        this.sesiones = sesiones;
        this.repositorio = repositorio;
        this.documentos = documentos;
        this.auditoria = auditoria;
    }

    /**
     * Adjunta el acta firmada. Si ya tenía una, la reemplaza y la anterior queda como eliminado lógico (S-3); la
     * aprobación registrada se conserva.
     */
    @Transactional
    public DocumentoGuardado adjuntar(long sesionId, String nombreArchivo, byte[] contenido) {
        SesionEntidad sesion = sesiones.sesion(sesionId);
        Long anterior = sesion.getActaDocumentoId();
        String nombre = nombreArchivo == null || nombreArchivo.isBlank() ? "acta" : nombreArchivo.strip();
        DocumentoGuardado documento;
        try {
            documento = documentos.guardar(new NuevoDocumento(TIPO_DOCUMENTO,
                    nombre.length() > 200 ? nombre.substring(0, 200) : nombre, SesionesServicio.ENTIDAD, sesionId),
                    contenido == null ? new byte[0] : contenido);
        } catch (ArchivoNoValidoException e) {
            throw new ConsejoInvalidoException("acta", e.getMessage());
        }
        if (anterior != null) {
            documentos.eliminar(anterior);
        }
        sesion.asignarActa(documento.id(), SesionesServicio.ahora(), sesiones.usuario());
        repositorio.saveAndFlush(sesion);
        auditoria.registrar(new NuevoEvento(SesionesServicio.MODULO, SesionesServicio.ENTIDAD, sesionId,
                "ADJUNTAR_ACTA", anterior == null ? null : Map.of("actaDocumentoId", anterior),
                Map.of("actaDocumentoId", documento.id(), "nombre", documento.nombre())));
        return documento;
    }

    /** Datos del acta vigente, sin leer el archivo. */
    @Transactional(readOnly = true)
    public Optional<DocumentoGuardado> acta(long sesionId) {
        Long documentoId = sesiones.sesion(sesionId).getActaDocumentoId();
        return documentoId == null ? Optional.empty() : documentos.buscar(documentoId);
    }

    /** El archivo del acta; la descarga queda auditada por el módulo de documentos. */
    @Transactional
    public ActaDescargada descargar(long sesionId) {
        DocumentoGuardado documento = acta(sesionId)
                .orElseThrow(() -> new NoSuchElementException("La sesión " + sesionId + " no tiene acta"));
        return new ActaDescargada(documento, documentos.leerContenido(documento.id()));
    }

    /** RN-036: el acta se aprueba en una sesión posterior con quórum, y debe estar adjunta (S-3). */
    @Transactional
    public void aprobar(long sesionId, Long aprobadaEnSesionId) {
        SesionEntidad sesion = sesiones.sesion(sesionId);
        if (sesion.getActaDocumentoId() == null) {
            throw new ConsejoInvalidoException("aprobacion", "Adjunte el acta firmada antes de registrar su aprobación");
        }
        SesionEntidad aprobadora = aprobadaEnSesionId == null ? null
                : repositorio.findById(aprobadaEnSesionId).orElse(null);
        if (aprobadora == null || !aprobadora.getFecha().isAfter(sesion.getFecha()) || !aprobadora.tieneQuorum()) {
            throw new ConsejoInvalidoException("aprobacion", "El acta se aprueba en una sesión posterior con quórum");
        }
        Long anterior = sesion.getAprobadaEnSesionId();
        if (aprobadora.getId().equals(anterior)) {
            return;
        }
        sesion.aprobarActaEn(aprobadora.getId(), SesionesServicio.ahora(), sesiones.usuario());
        repositorio.saveAndFlush(sesion);
        Map<String, Object> antes = new LinkedHashMap<>();
        antes.put("aprobadaEnSesionId", anterior);
        auditoria.registrar(new NuevoEvento(SesionesServicio.MODULO, SesionesServicio.ENTIDAD, sesionId,
                "APROBAR_ACTA", antes, Map.of("aprobadaEnSesionId", aprobadora.getId(),
                        "aprobadaEn", aprobadora.getNumero() + "/" + aprobadora.getAnio())));
    }

    /** Sesiones posteriores con quórum, que pueden aprobar el acta de la sesión. */
    @Transactional(readOnly = true)
    public List<OpcionSesion> sesionesQuePuedenAprobar(long sesionId) {
        SesionEntidad sesion = sesiones.sesion(sesionId);
        return repositorio.findByFechaGreaterThanOrderByFechaAscNumeroAsc(sesion.getFecha()).stream()
                .filter(SesionEntidad::tieneQuorum)
                .map(s -> new OpcionSesion(s.getId(), "Sesión " + s.getNumero() + "/" + s.getAnio() + " ("
                        + String.format("%02d-%02d-%d", s.getFecha().getDayOfMonth(), s.getFecha().getMonthValue(),
                                s.getFecha().getYear()) + ")"))
                .toList();
    }
}
