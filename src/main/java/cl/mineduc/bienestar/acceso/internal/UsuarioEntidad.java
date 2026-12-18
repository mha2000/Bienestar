package cl.mineduc.bienestar.acceso.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Fila de acceso.usuario. */
@Entity
@Table(schema = "acceso", name = "usuario")
class UsuarioEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long personaId;
    private String login;
    private String claveHash;
    private short intentosFallidos;
    private Instant bloqueadoHasta;
    private boolean debeCambiarClave;
    private String run;
    private String nombre;
    private String cargo;
    private Long regionId;
    private String correoAcceso;
    private boolean activo;
    private Instant aprobadoEn;
    private Long aprobadoPor;
    private Instant creadoEn;
    private Long creadoPor;
    private Instant actualizadoEn;
    private Long actualizadoPor;

    @Version
    private int version;

    private Instant eliminadoEn;
    private Long eliminadoPor;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(schema = "acceso", name = "usuario_perfil",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "perfil_id"))
    private Set<PerfilEntidad> perfiles = new HashSet<>();

    protected UsuarioEntidad() {
        // Para JPA
    }

    /** Usuario activo y aprobado, con contraseña temporal (RN-047). */
    static UsuarioEntidad nuevoAprobado(String login, String nombre, String claveHashTemporal, Instant ahora,
            Long creadoPor) {
        UsuarioEntidad usuario = new UsuarioEntidad();
        usuario.login = login;
        usuario.nombre = nombre;
        usuario.claveHash = claveHashTemporal;
        usuario.debeCambiarClave = true;
        usuario.activo = true;
        usuario.aprobadoEn = ahora;
        usuario.aprobadoPor = creadoPor;
        usuario.creadoEn = ahora;
        usuario.creadoPor = creadoPor;
        return usuario;
    }

    /**
     * RF-ACC-003: usuario de una persona, activo pero «Por aprobar»: no ingresa hasta que la Jefatura de Bienestar
     * apruebe su ingreso (RN-001, D-P4-2). El RUT de la persona se guarda en {@code run} para listar y filtrar sin
     * consultar las tablas de persona (A-5).
     */
    @SuppressWarnings("java:S107")
    static UsuarioEntidad nuevoPorAprobar(String login, String nombre, String run, String cargo, long personaId,
            String claveHashTemporal, Instant ahora, Long creadoPor) {
        UsuarioEntidad usuario = new UsuarioEntidad();
        usuario.login = login;
        usuario.nombre = nombre;
        usuario.run = run;
        usuario.cargo = cargo;
        usuario.personaId = personaId;
        usuario.claveHash = claveHashTemporal;
        usuario.debeCambiarClave = true;
        usuario.activo = true;
        usuario.creadoEn = ahora;
        usuario.creadoPor = creadoPor;
        return usuario;
    }

    void actualizarDatos(String nuevoNombre, String nuevoRun, String nuevoCargo, Long nuevaPersona,
            Set<PerfilEntidad> nuevosPerfiles, Instant ahora, Long usuario) {
        nombre = nuevoNombre;
        run = nuevoRun;
        cargo = nuevoCargo;
        personaId = nuevaPersona;
        perfiles.clear();
        perfiles.addAll(nuevosPerfiles);
        marcar(ahora, usuario);
    }

    /** D-P4-3: región del usuario; nula si sus perfiles no la exigen. */
    void asignarRegion(Long region) {
        regionId = region;
    }

    /**
     * D-E2-P1-3: correo al que se envían las contraseñas temporales. Es del usuario y solo se escribe desde Usuarios;
     * no es el correo institucional de la persona, que se edita en otras pantallas.
     */
    void asignarCorreoAcceso(String correo) {
        correoAcceso = correo;
    }

    String getCorreoAcceso() {
        return correoAcceso;
    }

    Long getRegionId() {
        return regionId;
    }

    void aprobar(Instant ahora, Long usuario) {
        aprobadoEn = ahora;
        aprobadoPor = usuario;
        marcar(ahora, usuario);
    }

    /** RN-039: desbloqueo anticipado por el Administrador. */
    void desbloquear(Instant ahora, Long usuario) {
        bloqueadoHasta = null;
        intentosFallidos = 0;
        marcar(ahora, usuario);
    }

    /** RN-047: nueva contraseña temporal, que debe cambiar en el próximo ingreso. */
    void asignarClaveTemporal(String hash, Instant ahora, Long usuario) {
        claveHash = hash;
        debeCambiarClave = true;
        marcar(ahora, usuario);
    }

    /** RN-032: eliminar un usuario equivale a desactivarlo. */
    void cambiarActivo(boolean nuevoActivo, Instant ahora, Long usuario) {
        activo = nuevoActivo;
        marcar(ahora, usuario);
    }

    private void marcar(Instant ahora, Long usuario) {
        actualizadoEn = ahora;
        actualizadoPor = usuario;
    }

    /** Estado para mostrar, derivado de las columnas (sin columna propia). */
    String estado(Instant ahora) {
        if (!activo) {
            return "Inactivo";
        }
        if (aprobadoEn == null) {
            return "Por aprobar";
        }
        return estaBloqueado(ahora) ? "Bloqueado" : "Activo";
    }

    boolean isActivo() {
        return activo;
    }

    boolean estaAprobado() {
        return aprobadoEn != null;
    }

    Long getPersonaId() {
        return personaId;
    }

    String getRun() {
        return run;
    }

    String getCargo() {
        return cargo;
    }

    /** RF-ACC-006: la contraseña nueva deja de ser temporal. */
    void cambiarClave(String nuevoHash, long usuario, Instant ahora) {
        claveHash = nuevoHash;
        debeCambiarClave = false;
        actualizadoEn = ahora;
        actualizadoPor = usuario;
    }

    void agregarPerfil(PerfilEntidad perfil) {
        perfiles.add(perfil);
    }

    /** Puede ingresar si está activo, aprobado y no eliminado (RN-001). */
    boolean estaHabilitado() {
        return activo && aprobadoEn != null && eliminadoEn == null;
    }

    boolean estaBloqueado(Instant ahora) {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(ahora);
    }

    Long getId() {
        return id;
    }

    String getLogin() {
        return login;
    }

    String getNombre() {
        return nombre;
    }

    String getClaveHash() {
        return claveHash;
    }

    boolean isDebeCambiarClave() {
        return debeCambiarClave;
    }

    List<String> nombresDePerfiles() {
        return perfiles.stream().map(PerfilEntidad::getNombre).sorted().toList();
    }

    Set<PerfilEntidad> getPerfiles() {
        return Set.copyOf(perfiles);
    }
}
