package cl.mineduc.bienestar.consejo.internal;

/** Dato no válido de una sesión o un acuerdo; {@code campo} indica junto a qué campo se muestra el mensaje. */
class ConsejoInvalidoException extends RuntimeException {

    private final String campo;

    ConsejoInvalidoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    String campo() {
        return campo;
    }
}
