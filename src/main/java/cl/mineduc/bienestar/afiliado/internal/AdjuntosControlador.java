package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.AdjuntosServicio.Descarga;
import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Descarga de los adjuntos de una solicitud de incorporación (D-E2-P2-2). La dirección solo lleva id y clase. */
@Controller
class AdjuntosControlador {

    private final AdjuntosServicio servicio;

    AdjuntosControlador(AdjuntosServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/afiliados/solicitudes/{id}/adjuntos/{clase}")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public ResponseEntity<byte[]> descargar(@PathVariable long id, @PathVariable String clase) {
        Descarga descarga = servicio.descargar(id, clase(clase));
        // Siempre como descarga, nunca abierto dentro del sistema: el archivo lo subió otra persona
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(descarga.documento().nombre(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(descarga.documento().mime()))
                .body(descarga.contenido());
    }

    private static Adjunto clase(String valor) {
        for (Adjunto adjunto : Adjunto.values()) {
            if (adjunto.name().equals(valor)) {
                return adjunto;
            }
        }
        throw new NoSuchElementException("No existe la clase de adjunto " + valor);
    }
}
