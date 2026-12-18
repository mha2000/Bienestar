package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.Contacto;
import cl.mineduc.bienestar.persona.Direccion;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Traduce entre los campos del formulario de la ficha (PT-07) y {@link DatosFicha}. */
final class FormularioFicha {

    /** Tope de filas de contacto que se leen de un envío; persona valida el máximo real. */
    private static final int FILAS_MAXIMAS = 40;
    private static final String FECHA_INVALIDA = "La fecha no es válida";

    private FormularioFicha() {
    }

    /** Los valores guardados, como texto de formulario. */
    static Map<String, String> valores(DatosFicha datos) {
        Map<String, String> v = new HashMap<>();
        poner(v, "nombres", datos.nombres());
        poner(v, "apellido_paterno", datos.apellidoPaterno());
        poner(v, "apellido_materno", datos.apellidoMaterno());
        poner(v, "correo_institucional", datos.correoInstitucional());
        Antecedentes p = datos.antecedentes();
        poner(v, "fecha_nacimiento", p.fechaNacimiento());
        poner(v, "sexo", p.sexo());
        poner(v, "correo_personal", p.correoPersonal());
        direccion(v, "particular", p.particular());
        direccion(v, "laboral", p.laboral());
        for (int i = 0; i < p.contactos().size(); i++) {
            Contacto contacto = p.contactos().get(i);
            poner(v, "contacto_" + i + "_nombre", contacto.nombre());
            poner(v, "contacto_" + i + "_correo", contacto.correo());
            poner(v, "contacto_" + i + "_telefono", contacto.telefono());
        }
        DatosAfiliacion a = datos.afiliacion();
        if (a != null) {
            poner(v, "estado_civil", a.estadoCivil());
            poner(v, "situacion_laboral", a.situacionLaboral());
            poner(v, "calidad_juridica", a.calidadJuridica());
            poner(v, "institucion_id", a.institucionId());
            poner(v, "unidad_id", a.unidadId());
            poner(v, "programa_id", a.programaId());
            poner(v, "escalafon", a.escalafon());
            poner(v, "grado", a.grado());
            poner(v, "asignacion_profesional", a.asignacionProfesional());
            poner(v, "rol_mineduc", a.rolMineduc());
            poner(v, "sub_rol", a.subRol());
            poner(v, "destacado_en", a.destacadoEn());
            poner(v, "fecha_ingreso_institucion", a.fechaIngresoInstitucion());
            poner(v, "fecha_afiliacion", a.fechaAfiliacion());
            poner(v, "fecha_continuidad", a.fechaContinuidad());
            poner(v, "afiliado_antes_de_jubilar", a.afiliadoAntesDeJubilar());
            poner(v, "institucion_previsional_id", a.institucionPrevisionalId());
            poner(v, "institucion_salud_id", a.institucionSaludId());
        }
        return v;
    }

    /**
     * Lee lo enviado por el formulario. Las filas de contacto conservan su posición, también las que vienen en blanco,
     * para que un error de persona se muestre junto a la fila correcta.
     *
     * @throws AfiliadoInvalidoException si un número o una fecha no se pueden leer
     */
    static DatosFicha leer(Map<String, String> v) {
        List<Contacto> contactos = new ArrayList<>();
        for (int i = 0; i < FILAS_MAXIMAS && v.containsKey("contacto_" + i + "_nombre"); i++) {
            contactos.add(new Contacto(v.get("contacto_" + i + "_nombre"), v.get("contacto_" + i + "_correo"),
                    v.get("contacto_" + i + "_telefono")));
        }
        Antecedentes antecedentes = new Antecedentes(fecha(v, "fecha_nacimiento"), v.get("sexo"),
                v.get("correo_personal"), direccion(v, "particular"), direccion(v, "laboral"), contactos);
        DatosAfiliacion afiliacion = new DatosAfiliacion(v.get("estado_civil"), v.get("situacion_laboral"),
                v.get("calidad_juridica"), id(v, "institucion_id", "Debe elegir la institución"),
                id(v, "unidad_id", "Debe elegir la unidad"), id(v, "programa_id", "Debe elegir el programa"),
                v.get("escalafon"), grado(v), siNo(v, "asignacion_profesional"), v.get("rol_mineduc"), v.get("sub_rol"),
                v.get("destacado_en"), fecha(v, "fecha_ingreso_institucion"), fecha(v, "fecha_afiliacion"),
                fecha(v, "fecha_continuidad"), siNo(v, "afiliado_antes_de_jubilar"),
                id(v, "institucion_previsional_id", "Debe elegir la AFP o el IPS"),
                id(v, "institucion_salud_id", "Debe elegir Fonasa o la Isapre"));
        return new DatosFicha(v.get("nombres"), v.get("apellido_paterno"), v.get("apellido_materno"),
                v.get("correo_institucional"), antecedentes, afiliacion);
    }

    private static void direccion(Map<String, String> v, String tipo, Direccion direccion) {
        poner(v, tipo + "_calle", direccion.calle());
        poner(v, tipo + "_comuna", direccion.comunaId());
        poner(v, tipo + "_telefono", direccion.telefono());
    }

    private static Direccion direccion(Map<String, String> v, String tipo) {
        return new Direccion(v.get(tipo + "_calle"), id(v, tipo + "_comuna", "Debe elegir la comuna"),
                v.get(tipo + "_telefono"));
    }

    private static void poner(Map<String, String> v, String campo, Object valor) {
        if (valor != null) {
            v.put(campo, valor.toString());
        }
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static LocalDate fecha(Map<String, String> v, String campo) {
        String texto = v.get(campo);
        if (vacio(texto)) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            throw new AfiliadoInvalidoException(campo, FECHA_INVALIDA);
        }
    }

    private static Long id(Map<String, String> v, String campo, String mensaje) {
        String texto = v.get(campo);
        if (vacio(texto)) {
            return null;
        }
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException e) {
            throw new AfiliadoInvalidoException(campo, mensaje);
        }
    }

    private static Integer grado(Map<String, String> v) {
        String texto = v.get("grado");
        if (vacio(texto)) {
            return null;
        }
        try {
            return Integer.valueOf(texto.strip());
        } catch (NumberFormatException e) {
            throw new AfiliadoInvalidoException("grado", "El grado debe estar entre 1 y 99");
        }
    }

    /** «true», «false» o sin dato. */
    private static Boolean siNo(Map<String, String> v, String campo) {
        String texto = v.get(campo);
        return "true".equals(texto) ? Boolean.TRUE : "false".equals(texto) ? Boolean.FALSE : null;
    }
}
