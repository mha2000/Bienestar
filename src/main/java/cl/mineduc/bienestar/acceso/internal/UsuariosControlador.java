package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.acceso.internal.CorreoClaveTemporal.CorreoNoEnviadoException;
import cl.mineduc.bienestar.acceso.internal.UsuariosServicio.FormularioUsuario;
import cl.mineduc.bienestar.acceso.internal.UsuariosServicio.UsuarioInvalidoException;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.comun.ExportadorTabular;
import cl.mineduc.bienestar.persona.Persona;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutInvalidoException;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.LongConsumer;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * PT-03 Usuarios (RF-ACC-003). Permisos de P-01 en el servidor: ver (V), crear (C), modificar, desbloquear,
 * nueva contraseña y reactivar (M), desactivar (N) y aprobar el ingreso (X, Jefatura de Bienestar).
 */
@Controller
class UsuariosControlador {

    private static final String VISTA_FICHA = "acceso/usuario";

    /** Perfil para las listas de selección (las entidades no se exponen a las vistas). */
    record Opcion(long id, String nombre) {
    }

    private final UsuariosServicio servicio;
    private final ListadoUsuarios listado;
    private final Personas personas;
    private final ExportacionUsuarios exportacion;
    private final Catalogos catalogos;

    UsuariosControlador(UsuariosServicio servicio, ListadoUsuarios listado, Personas personas,
            ExportacionUsuarios exportacion, Catalogos catalogos) {
        this.servicio = servicio;
        this.catalogos = catalogos;
        this.listado = listado;
        this.personas = personas;
        this.exportacion = exportacion;
    }

    /** RN-030, D-P4-5: exportan las jefaturas (permiso E en ACC), con los filtros aplicados. */
    @GetMapping("/usuarios/exportar")
    @PreAuthorize("hasAuthority('PERMISO_ACC_E')")
    public ResponseEntity<byte[]> exportar(@RequestParam(required = false) String rut,
            @RequestParam(required = false) String texto, @RequestParam(required = false) Long perfil,
            @RequestParam(required = false) String estado, @RequestParam(defaultValue = "nombre") String orden,
            @RequestParam(defaultValue = "asc") String direccion, @RequestParam(defaultValue = "csv") String formato) {
        ListadoUsuarios.Filtro filtro = new ListadoUsuarios.Filtro(rut, texto, perfil, estado, orden, direccion, 1);
        ExportadorTabular.Archivo archivo = exportacion.exportar(filtro, formato);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(archivo.nombre()).build().toString())
                .contentType(MediaType.parseMediaType(archivo.tipo()))
                .body(archivo.contenido());
    }

    @GetMapping("/usuarios")
    @PreAuthorize("hasAuthority('PERMISO_ACC_V')")
    public String lista(@RequestParam(required = false) String rut, @RequestParam(required = false) String texto,
            @RequestParam(required = false) Long perfil, @RequestParam(required = false) String estado,
            @RequestParam(defaultValue = "nombre") String orden, @RequestParam(defaultValue = "asc") String direccion,
            @RequestParam(defaultValue = "1") int pagina, Model modelo) {
        ListadoUsuarios.Filtro filtro = new ListadoUsuarios.Filtro(rut, texto, perfil, estado, orden, direccion, pagina);
        modelo.addAttribute("filtro", filtro);
        modelo.addAttribute("resultado", listado.buscar(filtro));
        modelo.addAttribute("perfiles", opciones());
        modelo.addAttribute("estados", ListadoUsuarios.estados());
        return "acceso/usuarios";
    }

    @GetMapping("/usuarios/nuevo")
    @PreAuthorize("hasAuthority('PERMISO_ACC_C')")
    public String nuevo(Model modelo) {
        return ficha(modelo, null, Map.of(), Set.of());
    }

    @GetMapping("/usuarios/{id}")
    @PreAuthorize("hasAuthority('PERMISO_ACC_V')")
    public String ver(@PathVariable long id, Model modelo) {
        UsuarioEntidad usuario = servicio.buscar(id);
        Map<String, String> datos = new HashMap<>();
        datos.put("login", usuario.getLogin());
        datos.put("cargo", usuario.getCargo());
        datos.put("region", usuario.getRegionId() == null ? null : usuario.getRegionId().toString());
        datos.put("rut", usuario.getRun() == null ? null : new Rut(usuario.getRun()).formateado());
        servicio.personaDe(usuario).ifPresent(persona -> {
            datos.put("nombres", persona.datos().nombres());
            datos.put("apellidoPaterno", persona.datos().apellidoPaterno());
            datos.put("apellidoMaterno", persona.datos().apellidoMaterno());
            datos.put("correoInstitucional", persona.datos().correoInstitucional());
        });
        Set<Long> asignados = new HashSet<>();
        usuario.getPerfiles().forEach(p -> asignados.add(p.getId()));
        describir(modelo, usuario);
        return ficha(modelo, id, datos, asignados);
    }

    @PostMapping("/usuarios")
    @PreAuthorize("hasAuthority('PERMISO_ACC_C')")
    public String crear(@RequestParam Map<String, String> campos, @RequestParam(name = "perfiles", required = false)
            Set<Long> perfiles, Model modelo, RedirectAttributes redireccion) {
        FormularioUsuario formulario = formulario(campos, perfiles);
        try {
            UsuarioEntidad usuario = servicio.crear(formulario);
            redireccion.addFlashAttribute("mensaje",
                    "Usuario creado. La contraseña temporal se envió a su correo institucional. Queda por aprobar");
            return "redirect:/usuarios/" + usuario.getId();
        } catch (UsuarioInvalidoException | CorreoNoEnviadoException e) {
            modelo.addAttribute("errores", errores(e));
            return ficha(modelo, null, campos, perfiles == null ? Set.of() : perfiles);
        }
    }

    @PostMapping("/usuarios/{id}")
    @PreAuthorize("hasAuthority('PERMISO_ACC_M')")
    public String actualizar(@PathVariable long id, @RequestParam Map<String, String> campos,
            @RequestParam(name = "perfiles", required = false) Set<Long> perfiles, Model modelo,
            RedirectAttributes redireccion) {
        try {
            servicio.actualizar(id, formulario(campos, perfiles));
            redireccion.addFlashAttribute("mensaje", "Usuario guardado");
            return "redirect:/usuarios/" + id;
        } catch (UsuarioInvalidoException e) {
            UsuarioEntidad usuario = servicio.buscar(id);
            describir(modelo, usuario);
            modelo.addAttribute("errores", errores(e));
            Map<String, String> datos = new HashMap<>(campos);
            datos.put("login", usuario.getLogin());
            return ficha(modelo, id, datos, perfiles == null ? Set.of() : perfiles);
        }
    }

    @PostMapping("/usuarios/{id}/aprobar")
    @PreAuthorize("hasAuthority('PERMISO_ACC_X')")
    public String aprobar(@PathVariable long id, RedirectAttributes redireccion) {
        return accion(id, servicio::aprobar, "Ingreso aprobado", redireccion);
    }

    @PostMapping("/usuarios/{id}/desbloquear")
    @PreAuthorize("hasAuthority('PERMISO_ACC_M')")
    public String desbloquear(@PathVariable long id, RedirectAttributes redireccion) {
        return accion(id, servicio::desbloquear, "Usuario desbloqueado", redireccion);
    }

    @PostMapping("/usuarios/{id}/clave-temporal")
    @PreAuthorize("hasAuthority('PERMISO_ACC_M')")
    public String claveTemporal(@PathVariable long id, RedirectAttributes redireccion) {
        return accion(id, servicio::nuevaClaveTemporal,
                "Se envió una nueva contraseña temporal a su correo institucional", redireccion);
    }

    @PostMapping("/usuarios/{id}/desactivar")
    @PreAuthorize("hasAuthority('PERMISO_ACC_N')")
    public String desactivar(@PathVariable long id, RedirectAttributes redireccion) {
        return accion(id, servicio::desactivar, "Usuario desactivado", redireccion);
    }

    @PostMapping("/usuarios/{id}/reactivar")
    @PreAuthorize("hasAuthority('PERMISO_ACC_M')")
    public String reactivar(@PathVariable long id, RedirectAttributes redireccion) {
        return accion(id, servicio::reactivar, "Usuario reactivado", redireccion);
    }

    /** Al salir del campo RUT: valida el dígito y trae a la persona si ya existe. */
    @GetMapping("/usuarios/persona")
    @PreAuthorize("hasAuthority('PERMISO_ACC_C')")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> persona(@RequestParam String rut) {
        Map<String, Object> respuesta = new LinkedHashMap<>();
        Rut valido;
        try {
            valido = Rut.de(rut);
        } catch (RutInvalidoException e) {
            respuesta.put("valido", false);
            respuesta.put("mensaje", e.getMessage());
            return ResponseEntity.ok(respuesta);
        }
        respuesta.put("valido", true);
        respuesta.put("rut", valido.formateado());
        personas.buscarPorRut(valido).map(Persona::datos).ifPresent(datos -> {
            respuesta.put("nombres", datos.nombres());
            respuesta.put("apellidoPaterno", datos.apellidoPaterno());
            respuesta.put("apellidoMaterno", datos.apellidoMaterno());
            respuesta.put("correoInstitucional", datos.correoInstitucional());
        });
        respuesta.put("existe", respuesta.containsKey("nombres"));
        return ResponseEntity.ok(respuesta);
    }

    private String accion(long id, LongConsumer operacion, String exito, RedirectAttributes redireccion) {
        try {
            operacion.accept(id);
            redireccion.addFlashAttribute("mensaje", exito);
        } catch (UsuarioInvalidoException | CorreoNoEnviadoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios/" + id;
    }

    private String ficha(Model modelo, Long id, Map<String, String> datos, Set<Long> asignados) {
        modelo.addAttribute("id", id);
        modelo.addAttribute("datos", datos);
        modelo.addAttribute("asignados", asignados);
        modelo.addAttribute("perfiles", opciones());
        modelo.addAttribute("regiones", regiones(datos.get("region")));
        return VISTA_FICHA;
    }

    private static void describir(Model modelo, UsuarioEntidad usuario) {
        modelo.addAttribute("nombreUsuario", usuario.getNombre());
        modelo.addAttribute("rutFijo", usuario.getRun() != null);
        modelo.addAttribute("estado", usuario.estado(Instant.now()));
    }

    /** D-P6-3: regiones activas; la del usuario se sigue mostrando aunque se haya desactivado. */
    private java.util.List<Opcion> regiones(String elegida) {
        java.util.List<Opcion> regiones = new java.util.ArrayList<>(catalogos.vigentes(Catalogo.REGION).stream()
                .map(r -> new Opcion(r.id(), r.nombre())).toList());
        Long id = region(elegida);
        if (id != null && regiones.stream().noneMatch(o -> o.id() == id)) {
            catalogos.buscar(Catalogo.REGION, id).ifPresent(r -> regiones.add(0, new Opcion(r.id(), r.etiqueta())));
        }
        return regiones;
    }

    private java.util.List<Opcion> opciones() {
        return servicio.todosLosPerfiles().stream().map(p -> new Opcion(p.getId(), p.getNombre())).toList();
    }

    private static FormularioUsuario formulario(Map<String, String> campos, Set<Long> perfiles) {
        return new FormularioUsuario(campos.get("rut"), campos.get("nombres"), campos.get("apellidoPaterno"),
                campos.get("apellidoMaterno"), campos.get("correoInstitucional"), campos.get("login"),
                campos.get("cargo"), perfiles == null ? Set.of() : perfiles, region(campos.get("region")));
    }

    /** Un valor que no es número se trata como una región inexistente (-1), para mostrar «Debe elegir la región». */
    private static Long region(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private static Map<String, String> errores(RuntimeException e) {
        String campo = e instanceof UsuarioInvalidoException invalido && invalido.campo() != null
                ? invalido.campo() : "general";
        return Map.of(campo, e.getMessage());
    }
}
