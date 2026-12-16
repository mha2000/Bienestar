package cl.mineduc.bienestar.catalogo.internal;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Fechas, montos y porcentajes de las pantallas de reglas y parámetros: se leen como los escribe una persona en
 * Chile («$ 5.000», «50,5», «01-07-2027») y se muestran igual.
 */
final class Formatos {

    static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private Formatos() {
    }

    static LocalDate hoy() {
        return LocalDate.now(ZONA);
    }

    static String fecha(LocalDate fecha) {
        return fecha == null ? "" : FECHA.format(fecha);
    }

    /** «$ 5.000»; vacío si no hay monto. */
    static String pesos(BigDecimal monto) {
        return monto == null ? "" : "$ " + entero(monto);
    }

    /** «5.000», con punto de miles. */
    static String entero(BigDecimal monto) {
        DecimalFormat formato = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.of("es", "CL")));
        return formato.format(monto.setScale(0, RoundingMode.HALF_UP));
    }

    /** «50» o «50,5»: sin ceros de más y con coma decimal. */
    static String numero(BigDecimal valor) {
        return valor == null ? "" : valor.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    /** Fecha del formulario: aaaa-mm-dd (campo de fecha) o dd-mm-aaaa. Vacío es nulo. */
    static LocalDate leerFecha(String campo, String texto, String mensaje) {
        if (vacio(texto)) {
            return null;
        }
        String t = texto.strip();
        try {
            return t.matches("\\d{4}-\\d{2}-\\d{2}") ? LocalDate.parse(t) : LocalDate.parse(t, FECHA);
        } catch (DateTimeParseException e) {
            throw new CatalogoInvalidoException(campo, mensaje);
        }
    }

    /** Monto en pesos, sin decimales; admite «$» y punto de miles. Vacío es nulo. */
    static BigDecimal leerPesos(String campo, String texto) {
        if (vacio(texto)) {
            return null;
        }
        String t = texto.replace("$", "").replace(" ", "").replace(".", "").strip();
        if (!t.matches("-?\\d{1,12}")) {
            throw new CatalogoInvalidoException(campo, "Ingrese un monto en pesos, sin decimales");
        }
        BigDecimal monto = new BigDecimal(new BigInteger(t));
        if (monto.signum() < 0) {
            throw new CatalogoInvalidoException(campo, "Los montos no pueden ser negativos");
        }
        return monto;
    }

    /**
     * Número decimal: con coma, el punto es separador de miles («1.500,25»); sin coma, el punto es decimal. Vacío es
     * nulo.
     */
    static BigDecimal leerDecimal(String campo, String texto, String mensaje) {
        if (vacio(texto)) {
            return null;
        }
        String t = texto.replace("%", "").replace(" ", "").strip();
        if (t.contains(",")) {
            t = t.replace(".", "").replace(',', '.');
        }
        try {
            return new BigDecimal(t);
        } catch (NumberFormatException e) {
            throw new CatalogoInvalidoException(campo, mensaje);
        }
    }

    /** Identificador elegido en una lista; vacío es nulo. */
    static Long leerId(String campo, String texto, String mensaje) {
        if (vacio(texto)) {
            return null;
        }
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException e) {
            throw new CatalogoInvalidoException(campo, mensaje);
        }
    }

    static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }
}
