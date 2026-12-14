package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * RN-030: exporta la lista de usuarios filtrada, en el servidor, a CSV o Excel (D-P4-5). Los valores que Excel
 * podría ejecutar como fórmula se neutralizan (skill ux-ui) y cada exportación queda auditada.
 */
@Service
class ExportacionUsuarios {

    static final List<String> ENCABEZADOS = List.of("RUT", "Nombre", "Usuario", "Perfiles", "Estado");

    /** Archivo exportado. */
    record Archivo(String nombre, String tipo, byte[] contenido) {
    }

    private final ListadoUsuarios listado;
    private final Auditoria auditoria;

    ExportacionUsuarios(ListadoUsuarios listado, Auditoria auditoria) {
        this.listado = listado;
        this.auditoria = auditoria;
    }

    @Transactional
    public Archivo exportar(ListadoUsuarios.Filtro filtro, String formato) {
        List<List<String>> filas = listado.todas(filtro).stream()
                .map(f -> List.of(f.rutFormateado(), f.nombre(), f.login(), f.perfiles(), f.estado()))
                .toList();
        boolean excel = "xlsx".equals(formato);
        Archivo archivo = excel
                ? new Archivo("usuarios.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        excel(filas))
                : new Archivo("usuarios.csv", "text/csv; charset=UTF-8", csv(filas));

        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("formato", excel ? "xlsx" : "csv");
        detalle.put("filas", filas.size());
        detalle.put("filtros", filtros(filtro));
        auditoria.registrar(new NuevoEvento("acceso", ENTIDAD, null, "EXPORTAR", null, detalle));
        return archivo;
    }

    private static final String ENTIDAD = "usuario";

    /** Evita que Excel interprete un valor como fórmula (inyección CSV). */
    static String neutralizar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        char primero = valor.charAt(0);
        return primero == '=' || primero == '+' || primero == '-' || primero == '@' || primero == '\t'
                || primero == '\r' ? "'" + valor : valor;
    }

    /** CSV con BOM y punto y coma, como lo abre Excel en español. */
    static byte[] csv(List<List<String>> filas) {
        StringBuilder texto = new StringBuilder("﻿");
        texto.append(linea(ENCABEZADOS));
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

    static byte[] excel(List<List<String>> filas) {
        try (XSSFWorkbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("Usuarios");
            escribir(hoja.createRow(0), ENCABEZADOS);
            for (int i = 0; i < filas.size(); i++) {
                escribir(hoja.createRow(i + 1), filas.get(i));
            }
            for (int c = 0; c < ENCABEZADOS.size(); c++) {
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

    private static Map<String, Object> filtros(ListadoUsuarios.Filtro filtro) {
        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("rut", filtro.rut());
        filtros.put("texto", filtro.texto());
        filtros.put("perfil", filtro.perfil());
        filtros.put("estado", filtro.estado());
        return filtros;
    }
}
