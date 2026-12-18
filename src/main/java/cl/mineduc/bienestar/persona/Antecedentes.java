package cl.mineduc.bienestar.persona;

import java.time.LocalDate;
import java.util.List;

/**
 * Antecedentes personales de una persona, además de su identificación (RF-AFI-002): nacimiento, sexo, correo personal,
 * direcciones y contactos. Se leen y se guardan completos; lo que viene vacío queda sin dato.
 *
 * @param sexo      F o M
 * @param contactos las filas en blanco se descartan al guardar
 */
public record Antecedentes(LocalDate fechaNacimiento, String sexo, String correoPersonal, Direccion particular,
        Direccion laboral, List<Contacto> contactos) {

    public Antecedentes {
        sexo = Textos.limpiar(sexo);
        correoPersonal = Textos.limpiar(correoPersonal);
        particular = particular == null ? Direccion.sinDatos() : particular;
        laboral = laboral == null ? Direccion.sinDatos() : laboral;
        contactos = contactos == null ? List.of() : List.copyOf(contactos);
    }

    public static Antecedentes sinDatos() {
        return new Antecedentes(null, null, null, null, null, null);
    }
}
