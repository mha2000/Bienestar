package cl.mineduc.bienestar.acceso.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Fila de acceso.perfil. */
@Entity
@Table(schema = "acceso", name = "perfil")
class PerfilEntidad {

    static final String ADMINISTRADOR = "Administrador";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String descripcion;

    protected PerfilEntidad() {
        // Para JPA
    }

    String getNombre() {
        return nombre;
    }
}
