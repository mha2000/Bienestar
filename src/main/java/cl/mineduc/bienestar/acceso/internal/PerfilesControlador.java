package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.acceso.Permiso;
import cl.mineduc.bienestar.acceso.internal.PerfilesServicio.PerfilInvalidoException;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** PT-04 Perfiles (RF-ACC-004). Ver exige VER en ACC; crear, CREAR; modificar, MODIFICAR (P-01). */
@Controller
class PerfilesControlador {

    private static final String VISTA_FICHA = "acceso/perfil";

    private final PerfilesServicio servicio;

    PerfilesControlador(PerfilesServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/perfiles")
    @PreAuthorize("hasAuthority('PERMISO_ACC_V')")
    public String lista(Model modelo) {
        modelo.addAttribute("perfiles", servicio.listar());
        return "acceso/perfiles";
    }

    @GetMapping("/perfiles/nuevo")
    @PreAuthorize("hasAuthority('PERMISO_ACC_C')")
    public String nuevo(Model modelo) {
        return ficha(modelo, null, "", "", Map.of());
    }

    @GetMapping("/perfiles/{id}")
    @PreAuthorize("hasAuthority('PERMISO_ACC_V')")
    public String ver(@PathVariable long id, Model modelo) {
        PerfilEntidad perfil = servicio.buscar(id);
        Map<String, PermisoModulo> permisos = new HashMap<>();
        perfil.getPermisos().forEach(p -> permisos.put(p.moduloCodigo(), p));
        return ficha(modelo, id, perfil.getNombre(), perfil.getDescripcion(), permisos);
    }

    @PostMapping("/perfiles")
    @PreAuthorize("hasAuthority('PERMISO_ACC_C')")
    public String crear(@RequestParam MultiValueMap<String, String> formulario, Model modelo, RedirectAttributes redireccion) {
        Map<String, PermisoModulo> permisos = permisosDe(formulario);
        try {
            PerfilEntidad perfil = servicio.crear(formulario.getFirst("nombre"), formulario.getFirst("descripcion"),
                    permisos);
            redireccion.addFlashAttribute("mensaje", "Perfil creado");
            return "redirect:/perfiles/" + perfil.getId();
        } catch (PerfilInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, null, formulario.getFirst("nombre"), formulario.getFirst("descripcion"), permisos);
        }
    }

    @PostMapping("/perfiles/{id}")
    @PreAuthorize("hasAuthority('PERMISO_ACC_M')")
    public String actualizar(@PathVariable long id, @RequestParam MultiValueMap<String, String> formulario, Model modelo,
            RedirectAttributes redireccion) {
        Map<String, PermisoModulo> permisos = permisosDe(formulario);
        try {
            servicio.actualizar(id, formulario.getFirst("nombre"), formulario.getFirst("descripcion"), permisos);
            redireccion.addFlashAttribute("mensaje", "Perfil guardado. Los cambios rigen desde el próximo ingreso de cada usuario");
            return "redirect:/perfiles/" + id;
        } catch (PerfilInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, id, formulario.getFirst("nombre"), formulario.getFirst("descripcion"), permisos);
        }
    }

    private String ficha(Model modelo, Long id, String nombre, String descripcion, Map<String, PermisoModulo> permisos) {
        modelo.addAttribute("id", id);
        modelo.addAttribute("nombre", nombre);
        modelo.addAttribute("descripcion", descripcion);
        modelo.addAttribute("modulos", servicio.modulos());
        Map<String, String> letras = new LinkedHashMap<>();
        Map<String, String> alcances = new LinkedHashMap<>();
        permisos.forEach((modulo, permiso) -> {
            letras.put(modulo, permiso.letras());
            alcances.put(modulo, permiso.alcance());
        });
        modelo.addAttribute("letras", letras);
        modelo.addAttribute("alcances", alcances);
        modelo.addAttribute("acciones", List.of(Permiso.values()));
        modelo.addAttribute("esAdministrador", PerfilEntidad.ADMINISTRADOR.equals(nombre) && id != null);
        return VISTA_FICHA;
    }

    /** Lee las casillas {@code permiso_<MÓDULO>} y la lista {@code alcance_<MÓDULO>} de cada módulo. */
    static Map<String, PermisoModulo> permisosDe(MultiValueMap<String, String> formulario) {
        Map<String, PermisoModulo> permisos = new LinkedHashMap<>();
        for (String modulo : PerfilesServicio.ORDEN_MODULOS) {
            List<String> marcadas = formulario.getOrDefault("permiso_" + modulo, List.of());
            Set<Permiso> acciones = EnumSet.noneOf(Permiso.class);
            for (Permiso accion : Permiso.values()) {
                if (marcadas.contains(String.valueOf(accion.letra()))) {
                    acciones.add(accion);
                }
            }
            String alcance = formulario.getFirst("alcance_" + modulo);
            if (alcance == null || !List.of("T", "R", "P").contains(alcance)) {
                alcance = "T";
            }
            if (!acciones.isEmpty()) {
                permisos.put(modulo, PermisoModulo.de(modulo, acciones, alcance));
            }
        }
        return permisos;
    }
}
