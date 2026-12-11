package cl.mineduc.bienestar.auditoria;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Evento por registrar.
 *
 * @param modulo    módulo que lo genera, por ejemplo {@code documento}
 * @param entidad   tabla o entidad afectada
 * @param entidadId identificador de la entidad; nulo si no aplica
 * @param accion    en mayúsculas, por ejemplo {@code CREAR}, {@code MODIFICAR}, {@code ELIMINAR}
 * @param antes     valores anteriores; nulo en una creación
 * @param despues   valores nuevos; nulo en un borrado físico
 */
public record NuevoEvento(
        String modulo,
        String entidad,
        Long entidadId,
        String accion,
        Map<String, Object> antes,
        Map<String, Object> despues) {

    private static final Pattern ACCION = Pattern.compile("[A-Z_]{1,20}");

    /**
     * Campos con estos nombres no pueden llevar texto: contraseñas, hashes, tokens ni secretos nunca quedan en la
     * auditoría. Se permiten indicadores sin secreto, como {@code debeCambiarClave = true}.
     */
    private static final List<String> CLAVES_PROHIBIDAS =
            List.of("clave", "contrasena", "contraseña", "password", "token", "hash", "secret");

    public NuevoEvento {
        exigirTexto(modulo, "modulo", 20);
        exigirTexto(entidad, "entidad", 60);
        if (accion == null || !ACCION.matcher(accion).matches()) {
            throw new IllegalArgumentException("accion debe tener de 1 a 20 letras mayúsculas o guiones bajos");
        }
        antes = copiar(antes);
        despues = copiar(despues);
    }

    public static NuevoEvento creacion(String modulo, String entidad, long entidadId, Map<String, Object> valores) {
        return new NuevoEvento(modulo, entidad, entidadId, "CREAR", null, valores);
    }

    private static void exigirTexto(String valor, String nombre, int largoMaximo) {
        if (valor == null || valor.isBlank() || valor.length() > largoMaximo) {
            throw new IllegalArgumentException(nombre + " es obligatorio y admite hasta " + largoMaximo + " caracteres");
        }
    }

    private static Map<String, Object> copiar(Map<String, Object> valores) {
        if (valores == null) {
            return null;
        }
        revisarClaves(valores);
        return Collections.unmodifiableMap(new LinkedHashMap<>(valores));
    }

    private static void revisarClaves(Object valor) {
        if (valor instanceof Map<?, ?> mapa) {
            for (Map.Entry<?, ?> entrada : mapa.entrySet()) {
                String clave = String.valueOf(entrada.getKey()).toLowerCase(Locale.ROOT);
                if (CLAVES_PROHIBIDAS.stream().anyMatch(clave::contains) && esSecretoPosible(entrada.getValue())) {
                    throw new IllegalArgumentException("La auditoría no admite el campo sensible " + entrada.getKey());
                }
                revisarClaves(entrada.getValue());
            }
        } else if (valor instanceof Collection<?> lista) {
            lista.forEach(NuevoEvento::revisarClaves);
        }
    }

    private static boolean esSecretoPosible(Object valor) {
        return valor instanceof CharSequence || valor instanceof char[] || valor instanceof byte[];
    }
}
