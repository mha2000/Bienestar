package cl.mineduc.bienestar.persona.internal;

import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Persona;
import cl.mineduc.bienestar.persona.Rut;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Fila de persona.persona. */
@Entity
@Table(schema = "persona", name = "persona")
class PersonaEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String rut;
    private String nombres;
    private String apellidoPaterno;
    private String apellidoMaterno;
    private String nombreOrigen;
    private LocalDate fechaNacimiento;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 1)
    private String sexo;

    private String correoPersonal;
    private String correoInstitucional;
    private String primerCorreo;
    private Instant creadoEn;
    private Long creadoPor;
    private Instant actualizadoEn;
    private Long actualizadoPor;

    @Version
    private int version;

    private Instant eliminadoEn;
    private Long eliminadoPor;

    protected PersonaEntidad() {
        // Para JPA
    }

    static PersonaEntidad nueva(DatosPersona datos, Instant ahora, Long usuario) {
        PersonaEntidad persona = new PersonaEntidad();
        persona.rut = datos.rut().valor();
        persona.aplicar(datos);
        persona.creadoEn = ahora;
        persona.creadoPor = usuario;
        return persona;
    }

    void actualizar(DatosPersona datos, Instant ahora, Long usuario) {
        aplicar(datos);
        actualizadoEn = ahora;
        actualizadoPor = usuario;
    }

    /** Antecedentes que se guardan en esta fila; direcciones y contactos están en sus tablas. */
    void actualizarAntecedentes(LocalDate nacimiento, String nuevoSexo, String nuevoCorreoPersonal, Instant ahora,
            Long usuario) {
        fechaNacimiento = nacimiento;
        sexo = nuevoSexo;
        correoPersonal = nuevoCorreoPersonal;
        actualizadoEn = ahora;
        actualizadoPor = usuario;
        recordarPrimerCorreo();
    }

    /** D-E2-P1-4: se fija con el primer correo que tenga la persona y no vuelve a cambiar. */
    private void recordarPrimerCorreo() {
        if (primerCorreo == null) {
            primerCorreo = correoInstitucional != null ? correoInstitucional : correoPersonal;
        }
    }

    String getPrimerCorreo() {
        return primerCorreo;
    }

    LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    String getSexo() {
        return sexo;
    }

    String getCorreoPersonal() {
        return correoPersonal;
    }

    private void aplicar(DatosPersona datos) {
        nombres = datos.nombres();
        apellidoPaterno = datos.apellidoPaterno();
        apellidoMaterno = datos.apellidoMaterno();
        correoInstitucional = datos.correoInstitucional();
        recordarPrimerCorreo();
    }

    Long getId() {
        return id;
    }

    Persona aPersona() {
        return new Persona(id, new DatosPersona(new Rut(rut), nombres, apellidoPaterno, apellidoMaterno,
                correoInstitucional));
    }

    /** Valores para la auditoría. */
    Map<String, Object> valores() {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("rut", rut);
        valores.put("nombres", nombres);
        valores.put("apellidoPaterno", apellidoPaterno);
        valores.put("apellidoMaterno", apellidoMaterno);
        valores.put("correoInstitucional", correoInstitucional);
        return valores;
    }
}
