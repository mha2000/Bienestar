package cl.mineduc.bienestar.acceso.internal;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Reglas de la contraseña nueva (RN-047 y D-P3-5). Devuelve los mensajes por campo, para mostrarlos junto a cada
 * uno.
 */
final class ReglasClave {

    static final int LARGO_MINIMO = 12;
    static final int LARGO_MAXIMO = 64;
    /** bcrypt solo usa los primeros 72 bytes. */
    static final int BYTES_MAXIMOS = 72;

    static final String CAMPO_NUEVA = "nueva";
    static final String CAMPO_CONFIRMACION = "confirmacion";

    private ReglasClave() {
    }

    /**
     * @param esLaTemporal dice si la nueva es igual a la contraseña temporal vigente
     * @return mensajes por campo; vacío si la contraseña cumple
     */
    static Map<String, String> validar(String nueva, String confirmacion, Predicate<String> esLaTemporal) {
        Map<String, String> errores = new LinkedHashMap<>();
        String texto = nueva == null ? "" : nueva;
        if (texto.length() < LARGO_MINIMO) {
            errores.put(CAMPO_NUEVA, "La contraseña debe tener al menos 12 caracteres");
        } else if (texto.length() > LARGO_MAXIMO) {
            errores.put(CAMPO_NUEVA, "La contraseña admite hasta 64 caracteres");
        } else if (texto.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS) {
            errores.put(CAMPO_NUEVA, "La contraseña es demasiado larga");
        } else if (esLaTemporal.test(texto)) {
            errores.put(CAMPO_NUEVA, "La nueva contraseña debe ser distinta de la temporal");
        }
        if (!texto.equals(confirmacion)) {
            errores.put(CAMPO_CONFIRMACION, "Las contraseñas no coinciden");
        }
        return errores;
    }
}
