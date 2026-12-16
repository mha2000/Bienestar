package cl.mineduc.bienestar.persona;

/** Normalización de los textos que llegan de un formulario. */
final class Textos {

    private Textos() {
    }

    static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
