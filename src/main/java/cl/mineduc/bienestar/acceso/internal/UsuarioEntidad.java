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
