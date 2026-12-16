package cl.mineduc.bienestar.persona;

/** Antecedente de una persona que no se puede guardar; {@link #campo()} indica junto a qué campo va el mensaje. */
public class AntecedenteInvalidoException extends RuntimeException {

    private final String campo;

    public AntecedenteInvalidoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String campo() {
        return campo;
    }
}
