package cl.mineduc.bienestar.documento.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AlmacenEnDiscoTest {

    @TempDir
    Path carpeta;

    @Test
    @DisplayName("Escribe con un nombre generado, lee el mismo contenido y borra")
    void escribeLeeYBorra() {
        AlmacenEnDisco almacen = new AlmacenEnDisco(carpeta.resolve("sub"));
        byte[] contenido = ArchivosDePrueba.pdf("almacen");

        String ruta = almacen.escribir(contenido);

        assertThat(ruta).matches("[0-9a-f-]{36}");
        assertThat(almacen.leer(ruta)).isEqualTo(contenido);
        almacen.borrar(ruta);
        assertThat(Files.exists(carpeta.resolve("sub").resolve(ruta))).isFalse();
        almacen.borrar(ruta);
    }

    @Test
    @DisplayName("Nunca lee ni escribe fuera de la carpeta de documentos")
    void impideSalirDeLaCarpeta() {
        AlmacenEnDisco almacen = new AlmacenEnDisco(carpeta);

        assertThatIllegalArgumentException().isThrownBy(() -> almacen.leer("../fuera.pdf"));
        assertThatIllegalArgumentException().isThrownBy(() -> almacen.borrar(".."));
        assertThatIllegalArgumentException().isThrownBy(() -> almacen.resolver(""));
    }

    @Test
    @DisplayName("Informa cuando el archivo no existe o no se puede escribir")
    void erroresDeDisco() throws Exception {
        Path archivo = Files.writeString(carpeta.resolve("no-es-carpeta"), "x");
        AlmacenEnDisco sobreArchivo = new AlmacenEnDisco(archivo);
        AlmacenEnDisco almacen = new AlmacenEnDisco(carpeta);
        Files.createDirectory(carpeta.resolve("carpeta-con-contenido"));
        Files.writeString(carpeta.resolve("carpeta-con-contenido").resolve("a"), "x");

        assertThatThrownBy(() -> almacen.leer("inexistente")).isInstanceOf(UncheckedIOException.class);
        assertThatThrownBy(() -> sobreArchivo.escribir(new byte[] {1})).isInstanceOf(UncheckedIOException.class);
        assertThatThrownBy(() -> almacen.borrar("carpeta-con-contenido")).isInstanceOf(UncheckedIOException.class);
    }
}
