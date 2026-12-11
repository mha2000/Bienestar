package cl.mineduc.bienestar.documento.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.documento.ArchivoNoValidoException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

class ValidadorArchivoTest {

    private final ValidadorArchivo validador = new ValidadorArchivo(DataSize.ofMegabytes(10),
            List.of(ValidadorArchivo.PDF, ValidadorArchivo.JPEG, ValidadorArchivo.PNG));

    @Test
    @DisplayName("RF-CSJ-001: acepta PDF, JPEG y PNG detectados por su contenido")
    void aceptaTiposPermitidos() {
        assertThat(validador.validar(ArchivosDePrueba.pdf("acta"))).isEqualTo("application/pdf");
        assertThat(validador.validar(ArchivosDePrueba.jpeg())).isEqualTo("image/jpeg");
        assertThat(validador.validar(ArchivosDePrueba.png())).isEqualTo("image/png");
    }

    @Test
    @DisplayName("RF-CSJ-001: rechaza un archivo vacío")
    void rechazaVacio() {
        assertThatThrownBy(() -> validador.validar(new byte[0]))
                .isInstanceOf(ArchivoNoValidoException.class)
                .hasMessage("El archivo está vacío");
        assertThatThrownBy(() -> validador.validar(null)).isInstanceOf(ArchivoNoValidoException.class);
    }

    @Test
    @DisplayName("RF-CSJ-001: rechaza un archivo sobre el tamaño máximo")
    void rechazaSobreElMaximo() {
        ValidadorArchivo chico = new ValidadorArchivo(DataSize.ofKilobytes(1), List.of(ValidadorArchivo.PDF));

        assertThat(chico.validar(ArchivosDePrueba.pdfDeTamano(1024))).isEqualTo("application/pdf");
        assertThatThrownBy(() -> chico.validar(ArchivosDePrueba.pdfDeTamano(1025)))
                .isInstanceOf(ArchivoNoValidoException.class)
                .hasMessageContaining("tamaño máximo");
    }

    @Test
    @DisplayName("RF-CSJ-001: rechaza un tipo no permitido aunque el nombre diga .pdf")
    void rechazaTipoNoPermitido() {
        assertThatThrownBy(() -> validador.validar(ArchivosDePrueba.texto()))
                .isInstanceOf(ArchivoNoValidoException.class)
                .hasMessage("Tipo de archivo no permitido. Se aceptan: PDF, JPEG, PNG");
    }

    @Test
    @DisplayName("RF-CSJ-001: respeta la lista configurada de tipos")
    void respetaListaConfigurada() {
        ValidadorArchivo soloPdf = new ValidadorArchivo(DataSize.ofMegabytes(10), List.of(ValidadorArchivo.PDF));

        assertThatThrownBy(() -> soloPdf.validar(ArchivosDePrueba.png()))
                .isInstanceOf(ArchivoNoValidoException.class)
                .hasMessage("Tipo de archivo no permitido. Se aceptan: PDF");
        assertThatThrownBy(() -> soloPdf.validar(new byte[] {'%', 'P'})).isInstanceOf(ArchivoNoValidoException.class);
    }
}
