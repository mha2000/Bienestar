package cl.mineduc.bienestar.documento.internal;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/**
 * Almacenamiento en una carpeta local. Sirve para desarrollo y para una sola réplica; con varias réplicas
 * necesita una carpeta compartida.
 */
class AlmacenEnDisco implements AlmacenArchivos {

    private final Path base;

    AlmacenEnDisco(Path base) {
        this.base = base.toAbsolutePath().normalize();
    }

    @Override
    public String escribir(byte[] contenido) {
        String ruta = UUID.randomUUID().toString();
        try {
            Files.createDirectories(base);
            Files.write(resolver(ruta), contenido, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return ruta;
        } catch (IOException e) {
            throw new UncheckedIOException("No fue posible guardar el archivo", e);
        }
    }

    @Override
    public byte[] leer(String ruta) {
        try {
            return Files.readAllBytes(resolver(ruta));
        } catch (IOException e) {
            throw new UncheckedIOException("No fue posible leer el archivo", e);
        }
    }

    @Override
    public void borrar(String ruta) {
        try {
            Files.deleteIfExists(resolver(ruta));
        } catch (IOException e) {
            throw new UncheckedIOException("No fue posible borrar el archivo", e);
        }
    }

    /** Impide leer o escribir fuera de la carpeta base. */
    Path resolver(String ruta) {
        Path destino = base.resolve(ruta).normalize();
        if (!destino.startsWith(base) || destino.equals(base)) {
            throw new IllegalArgumentException("Ruta fuera del almacenamiento de documentos");
        }
        return destino;
    }
}
