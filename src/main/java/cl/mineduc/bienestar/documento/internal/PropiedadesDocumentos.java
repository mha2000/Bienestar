package cl.mineduc.bienestar.documento.internal;

import java.nio.file.Path;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * Configuración de adjuntos (D-P2-1 y D-P2-2).
 *
 * @param directorio      carpeta del almacenamiento en disco
 * @param tamanoMaximo    tamaño máximo de un archivo
 * @param tiposPermitidos tipos MIME aceptados, detectados por el contenido
 */
@ConfigurationProperties("bienestar.documentos")
public record PropiedadesDocumentos(Path directorio, DataSize tamanoMaximo, List<String> tiposPermitidos) {
}
