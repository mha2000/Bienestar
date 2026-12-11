package cl.mineduc.bienestar.documento.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.documento.DocumentoGuardado;
import cl.mineduc.bienestar.documento.DocumentoNoEncontradoException;
import cl.mineduc.bienestar.documento.Documentos;
import cl.mineduc.bienestar.documento.NuevoDocumento;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
class DocumentosServicio implements Documentos {

    private static final String MODULO = "documento";
    private static final String ENTIDAD = "documento";

    private final DocumentoRepositorio repositorio;
    private final AlmacenArchivos almacen;
    private final ValidadorArchivo validador;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    DocumentosServicio(DocumentoRepositorio repositorio, AlmacenArchivos almacen, ValidadorArchivo validador,
            Auditoria auditoria, ObjectProvider<UsuarioActual> usuarioActual) {
        this.repositorio = repositorio;
        this.almacen = almacen;
        this.validador = validador;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
    }

    @Override
    @Transactional
    public DocumentoGuardado guardar(NuevoDocumento datos, byte[] contenido) {
        long usuario = usuarioObligatorio();
        String mime = validador.validar(contenido);
        String huella = huella(contenido);

        String ruta = almacen.escribir(contenido);
        borrarArchivoSiSeRevierte(ruta);

        DocumentoEntidad documento = repositorio.saveAndFlush(new DocumentoEntidad(datos.tipo(), datos.nombre(), mime,
                contenido.length, huella, ruta, datos.entidad(), datos.entidadId(), ahora(), usuario));

        auditoria.registrar(NuevoEvento.creacion(MODULO, ENTIDAD, documento.getId(), Map.of(
                "tipo", datos.tipo(),
                "nombre", datos.nombre(),
                "mime", mime,
                "tamano", contenido.length,
                "huella", huella,
                "entidad", datos.entidad(),
                "entidadId", datos.entidadId())));
        return documento.aGuardado();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DocumentoGuardado> buscar(long documentoId) {
        return repositorio.findById(documentoId)
                .filter(documento -> !documento.estaEliminado())
                .map(DocumentoEntidad::aGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentoGuardado> listarPorEntidad(String entidad, long entidadId) {
        return repositorio.findByEntidadAndEntidadIdAndEliminadoEnIsNullOrderById(entidad, entidadId).stream()
                .map(DocumentoEntidad::aGuardado)
                .toList();
    }

    @Override
    @Transactional
    public byte[] leerContenido(long documentoId) {
        usuarioObligatorio();
        DocumentoEntidad documento = vigente(documentoId);
        byte[] contenido = almacen.leer(documento.getRuta());
        if (!huella(contenido).equals(documento.getHuella())) {
            throw new IllegalStateException("El archivo del documento " + documentoId + " no coincide con su huella");
        }
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, documentoId, "DESCARGAR", null, null));
        return contenido;
    }

    @Override
    @Transactional
    public void eliminar(long documentoId) {
        long usuario = usuarioObligatorio();
        DocumentoEntidad documento = vigente(documentoId);
        Instant ahora = ahora();
        documento.eliminar(usuario, ahora);
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, documentoId, "ELIMINAR", null,
                Map.of("eliminadoEn", ahora.toString(), "eliminadoPor", usuario)));
    }

    private DocumentoEntidad vigente(long documentoId) {
        return repositorio.findById(documentoId)
                .filter(documento -> !documento.estaEliminado())
                .orElseThrow(() -> new DocumentoNoEncontradoException(documentoId));
    }

    /** En microsegundos, la precisión de timestamptz, para que lo devuelto sea igual a lo guardado. */
    private static Instant ahora() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    private long usuarioObligatorio() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return Optional.ofNullable(usuario)
                .flatMap(UsuarioActual::id)
                .orElseThrow(() -> new IllegalStateException("No hay un usuario identificado"));
    }

    /** Si la transacción se revierte, el archivo recién escrito no debe quedar huérfano en el almacenamiento. */
    private void borrarArchivoSiSeRevierte(String ruta) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                if (estado != STATUS_COMMITTED) {
                    almacen.borrar(ruta);
                }
            }
        });
    }

    static String huella(byte[] contenido) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible", e);
        }
    }
}
