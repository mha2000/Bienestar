package cl.mineduc.bienestar.documento;

import static cl.mineduc.bienestar.ConfiguracionPruebas.USUARIO_PRUEBA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.documento.internal.ArchivosDePrueba;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@PruebaIntegracion
@ComoUsuarioDePrueba
class DocumentosIT {

    private static final Path CARPETA = Path.of(PruebaIntegracion.DIRECTORIO_DOCUMENTOS);

    @Autowired
    Documentos documentos;

    @Autowired
    Auditoria auditoria;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TransactionTemplate transaccion;

    private static long nuevaSesion() {
        return ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
    }

    private static NuevoDocumento acta(long sesionId) {
        return new NuevoDocumento("ACTA_CONSEJO", "acta-firmada.pdf", "sesion", sesionId);
    }

    private static long archivosEnCarpeta() throws IOException {
        if (!Files.exists(CARPETA)) {
            return 0;
        }
        try (Stream<Path> archivos = Files.list(CARPETA)) {
            return archivos.count();
        }
    }

    @Test
    @DisplayName("RF-CSJ-001: adjunta el acta firmada y la descarga con el mismo contenido y huella")
    void adjuntaYDescarga() throws Exception {
        long sesionId = nuevaSesion();
        byte[] contenido = ArchivosDePrueba.pdf("acta de sesión inventada");

        DocumentoGuardado guardado = documentos.guardar(acta(sesionId), contenido);

        assertThat(guardado.mime()).isEqualTo("application/pdf");
        assertThat(guardado.tamano()).isEqualTo(contenido.length);
        assertThat(guardado.huella())
                .isEqualTo(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido)));
        assertThat(documentos.buscar(guardado.id())).contains(guardado);
        assertThat(documentos.listarPorEntidad("sesion", sesionId)).containsExactly(guardado);
        assertThat(documentos.leerContenido(guardado.id())).isEqualTo(contenido);
        Long creadoPor = jdbc.queryForObject(
                "select creado_por from documento.documento where id = ?", Long.class, guardado.id());
        assertThat(creadoPor).isEqualTo(USUARIO_PRUEBA);
    }

    @Test
    @DisplayName("RF-ACC-005: guardar, descargar y eliminar quedan auditados con el usuario")
    void operacionesAuditadas() {
        DocumentoGuardado guardado = documentos.guardar(acta(nuevaSesion()), ArchivosDePrueba.pdf("auditado"));
        documentos.leerContenido(guardado.id());
        documentos.eliminar(guardado.id());

        assertThat(auditoria.buscarPorEntidad("documento", guardado.id()))
                .allSatisfy(evento -> assertThat(evento.usuarioId()).isEqualTo(USUARIO_PRUEBA))
                .extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "DESCARGAR", "ELIMINAR");
        assertThat(auditoria.buscarPorEntidad("documento", guardado.id()).getFirst().despues())
                .containsEntry("huella", guardado.huella())
                .containsEntry("entidad", "sesion");
    }

    @Test
    @DisplayName("RN-032: eliminar es lógico; el documento deja de estar disponible y el archivo se conserva")
    void eliminarEsLogico() {
        long sesionId = nuevaSesion();
        DocumentoGuardado guardado = documentos.guardar(acta(sesionId), ArchivosDePrueba.png());
        String ruta = jdbc.queryForObject("select ruta from documento.documento where id = ?", String.class, guardado.id());

        documentos.eliminar(guardado.id());

        assertThat(documentos.buscar(guardado.id())).isEmpty();
        assertThat(documentos.listarPorEntidad("sesion", sesionId)).isEmpty();
        assertThatThrownBy(() -> documentos.leerContenido(guardado.id()))
                .isInstanceOf(DocumentoNoEncontradoException.class);
        assertThatThrownBy(() -> documentos.eliminar(guardado.id()))
                .isInstanceOf(DocumentoNoEncontradoException.class);
        assertThat(CARPETA.resolve(ruta)).exists();
        Long eliminadoPor = jdbc.queryForObject(
                "select eliminado_por from documento.documento where id = ?", Long.class, guardado.id());
        assertThat(eliminadoPor).isEqualTo(USUARIO_PRUEBA);
    }

    @Test
    @DisplayName("RF-CSJ-001: un archivo no permitido no deja fila ni archivo")
    void rechazaTipoNoPermitido() throws Exception {
        long sesionId = nuevaSesion();
        long antes = archivosEnCarpeta();

        assertThatThrownBy(() -> documentos.guardar(acta(sesionId), ArchivosDePrueba.texto()))
                .isInstanceOf(ArchivoNoValidoException.class);

        assertThat(documentos.listarPorEntidad("sesion", sesionId)).isEmpty();
        assertThat(archivosEnCarpeta()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Si la transacción se revierte, no queda fila, evento ni archivo")
    void reversaBorraElArchivo() throws Exception {
        long sesionId = nuevaSesion();
        long antes = archivosEnCarpeta();

        transaccion.executeWithoutResult(estado -> {
            documentos.guardar(acta(sesionId), ArchivosDePrueba.jpeg());
            estado.setRollbackOnly();
        });

        assertThat(documentos.listarPorEntidad("sesion", sesionId)).isEmpty();
        assertThat(archivosEnCarpeta()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Un documento inexistente no se encuentra")
    void inexistente() {
        assertThat(documentos.buscar(-1L)).isEmpty();
        assertThatThrownBy(() -> documentos.leerContenido(-1L))
                .isInstanceOf(DocumentoNoEncontradoException.class)
                .hasMessage("No existe el documento -1");
    }

    @Test
    @DisplayName("Si el archivo en disco cambió, la descarga falla y no entrega contenido alterado")
    void detectaArchivoAlterado() throws Exception {
        DocumentoGuardado guardado = documentos.guardar(acta(nuevaSesion()), ArchivosDePrueba.pdf("original"));
        String ruta = jdbc.queryForObject("select ruta from documento.documento where id = ?", String.class, guardado.id());
        Files.write(CARPETA.resolve(ruta), ArchivosDePrueba.pdf("alterado"));

        assertThatThrownBy(() -> documentos.leerContenido(guardado.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no coincide con su huella");
    }
}
