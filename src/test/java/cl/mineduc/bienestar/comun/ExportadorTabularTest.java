package cl.mineduc.bienestar.comun;

import static org.assertj.core.api.Assertions.assertThat;

import cl.mineduc.bienestar.comun.ExportadorTabular.Archivo;
import cl.mineduc.bienestar.comun.ExportadorTabular.Formato;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ExportadorTabularTest {

    private static final List<String> ENCABEZADOS = List.of("Nombre", "Detalle");
    private static final List<List<String>> FILAS = List.of(List.of("Uno", "dice \"hola\""), List.of("=1+1", "@x"));

    @Test
    @DisplayName("RN-030: neutraliza los valores que empiezan con =, +, -, @ o tabulador")
    void neutralizar() {
        assertThat(List.of("=1", "+1", "-1", "@a", "\tx", "\rx", "texto", "", "a=b"))
                .map(ExportadorTabular::neutralizar)
                .containsExactly("'=1", "'+1", "'-1", "'@a", "'\tx", "'\rx", "texto", "", "a=b");
        assertThat(ExportadorTabular.neutralizar(null)).isEmpty();
    }

    @Test
    @DisplayName("RN-030: CSV con BOM, punto y coma, comillas dobladas y valores neutralizados")
    void csv() {
        Archivo archivo = ExportadorTabular.exportar("prueba", "Hoja", ENCABEZADOS, FILAS, Formato.de("csv"));

        assertThat(archivo.nombre()).isEqualTo("prueba.csv");
        assertThat(archivo.tipo()).startsWith("text/csv");
        assertThat(new String(archivo.contenido(), StandardCharsets.UTF_8)).isEqualTo(
                "\uFEFF\"Nombre\";\"Detalle\"\r\n\"Uno\";\"dice \"\"hola\"\"\"\r\n\"'=1+1\";\"'@x\"\r\n");
    }

    @Test
    @DisplayName("RN-030: Excel con encabezados en la primera fila y la hoja indicada")
    void excel() throws IOException {
        Archivo archivo = ExportadorTabular.exportar("prueba", "Hoja", ENCABEZADOS, FILAS, Formato.de("xlsx"));

        assertThat(archivo.nombre()).isEqualTo("prueba.xlsx");
        assertThat(Formato.EXCEL.extension()).isEqualTo("xlsx");
        assertThat(Formato.de(null)).isEqualTo(Formato.CSV);
        try (XSSFWorkbook libro = new XSSFWorkbook(new ByteArrayInputStream(archivo.contenido()))) {
            assertThat(libro.getSheet("Hoja").getRow(0).getCell(1).getStringCellValue()).isEqualTo("Detalle");
            assertThat(libro.getSheet("Hoja").getRow(2).getCell(0).getStringCellValue()).isEqualTo("'=1+1");
        }
    }
}
