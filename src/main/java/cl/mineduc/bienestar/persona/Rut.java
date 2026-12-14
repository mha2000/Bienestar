package cl.mineduc.bienestar.persona;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RUT chileno con dígito verificador válido (RNF-017). Se guarda normalizado, sin puntos y con guion
 * ({@code 12345678-5}), y se muestra con puntos ({@code 12.345.678-5}).
 *
 * @param valor RUT normalizado
 */
public record Rut(String valor) {

    private static final Pattern FORMATO = Pattern.compile("^(\\d{1,8})-?([\\dK])$");
    /** Al leer se ignoran los ceros a la izquierda. */
    private static final Pattern ESCRITO = Pattern.compile("^0*(\\d{1,8})-?([\\dK])$");

    public Rut {
        if (valor == null || !FORMATO.matcher(valor).matches() || !valor.contains("-")) {
            throw new RutInvalidoException();
        }
    }

    /**
     * Valida y normaliza un RUT escrito con o sin puntos, guion o espacios.
     *
     * @throws RutInvalidoException si el formato o el dígito verificador no son válidos
     */
    public static Rut de(String texto) {
        if (texto == null) {
            throw new RutInvalidoException();
        }
        String limpio = texto.replace(".", "").replace(" ", "").toUpperCase();
        Matcher partes = ESCRITO.matcher(limpio);
        if (!partes.matches()) {
            throw new RutInvalidoException();
        }
        String cuerpo = partes.group(1);
        String digito = partes.group(2);
        if (!digito.equals(digitoVerificador(cuerpo))) {
            throw new RutInvalidoException();
        }
        return new Rut(cuerpo + "-" + digito);
    }

    /** Dígito verificador por módulo 11. */
    static String digitoVerificador(String cuerpo) {
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.digit(cuerpo.charAt(i), 10) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - suma % 11;
        return resto == 11 ? "0" : resto == 10 ? "K" : String.valueOf(resto);
    }

    /** Con puntos de miles, para mostrar. */
    public String formateado() {
        String[] partes = valor.split("-");
        StringBuilder cuerpo = new StringBuilder(partes[0]);
        for (int i = cuerpo.length() - 3; i > 0; i -= 3) {
            cuerpo.insert(i, '.');
        }
        return cuerpo + "-" + partes[1];
    }

    @Override
    public String toString() {
        return valor;
    }
}
