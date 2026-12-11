package cl.mineduc.bienestar.documento.internal;

import cl.mineduc.bienestar.documento.ArchivoNoValidoException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.util.unit.DataSize;

/** Valida tamaño y tipo de un archivo. El tipo se detecta por los primeros bytes, no por la extensión. */
class ValidadorArchivo {

    static final String PDF = "application/pdf";
    static final String JPEG = "image/jpeg";
    static final String PNG = "image/png";

    private static final byte[] FIRMA_PDF = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] FIRMA_JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] FIRMA_PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

    private static final Map<String, String> NOMBRES = Map.of(PDF, "PDF", JPEG, "JPEG", PNG, "PNG");

    private final DataSize tamanoMaximo;
    private final List<String> tiposPermitidos;

    ValidadorArchivo(DataSize tamanoMaximo, List<String> tiposPermitidos) {
        this.tamanoMaximo = tamanoMaximo;
        this.tiposPermitidos = List.copyOf(tiposPermitidos);
    }

    /**
     * @return el tipo MIME detectado
     * @throws ArchivoNoValidoException con un mensaje para el usuario
     */
    String validar(byte[] contenido) {
        if (contenido == null || contenido.length == 0) {
            throw new ArchivoNoValidoException("El archivo está vacío");
        }
        if (contenido.length > tamanoMaximo.toBytes()) {
            throw new ArchivoNoValidoException(
                    "El archivo supera el tamaño máximo de " + tamanoMaximo.toMegabytes() + " MB");
        }
        String mime = detectar(contenido);
        if (mime == null || !tiposPermitidos.contains(mime)) {
            throw new ArchivoNoValidoException("Tipo de archivo no permitido. Se aceptan: " + permitidos());
        }
        return mime;
    }

    private static String detectar(byte[] contenido) {
        if (empiezaCon(contenido, FIRMA_PDF)) {
            return PDF;
        }
        if (empiezaCon(contenido, FIRMA_JPEG)) {
            return JPEG;
        }
        if (empiezaCon(contenido, FIRMA_PNG)) {
            return PNG;
        }
        return null;
    }

    private static boolean empiezaCon(byte[] contenido, byte[] firma) {
        return contenido.length >= firma.length
                && Arrays.equals(contenido, 0, firma.length, firma, 0, firma.length);
    }

    private String permitidos() {
        return tiposPermitidos.stream().map(tipo -> NOMBRES.getOrDefault(tipo, tipo)).collect(Collectors.joining(", "));
    }
}
