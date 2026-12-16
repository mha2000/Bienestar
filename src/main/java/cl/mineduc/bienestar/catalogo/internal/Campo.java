package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.catalogo.Catalogo;
import java.util.Locale;
import java.util.Map;

/**
 * Campo de un catálogo, descrito en código (D-P6-4). Sus nombres de columna son los únicos identificadores que el
 * servicio genérico usa en el SQL.
 *
 * @param femenino   para el artículo de los mensajes: «la región», «el código»
 * @param largo      largo máximo de un {@link Tipo#TEXTO}, o valor máximo de un {@link Tipo#ENTERO}
 * @param opciones   valores permitidos de un campo {@link Tipo#OPCION}, con su nombre para mostrar
 * @param referencia catálogo al que apunta un campo {@link Tipo#REFERENCIA}
 * @param padre      la referencia es el nivel superior de una jerarquía (región de la provincia, provincia de la comuna)
 * @param mayusculas el texto se guarda en mayúsculas (S-1 de P6B, nemónico)
 */
record Campo(String columna, String etiqueta, boolean femenino, Tipo tipo, int largo, boolean obligatorio,
        Map<String, String> opciones, Catalogo referencia, boolean padre, boolean mayusculas) {

    /** ENTERO admite de 0 a {@code largo}; SINO es una casilla, que sin marcar vale «no». */
    enum Tipo {
        TEXTO, OPCION, REFERENCIA, ENTERO, SINO
    }

    static Campo texto(String columna, String etiqueta, boolean femenino, int largo, boolean obligatorio) {
        return new Campo(columna, etiqueta, femenino, Tipo.TEXTO, largo, obligatorio, Map.of(), null, false, false);
    }

    /** Texto que se guarda en mayúsculas, por ejemplo el nemónico. */
    static Campo mayusculas(String columna, String etiqueta, boolean femenino, int largo) {
        return new Campo(columna, etiqueta, femenino, Tipo.TEXTO, largo, true, Map.of(), null, false, true);
    }

    static Campo opcion(String columna, String etiqueta, boolean femenino, Map<String, String> opciones) {
        return new Campo(columna, etiqueta, femenino, Tipo.OPCION, 0, true, opciones, null, false, false);
    }

    static Campo referencia(String columna, String etiqueta, boolean femenino, Catalogo referencia,
            boolean obligatorio, boolean padre) {
        return new Campo(columna, etiqueta, femenino, Tipo.REFERENCIA, 0, obligatorio, Map.of(), referencia, padre,
                false);
    }

    /** Número entero de 0 a {@code maximo}. */
    static Campo entero(String columna, String etiqueta, boolean femenino, int maximo, boolean obligatorio) {
        return new Campo(columna, etiqueta, femenino, Tipo.ENTERO, maximo, obligatorio, Map.of(), null, false, false);
    }

    /** Casilla sí o no. */
    static Campo sino(String columna, String etiqueta, boolean femenino) {
        return new Campo(columna, etiqueta, femenino, Tipo.SINO, 0, false, Map.of(), null, false, false);
    }

    /** Por ejemplo «la región». */
    String conArticulo() {
        return (femenino ? "la " : "el ") + etiqueta.toLowerCase(Locale.ROOT);
    }

    /** Por ejemplo «La región». */
    String conArticuloMayuscula() {
        String texto = conArticulo();
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    String mensajeObligatorio() {
        return (tipo == Tipo.TEXTO || tipo == Tipo.ENTERO ? "Debe ingresar " : "Debe elegir ") + conArticulo();
    }

    /** Por ejemplo «La carencia debe ser un número entero entre 0 y 120». */
    String mensajeEntero() {
        return conArticuloMayuscula() + " debe ser un número entero entre 0 y " + largo;
    }

    String mensajeLargo() {
        return conArticuloMayuscula() + " admite hasta " + largo + " caracteres";
    }

    String mensajeInactivo() {
        return conArticuloMayuscula() + (femenino ? " elegida está inactiva" : " elegido está inactivo");
    }
}
