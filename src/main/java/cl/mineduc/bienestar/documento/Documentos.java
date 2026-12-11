package cl.mineduc.bienestar.documento;

import java.util.List;
import java.util.Optional;

/**
 * Interfaz pública del módulo de documentos. Guardar, leer y eliminar exigen un usuario identificado y quedan
 * auditados; el control de permisos lo hace el módulo dueño de la entidad.
 */
public interface Documentos {

    /**
     * Valida y guarda un archivo asociado a una entidad.
     *
     * @throws ArchivoNoValidoException si el archivo está vacío, supera el máximo o su tipo no está permitido
     */
    DocumentoGuardado guardar(NuevoDocumento datos, byte[] contenido);

    /** Datos de un documento vigente. */
    Optional<DocumentoGuardado> buscar(long documentoId);

    /** Documentos vigentes de una entidad, en el orden en que se guardaron. */
    List<DocumentoGuardado> listarPorEntidad(String entidad, long entidadId);

    /**
     * Contenido de un documento vigente; la descarga queda auditada.
     *
     * @throws DocumentoNoEncontradoException si no existe o fue eliminado
     */
    byte[] leerContenido(long documentoId);

    /**
     * Borrado lógico: el archivo se conserva.
     *
     * @throws DocumentoNoEncontradoException si no existe o ya fue eliminado
     */
    void eliminar(long documentoId);
}
