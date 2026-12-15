package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.acceso.Permiso;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** Fila de acceso.perfil, con sus permisos por módulo (acceso.perfil_permiso). */
@Entity
@Table(schema = "acceso", name = "perfil")
class PerfilEntidad {

    static final String ADMINISTRADOR = "Administrador";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String descripcion;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(schema = "acceso", name = "perfil_permiso", joinColumns = @JoinColumn(name = "perfil_id"))
    private Set<PermisoModulo> permisos = new HashSet<>();

    protected PerfilEntidad() {
        // Para JPA
    }

    static PerfilEntidad nuevo(String nombre, String descripcion) {
        PerfilEntidad perfil = new PerfilEntidad();
        perfil.nombre = nombre;
        perfil.descripcion = descripcion;
        return perfil;
    }

    void actualizar(String nuevoNombre, String nuevaDescripcion, Collection<PermisoModulo> nuevosPermisos) {
        nombre = nuevoNombre;
        descripcion = nuevaDescripcion;
        permisos.clear();
        nuevosPermisos.stream().filter(p -> !p.permisos().isEmpty()).forEach(permisos::add);
    }

    Long getId() {
        return id;
    }

    String getNombre() {
        return nombre;
    }

    String getDescripcion() {
        return descripcion;
    }

    Set<PermisoModulo> getPermisos() {
        return Set.copyOf(permisos);
    }

    Optional<PermisoModulo> permisoEn(String modulo) {
        return permisos.stream().filter(p -> p.moduloCodigo().equals(modulo)).findFirst();
    }

    boolean puede(String modulo, Permiso permiso) {
        return permisoEn(modulo).map(p -> p.permisos().contains(permiso)).orElse(false);
    }

    /** D-P6-5: tiene algún módulo con alcance regional (R), que exige la región del usuario. */
    boolean tieneAlcanceRegional() {
        return permisos.stream().anyMatch(p -> "R".equals(p.alcance()));
    }

    boolean esAdministrador() {
        return ADMINISTRADOR.equals(nombre);
    }
}
