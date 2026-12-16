package cl.mineduc.bienestar.persona;

/**
 * Dirección de una persona, particular o laboral (sección 10.4 del DRS). Los textos en blanco quedan nulos.
 *
 * @param comunaId id en el catálogo de comunas
 */
public record Direccion(String calle, Long comunaId, String telefono) {

    public Direccion {
        calle = Textos.limpiar(calle);
        telefono = Textos.limpiar(telefono);
    }

    /** Sin ningún dato: la persona no tiene esta dirección. */
    public static Direccion sinDatos() {
        return new Direccion(null, null, null);
    }

    public boolean vacia() {
        return calle == null && comunaId == null && telefono == null;
    }
}
