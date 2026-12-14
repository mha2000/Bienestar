package cl.mineduc.bienestar.persona;

/**
 * Datos mínimos de una persona para registrarla o actualizarla (sección 10.4 del DRS).
 *
 * @param rut                 RUT validado
 * @param nombres             obligatorio, hasta 100 caracteres
 * @param apellidoPaterno     hasta 60 caracteres
 * @param apellidoMaterno     hasta 60 caracteres
 * @param correoInstitucional hasta 150 caracteres
 */
public record DatosPersona(Rut rut, String nombres, String apellidoPaterno, String apellidoMaterno,
        String correoInstitucional) {

    public DatosPersona {
        if (rut == null) {
            throw new IllegalArgumentException("El RUT es obligatorio");
        }
        nombres = texto(nombres, "Los nombres", 100, true);
        apellidoPaterno = texto(apellidoPaterno, "El apellido paterno", 60, false);
        apellidoMaterno = texto(apellidoMaterno, "El apellido materno", 60, false);
        correoInstitucional = texto(correoInstitucional, "El correo institucional", 150, false);
        if (correoInstitucional != null && !correoInstitucional.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("El correo institucional no es válido");
        }
    }

    private static String texto(String valor, String campo, int largo, boolean obligatorio) {
        String limpio = valor == null ? null : valor.strip();
        if (limpio == null || limpio.isEmpty()) {
            if (obligatorio) {
                throw new IllegalArgumentException("Debe ingresar " + campo.toLowerCase());
            }
            return null;
        }
        if (limpio.length() > largo) {
            throw new IllegalArgumentException(campo + " admite hasta " + largo + " caracteres");
        }
        return limpio;
    }

    /** Nombre completo para mostrar. */
    public String nombreCompleto() {
        StringBuilder nombre = new StringBuilder(nombres);
        if (apellidoPaterno != null) {
            nombre.append(' ').append(apellidoPaterno);
        }
        if (apellidoMaterno != null) {
            nombre.append(' ').append(apellidoMaterno);
        }
        return nombre.toString();
    }
}
