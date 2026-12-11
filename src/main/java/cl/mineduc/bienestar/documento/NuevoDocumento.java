package cl.mineduc.bienestar.documento;

/**
 * Datos de un documento por guardar.
 *
 * @param tipo      clase de documento, por ejemplo {@code ACTA_CONSEJO}
 * @param nombre    nombre original del archivo; solo se muestra, nunca se usa como ruta
 * @param entidad   entidad a la que pertenece, por ejemplo {@code sesion}
 * @param entidadId identificador de esa entidad
 */
public record NuevoDocumento(String tipo, String nombre, String entidad, long entidadId) {

    public NuevoDocumento {
        exigirTexto(tipo, "tipo", 30);
        exigirTexto(nombre, "nombre", 200);
        exigirTexto(entidad, "entidad", 60);
    }

    private static void exigirTexto(String valor, String campo, int largoMaximo) {
        if (valor == null || valor.isBlank() || valor.length() > largoMaximo) {
            throw new IllegalArgumentException(campo + " es obligatorio y admite hasta " + largoMaximo + " caracteres");
        }
    }
}
