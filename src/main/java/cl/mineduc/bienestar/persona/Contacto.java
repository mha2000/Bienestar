package cl.mineduc.bienestar.persona;

/** A quién contactar por una persona (sección 10.4 del DRS). Los textos en blanco quedan nulos. */
public record Contacto(String nombre, String correo, String telefono) {

    public Contacto {
        nombre = Textos.limpiar(nombre);
        correo = Textos.limpiar(correo);
        telefono = Textos.limpiar(telefono);
    }

    /** Una fila en blanco del formulario: no se guarda. */
    public boolean vacio() {
        return nombre == null && correo == null && telefono == null;
    }
}
