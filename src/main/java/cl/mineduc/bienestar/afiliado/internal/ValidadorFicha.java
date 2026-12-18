package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.persona.Antecedentes;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Validaciones de la ficha que dependen del afiliado: obligatorios (S-1), listas, catálogos vigentes y fechas (sección
 * 10.9 del DRS). Lo propio de los antecedentes (correos, direcciones, contactos) lo valida persona.
 */
@Component
class ValidadorFicha {

    static final Set<String> ESTADOS_CIVILES = Set.of("SOLTERO", "CASADO", "VIUDO", "OTRO");
    static final Set<String> SITUACIONES = Set.of("ACTIVO", "JUBILADO");
    static final Set<String> CALIDADES = Set.of("PLANTA", "CONTRATA");
    static final Set<String> ESCALAFONES = Set.of("DIRECTIVO", "PROFESIONAL", "TECNICO", "ADMINISTRATIVO", "AUXILIAR");

    static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final LocalDate FECHA_MINIMA = LocalDate.of(1900, 1, 1);
    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final Catalogos catalogos;

    ValidadorFicha(Catalogos catalogos) {
        this.catalogos = catalogos;
    }

    /**
     * @param actual la afiliación guardada, para conservar valores de catálogo que se desactivaron después (D-P6-3);
     *               nula en un registro nuevo
     * @throws AfiliadoInvalidoException con el primer dato que no se puede guardar
     */
    void validar(DatosFicha datos, DatosAfiliacion actual) {
        obligatorio("nombres", datos.nombres(), "Debe ingresar los nombres");
        largo("nombres", "Los nombres admiten", datos.nombres(), 100);
        obligatorio("apellido_paterno", datos.apellidoPaterno(), "Debe ingresar el apellido paterno");
        largo("apellido_paterno", "El apellido paterno admite", datos.apellidoPaterno(), 60);
        largo("apellido_materno", "El apellido materno admite", datos.apellidoMaterno(), 60);
        if (datos.correoInstitucional() != null) {
            largo("correo_institucional", "El correo institucional admite", datos.correoInstitucional(), 150);
            if (!CORREO.matcher(datos.correoInstitucional()).matches()) {
                throw new AfiliadoInvalidoException("correo_institucional", "El correo institucional no es válido");
            }
        }
        Antecedentes antecedentes = datos.antecedentes();
        obligatorio("fecha_nacimiento", antecedentes.fechaNacimiento(), "Debe ingresar la fecha de nacimiento");
        obligatorio("sexo", antecedentes.sexo(), "Debe elegir el sexo");

        DatosAfiliacion a = datos.afiliacion();
        lista("estado_civil", a.estadoCivil(), ESTADOS_CIVILES, "Debe elegir el estado civil");
        obligatorio("situacion_laboral", a.situacionLaboral(), "Debe elegir la situación laboral");
        lista("situacion_laboral", a.situacionLaboral(), SITUACIONES, "Debe elegir la situación laboral");
        if ("HONORARIOS".equals(a.calidadJuridica())) {
            throw new AfiliadoInvalidoException("calidad_juridica", "Las personas a honorarios no pueden afiliarse");
        }
        lista("calidad_juridica", a.calidadJuridica(), CALIDADES, "Debe elegir la calidad jurídica");
        if ("ACTIVO".equals(a.situacionLaboral())) {
            obligatorio("calidad_juridica", a.calidadJuridica(), "Debe elegir la calidad jurídica");
        }
        lista("escalafon", a.escalafon(), ESCALAFONES, "Debe elegir el escalafón");
        if (a.grado() != null && (a.grado() < 1 || a.grado() > 99)) {
            throw new AfiliadoInvalidoException("grado", "El grado debe estar entre 1 y 99");
        }
        largo("rol_mineduc", "El rol admite", a.rolMineduc(), 15);
        largo("sub_rol", "El subrol admite", a.subRol(), 10);
        largo("destacado_en", "«Destacado en» admite", a.destacadoEn(), 254);

        obligatorio("institucion_id", a.institucionId(), "Debe elegir la institución");
        catalogo("institucion_id", Catalogo.INSTITUCION, a.institucionId(), actual == null ? null : actual.institucionId(),
                "Debe elegir la institución", "La institución elegida está inactiva");
        catalogo("unidad_id", Catalogo.UNIDAD, a.unidadId(), actual == null ? null : actual.unidadId(),
                "Debe elegir la unidad", "La unidad elegida está inactiva");
        catalogo("programa_id", Catalogo.PROGRAMA, a.programaId(), actual == null ? null : actual.programaId(),
                "Debe elegir el programa", "El programa elegido está inactivo");
        catalogo("institucion_previsional_id", Catalogo.PREVISION, a.institucionPrevisionalId(),
                actual == null ? null : actual.institucionPrevisionalId(), "Debe elegir la AFP o el IPS",
                "La institución previsional elegida está inactiva");
        catalogo("institucion_salud_id", Catalogo.SALUD, a.institucionSaludId(),
                actual == null ? null : actual.institucionSaludId(), "Debe elegir Fonasa o la Isapre",
                "La institución de salud elegida está inactiva");

        obligatorio("fecha_afiliacion", a.fechaAfiliacion(), "Debe ingresar la fecha de afiliación");
        fecha("fecha_afiliacion", a.fechaAfiliacion());
        fecha("fecha_ingreso_institucion", a.fechaIngresoInstitucion());
        fecha("fecha_continuidad", a.fechaContinuidad());
    }

    private void catalogo(String campo, Catalogo catalogo, Long id, Long anterior, String noExiste, String inactivo) {
        if (id == null) {
            return;
        }
        ValorCatalogo valor = catalogos.buscar(catalogo, id)
                .orElseThrow(() -> new AfiliadoInvalidoException(campo, noExiste));
        if (!valor.activo() && !Objects.equals(id, anterior)) {
            throw new AfiliadoInvalidoException(campo, inactivo);
        }
    }

    private static void obligatorio(String campo, Object valor, String mensaje) {
        if (valor == null) {
            throw new AfiliadoInvalidoException(campo, mensaje);
        }
    }

    private static void lista(String campo, String valor, Set<String> permitidos, String mensaje) {
        if (valor != null && !permitidos.contains(valor)) {
            throw new AfiliadoInvalidoException(campo, mensaje);
        }
    }

    private static void largo(String campo, String sujeto, String valor, int maximo) {
        if (valor != null && valor.length() > maximo) {
            throw new AfiliadoInvalidoException(campo, sujeto + " hasta " + maximo + " caracteres");
        }
    }

    private static void fecha(String campo, LocalDate valor) {
        if (valor == null) {
            return;
        }
        if (valor.isAfter(LocalDate.now(ZONA))) {
            throw new AfiliadoInvalidoException(campo, "La fecha no puede ser futura");
        }
        if (valor.isBefore(FECHA_MINIMA)) {
            throw new AfiliadoInvalidoException(campo, "La fecha no es válida");
        }
    }
}
