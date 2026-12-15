package cl.mineduc.bienestar.catalogo.internal;

/** Dato no válido de un catálogo; {@code campo} indica junto a qué campo se muestra el mensaje. */
class CatalogoInvalidoException extends RuntimeException {

    private final String campo;

    CatalogoInvalidoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    String campo() {
        return campo;
    }
}
