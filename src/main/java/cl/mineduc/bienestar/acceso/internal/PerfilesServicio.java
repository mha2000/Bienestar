package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.acceso.Permiso;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** RF-ACC-004: perfiles y sus permisos por módulo. Cada cambio queda auditado con los valores anterior y nuevo. */
@Service
class PerfilesServicio {

    /** Orden de los módulos en la matriz de permisos. */
    static final List<String> ORDEN_MODULOS = List.of("ACC", "CAT", "CSJ", "AFI", "CAR", "BEN", "PAG", "DES", "PRE",
            "SEG", "CON", "CNB", "SCJ", "CER", "REP");

    static final String FINANZAS = "Finanzas";

    /** Módulo del sistema, para la matriz. */
    record Modulo(String codigo, String nombre) {
    }

    /** Resumen para la lista. */
    record ResumenPerfil(long id, String nombre, String descripcion, long usuarios) {
    }

    /** Error de validación de un campo del formulario. */
    static class PerfilInvalidoException extends RuntimeException {

        private final String campo;

        PerfilInvalidoException(String campo, String mensaje) {
            super(mensaje);
            this.campo = campo;
        }

        String campo() {
            return campo;
        }
    }

    private final PerfilRepositorio perfiles;
    private final JdbcClient jdbc;
    private final Auditoria auditoria;

    PerfilesServicio(PerfilRepositorio perfiles, JdbcClient jdbc, Auditoria auditoria) {
        this.perfiles = perfiles;
        this.jdbc = jdbc;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<Modulo> modulos() {
        return jdbc.sql("select codigo, nombre from acceso.modulo")
                .query((fila, n) -> new Modulo(fila.getString("codigo"), fila.getString("nombre")))
                .list().stream()
                .sorted(Comparator.comparingInt(m -> ORDEN_MODULOS.indexOf(m.codigo())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ResumenPerfil> listar() {
        return jdbc.sql("""
                select p.id, p.nombre, p.descripcion, count(up.usuario_id) as usuarios
                from acceso.perfil p left join acceso.usuario_perfil up on up.perfil_id = p.id
                group by p.id, p.nombre, p.descripcion
                order by p.nombre
                """)
                .query((fila, n) -> new ResumenPerfil(fila.getLong("id"), fila.getString("nombre"),
                        fila.getString("descripcion"), fila.getLong("usuarios")))
                .list();
    }

    @Transactional(readOnly = true)
    public PerfilEntidad buscar(long id) {
        return perfiles.findById(id).orElseThrow(() -> new NoSuchElementException("No existe el perfil " + id));
    }

    @Transactional
    public PerfilEntidad crear(String nombre, String descripcion, Map<String, PermisoModulo> permisos) {
        String limpio = validarNombre(nombre, null);
        PerfilEntidad perfil = PerfilEntidad.nuevo(limpio, validarDescripcion(descripcion));
        validarReglas(perfil, limpio, permisos);
        perfil.actualizar(limpio, perfil.getDescripcion(), permisos.values());
        perfiles.saveAndFlush(perfil);
        auditoria.registrar(NuevoEvento.creacion("acceso", "perfil", perfil.getId(), valores(perfil)));
        return perfil;
    }

    @Transactional
    public PerfilEntidad actualizar(long id, String nombre, String descripcion, Map<String, PermisoModulo> permisos) {
        PerfilEntidad perfil = buscar(id);
        String limpio = validarNombre(nombre, id);
        if (perfil.esAdministrador() && !PerfilEntidad.ADMINISTRADOR.equals(limpio)) {
            throw new PerfilInvalidoException("nombre", "El perfil Administrador no se puede renombrar");
        }
        validarReglas(perfil, limpio, permisos);
        Map<String, Object> antes = valores(perfil);
        perfil.actualizar(limpio, validarDescripcion(descripcion), permisos.values());
        perfiles.saveAndFlush(perfil);
        Map<String, Object> despues = valores(perfil);
        if (!antes.equals(despues)) {
            auditoria.registrar(new NuevoEvento("acceso", "perfil", id, "MODIFICAR", antes, despues));
        }
        return perfil;
    }

    private String validarNombre(String nombre, Long propio) {
        String limpio = nombre == null ? "" : nombre.strip();
        if (limpio.isEmpty()) {
            throw new PerfilInvalidoException("nombre", "Debe ingresar el nombre del perfil");
        }
        if (limpio.length() > 60) {
            throw new PerfilInvalidoException("nombre", "El nombre admite hasta 60 caracteres");
        }
        perfiles.findByNombre(limpio).filter(otro -> !otro.getId().equals(propio)).ifPresent(otro -> {
            throw new PerfilInvalidoException("nombre", "Ya existe un perfil con ese nombre");
        });
        return limpio;
    }

    private static String validarDescripcion(String descripcion) {
        String limpia = descripcion == null ? "" : descripcion.strip();
        if (limpia.length() > 200) {
            throw new PerfilInvalidoException("descripcion", "La descripción admite hasta 200 caracteres");
        }
        return limpia.isEmpty() ? null : limpia;
    }

    /** C-04 (el Administrador conserva el control de ACC) y C-09 (Finanzas no anula, RN-057). */
    private static void validarReglas(PerfilEntidad perfil, String nombre, Map<String, PermisoModulo> permisos) {
        if (perfil.esAdministrador()) {
            PermisoModulo acc = permisos.get("ACC");
            if (acc == null || !acc.permisos().contains(Permiso.VER) || !acc.permisos().contains(Permiso.MODIFICAR)) {
                throw new PerfilInvalidoException("permisos",
                        "El perfil Administrador debe conservar Ver y Modificar en Accesos (ACC)");
            }
        }
        if (FINANZAS.equals(nombre) && permisos.values().stream().anyMatch(PermisoModulo::eliminar)) {
            throw new PerfilInvalidoException("permisos", "El perfil Finanzas no puede anular registros (RN-057)");
        }
    }

    static Map<String, Object> valores(PerfilEntidad perfil) {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("nombre", perfil.getNombre());
        valores.put("descripcion", perfil.getDescripcion());
        Map<String, String> permisos = new TreeMap<>();
        perfil.getPermisos().forEach(p -> permisos.put(p.moduloCodigo(), p.letras() + ":" + p.alcance()));
        valores.put("permisos", permisos);
        return valores;
    }
}
