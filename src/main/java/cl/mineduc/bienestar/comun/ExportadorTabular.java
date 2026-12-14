package cl.mineduc.bienestar.comun;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Exporta una tabla a CSV o Excel (RN-030). Los valores que Excel podría ejecutar como fórmula se neutralizan
 * (skill ux-ui). Cada módulo decide quién exporta y audita la exportación.
 */
public final class ExportadorTabular {

    /** Formato pedido en la pantalla: {@code xlsx} o, por omisión, {@code csv}. */
    public enum Formato {
        CSV, EXCEL;

        public static Formato de(String valor) {
            return "xlsx".equals(valor) ? EXCEL : CSV;
        }

        public String extension() {
            return this == EXCEL ? "xlsx" : "csv";
        }
    }

    /** Archivo exportado. */
    public record Archivo(String nombre, String tipo, byte[] contenido) {
    }

    private ExportadorTabular() {
    }

    /**
     * @param nombreBase nombre del archivo sin extensión, por ejemplo {@code usuarios}
     * @param hoja       nombre de la hoja de Excel
     */
    public static Archivo exportar(String nombreBase, String hoja, List<String> encabezados,
            List<List<String>> filas, Formato formato) {
        return formato == Formato.EXCEL
                ? new Archivo(nombreBase + ".xlsx",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        excel(hoja, encabezados, filas))
                : new Archivo(nombreBase + ".csv", "text/csv; charset=UTF-8", csv(encabezados, filas));
    }

    /** Evita que Excel interprete un valor como fórmula (inyección CSV). */
    public static String neutralizar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        char primero = valor.charAt(0);
        return primero == '=' || primero == '+' || primero == '-' || primero == '@' || primero == '\t'
                || primero == '\r' ? "'" + valor : valor;
    }

    /** CSV con BOM y punto y coma, como lo abre Excel en español. */
    static byte[] csv(List<String> encabezados, List<List<String>> filas) {
        StringBuilder texto = new StringBuilder("\uFEFF");
        texto.append(linea(encabezados));
        filas.forEach(f -> texto.append(linea(f)));
        return texto.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String linea(List<String> valores) {
        StringBuilder linea = new StringBuilder();
        for (int i = 0; i < valores.size(); i++) {
            if (i > 0) {
                linea.append(';');
            }
            linea.append('"').append(neutralizar(valores.get(i)).replace("\"", "\"\"")).append('"');
        }
        return linea.append("\r\n").toString();
    }

    static byte[] excel(String nombreHoja, List<String> encabezados, List<List<String>> filas) {
        try (XSSFWorkbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet(nombreHoja);
            escribir(hoja.createRow(0), encabezados);
            for (int i = 0; i < filas.size(); i++) {
                escribir(hoja.createRow(i + 1), filas.get(i));
            }
            for (int c = 0; c < encabezados.size(); c++) {
                hoja.autoSizeColumn(c);
            }
            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No fue posible generar el archivo Excel", e);
        }
    }

    private static void escribir(Row fila, List<String> valores) {
        for (int c = 0; c < valores.size(); c++) {
            fila.createCell(c).setCellValue(neutralizar(valores.get(c)));
        }
    }
}
