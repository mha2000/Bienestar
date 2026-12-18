package cl.mineduc.bienestar.afiliado.internal;

/** Dato de un afiliado que no se puede guardar; {@link #campo()} indica junto a qué campo va el mensaje. */
class AfiliadoInvalidoException extends RuntimeException {

    private final String campo;

    AfiliadoInvalidoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    String campo() {
        return campo;
    }
}
