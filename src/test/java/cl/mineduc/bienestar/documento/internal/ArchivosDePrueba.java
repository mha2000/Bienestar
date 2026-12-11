package cl.mineduc.bienestar.documento.internal;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Contenidos inventados con la firma de cada tipo; no son documentos reales. */
public final class ArchivosDePrueba {

    private ArchivosDePrueba() {
    }

    public static byte[] pdf(String texto) {
        return ("%PDF-1.7\n% documento inventado: " + texto + "\n%%EOF").getBytes(StandardCharsets.US_ASCII);
    }

    public static byte[] png() {
        return new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    }

    public static byte[] jpeg() {
        return new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};
    }

    public static byte[] texto() {
        return "texto plano inventado".getBytes(StandardCharsets.UTF_8);
    }

    public static byte[] pdfDeTamano(int bytes) {
        byte[] contenido = Arrays.copyOf(pdf("relleno"), bytes);
        Arrays.fill(contenido, pdf("relleno").length, bytes, (byte) ' ');
        return contenido;
    }
}
