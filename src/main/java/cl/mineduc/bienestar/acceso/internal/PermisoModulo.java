package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.acceso.Permiso;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.EnumSet;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Fila de acceso.perfil_permiso: permisos de un perfil en un módulo (D-P4-1). */
@Embeddable
public record PermisoModulo(
        @Column(name = "modulo_codigo") String moduloCodigo,
        boolean consultar,
        boolean crear,
        boolean modificar,
        boolean eliminar,
        boolean aprobar,
        boolean exportar,
        @JdbcTypeCode(SqlTypes.CHAR) @Column(length = 1) String alcance) {

    public static PermisoModulo de(String modulo, Set<Permiso> permisos, String alcance) {
        return new PermisoModulo(modulo, permisos.contains(Permiso.VER), permisos.contains(Permiso.CREAR),
                permisos.contains(Permiso.MODIFICAR), permisos.contains(Permiso.ANULAR),
                permisos.contains(Permiso.APROBAR), permisos.contains(Permiso.EXPORTAR), alcance);
    }

    public Set<Permiso> permisos() {
        Set<Permiso> permisos = EnumSet.noneOf(Permiso.class);
        if (consultar) {
            permisos.add(Permiso.VER);
        }
        if (crear) {
            permisos.add(Permiso.CREAR);
        }
        if (modificar) {
            permisos.add(Permiso.MODIFICAR);
        }
        if (eliminar) {
            permisos.add(Permiso.ANULAR);
        }
        if (aprobar) {
            permisos.add(Permiso.APROBAR);
        }
        if (exportar) {
            permisos.add(Permiso.EXPORTAR);
        }
        return permisos;
    }

    /** Letras en el orden de la matriz, por ejemplo {@code VCM}. */
    public String letras() {
        StringBuilder letras = new StringBuilder();
        permisos().forEach(p -> letras.append(p.letra()));
        return letras.toString();
    }
}
