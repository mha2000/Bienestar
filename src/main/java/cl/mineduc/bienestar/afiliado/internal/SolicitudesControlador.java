package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.AfiliadosControlador.Opcion;
import cl.mineduc.bienestar.afiliado.internal.Solicitud.Estado;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.documento.DocumentoGuardado;
import cl.mineduc.bienestar.persona.AntecedenteInvalidoException;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutInvalidoException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Pantallas de Beneficios para la solicitud de incorporación (RF-AFI-001; E2-P2.3): lista, ingreso, corrección,
 * adjuntos y envío a la Jefatura. Las reglas y el alcance los aplican los servicios.
 *
 * <p>El RUT y el texto de búsqueda viajan en el cuerpo de un POST; las direcciones solo llevan el id de la solicitud.
 */
@Controller
class SolicitudesControlador {

    private static final String BASE = "/afiliados/solicitudes";
    private static final String VISTA_LISTA = "afiliado/solicitudes";
    private static final String VISTA_RUT = "afiliado/solicitud-rut";
    private static final String VISTA_SOLICITUD = "afiliado/solicitud";
    private static final String MENSAJE = "mensaje";
    private static final String ERRORES = "errores";
    private static final String RUT_INVALIDO = "El RUT no es válido";

    /** Una clase de adjunto en la pantalla, con su documento si ya se subió. */
    public record FilaAdjunto(Adjunto clase, DocumentoGuardado documento) {
    }

    private final SolicitudesServicio solicitudes;
    private final AdjuntosServicio adjuntos;
    private final ListadoSolicitudes listado;
    private final ListasFicha listas;
    private final AlcanceActual alcances;
    private final ObjectProvider<UsuarioActual> usuarioActual;

    SolicitudesControlador(SolicitudesServicio solicitudes, AdjuntosServicio adjuntos, ListadoSolicitudes listado,
            ListasFicha listas, AlcanceActual alcances, ObjectProvider<UsuarioActual> usuarioActual) {
        this.usuarioActual = usuarioActual;
        this.solicitudes = solicitudes;
        this.adjuntos = adjuntos;
        this.listado = listado;
        this.listas = listas;
        this.alcances = alcances;
    }

    @GetMapping(BASE)
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public String lista(Model modelo) {
        return lista(modelo, "", "", 1);
    }

    @PostMapping(BASE + "/buscar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public String buscar(@RequestParam(defaultValue = "") String estado, @RequestParam(defaultValue = "") String texto,
            @RequestParam(defaultValue = "1") int pagina, Model modelo) {
        return lista(modelo, estado, texto, pagina);
    }

    private String lista(Model modelo, String estado, String texto, int pagina) {
        Estado filtro = Arrays.stream(Estado.values()).filter(e -> e.name().equals(estado)).findFirst().orElse(null);
        modelo.addAttribute("resultado", listado.buscar(filtro, texto, pagina));
        modelo.addAttribute("estado", filtro == null ? "" : filtro.name());
        modelo.addAttribute("texto", texto);
        modelo.addAttribute("estados",
                Arrays.stream(Estado.values()).map(e -> new Opcion(e.name(), e.nombre())).toList());
        modelo.addAttribute("puedeIngresar", puede("C"));
        return VISTA_LISTA;
    }

    /** Primer paso del ingreso: el RUT. */
    @GetMapping(BASE + "/nueva")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C')")
    public String pedirRut() {
        if (!puede("C")) {
            throw new NoSuchElementException("Sin acceso a las solicitudes de incorporación");
        }
        return VISTA_RUT;
    }

    /** Segundo paso: el formulario en blanco, si esa persona puede presentar una solicitud. */
    @PostMapping(BASE + "/nueva")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C')")
    public String formularioNuevo(@RequestParam(defaultValue = "") String rut, Model modelo) {
        try {
            Rut valido = Rut.de(rut);
            solicitudes.comprobarPuedeSolicitar(valido);
            return nueva(modelo, valido, Map.of(), Map.of());
        } catch (RutInvalidoException e) {
            modelo.addAttribute(ERRORES, Map.of("rut", RUT_INVALIDO));
        } catch (AfiliadoInvalidoException e) {
            modelo.addAttribute(ERRORES, Map.of(e.campo(), e.getMessage()));
        }
        modelo.addAttribute("rut", rut);
        return VISTA_RUT;
    }

    @PostMapping(BASE)
    @PreAuthorize("hasAuthority('PERMISO_AFI_C')")
    public String crear(@RequestParam Map<String, String> campos, Model modelo, RedirectAttributes redireccion) {
        Rut rut;
        try {
            rut = Rut.de(campos.get("rut"));
        } catch (RutInvalidoException e) {
            modelo.addAttribute(ERRORES, Map.of("rut", RUT_INVALIDO));
            return VISTA_RUT;
        }
        try {
            long id = solicitudes.crear(rut, FormularioFicha.leer(campos));
            redireccion.addFlashAttribute(MENSAJE, "Solicitud ingresada. Adjunte los documentos y envíela a la Jefatura");
            return redirigir(id);
        } catch (AfiliadoInvalidoException e) {
            return nueva(modelo, rut, campos, Map.of(e.campo(), e.getMessage()));
        }
    }

    @GetMapping(BASE + "/{id}")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public String ver(@PathVariable long id, Model modelo) {
        Solicitud solicitud = solicitudes.leer(id);
        return guardada(modelo, solicitud, valores(solicitud), Map.of());
    }

    @PostMapping(BASE + "/{id}")
    @PreAuthorize("hasAuthority('PERMISO_AFI_M')")
    public String corregir(@PathVariable long id, @RequestParam int version, @RequestParam Map<String, String> campos,
            Model modelo, RedirectAttributes redireccion) {
        Solicitud solicitud = solicitudes.leer(id);
        try {
            solicitudes.corregir(id, version, FormularioFicha.leer(campos));
            redireccion.addFlashAttribute(MENSAJE, "Solicitud guardada");
            return redirigir(id);
        } catch (AfiliadoInvalidoException e) {
            return guardada(modelo, solicitud, campos, Map.of(e.campo(), e.getMessage()));
        }
    }

    @PostMapping(BASE + "/{id}/enviar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_M')")
    public String enviar(@PathVariable long id, @RequestParam int version, Model modelo,
            RedirectAttributes redireccion) {
        Solicitud solicitud = solicitudes.leer(id);
        try {
            solicitudes.enviar(id, version);
            redireccion.addFlashAttribute(MENSAJE, "Solicitud enviada a la Jefatura");
            return redirigir(id);
        } catch (AfiliadoInvalidoException e) {
            return guardada(modelo, solicitud, valores(solicitud), Map.of(e.campo(), e.getMessage()));
        } catch (AntecedenteInvalidoException e) {
            return guardada(modelo, solicitud, valores(solicitud), Map.of(e.campo(), e.getMessage()));
        }
    }

    @PostMapping(BASE + "/{id}/aprobar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C') and hasAuthority('PERMISO_AFI_X')")
    public String aprobar(@PathVariable long id, @RequestParam int version, Model modelo,
            RedirectAttributes redireccion) {
        Solicitud solicitud = solicitudes.leer(id);
        try {
            solicitudes.aprobar(id, version);
            redireccion.addFlashAttribute(MENSAJE, "Solicitud aprobada");
            return redirigir(id);
        } catch (AfiliadoInvalidoException e) {
            return guardada(modelo, solicitud, valores(solicitud), Map.of(e.campo(), e.getMessage()));
        } catch (AntecedenteInvalidoException e) {
            return guardada(modelo, solicitud, valores(solicitud), Map.of(e.campo(), e.getMessage()));
        }
    }

    @PostMapping(BASE + "/{id}/devolver")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C') and hasAuthority('PERMISO_AFI_X')")
    public String devolver(@PathVariable long id, @RequestParam int version,
            @RequestParam(defaultValue = "") String motivo, Model modelo, RedirectAttributes redireccion) {
        Solicitud solicitud = solicitudes.leer(id);
        try {
            solicitudes.devolver(id, version, motivo);
            redireccion.addFlashAttribute(MENSAJE, "Solicitud devuelta para corregir");
            return redirigir(id);
        } catch (AfiliadoInvalidoException e) {
            return guardada(modelo, solicitud, valores(solicitud), Map.of(e.campo(), e.getMessage()));
        }
    }

    @PostMapping(BASE + "/{id}/rechazar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C') and hasAuthority('PERMISO_AFI_X')")
    public String rechazar(@PathVariable long id, @RequestParam int version,
            @RequestParam(defaultValue = "") String motivo, Model modelo, RedirectAttributes redireccion) {
        Solicitud solicitud = solicitudes.leer(id);
        try {
            solicitudes.rechazar(id, version, motivo);
            redireccion.addFlashAttribute(MENSAJE, "Solicitud rechazada");
            return redirigir(id);
        } catch (AfiliadoInvalidoException e) {
            return guardada(modelo, solicitud, valores(solicitud), Map.of(e.campo(), e.getMessage()));
        }
    }

    @PostMapping(BASE + "/{id}/registrar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C')")
    public String registrar(@PathVariable long id, @RequestParam int version,
            @RequestParam(name = "fecha_primer_descuento", defaultValue = "") String fecha, Model modelo,
            RedirectAttributes redireccion) {
        Solicitud solicitud = solicitudes.leer(id);
        try {
            solicitudes.registrar(id, version, fecha(fecha));
            redireccion.addFlashAttribute(MENSAJE, "Afiliación registrada");
            return redirigir(id);
        } catch (AfiliadoInvalidoException e) {
            return guardada(modelo, solicitud, valores(solicitud), Map.of(e.campo(), e.getMessage()));
        } catch (AntecedenteInvalidoException e) {
            return guardada(modelo, solicitud, valores(solicitud), Map.of(e.campo(), e.getMessage()));
        }
    }

    private static LocalDate fecha(String texto) {
        if (texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            throw new AfiliadoInvalidoException("fecha_primer_descuento", "La fecha no es válida");
        }
    }

    @PostMapping(BASE + "/{id}/adjuntos/{clase}")
    @PreAuthorize("hasAuthority('PERMISO_AFI_M')")
    public String adjuntar(@PathVariable long id, @PathVariable Adjunto clase, @RequestParam int version,
            @RequestParam(required = false) MultipartFile archivo, RedirectAttributes redireccion) {
        try {
            adjuntos.adjuntar(id, version, clase, archivo == null ? null : archivo.getOriginalFilename(),
                    archivo == null ? null : archivo.getBytes());
            redireccion.addFlashAttribute(MENSAJE, "Documento adjuntado");
        } catch (AfiliadoInvalidoException e) {
            redireccion.addFlashAttribute("errorAdjunto", e.getMessage());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return redirigir(id) + "#adjuntos";
    }

    @PostMapping(BASE + "/{id}/adjuntos/{clase}/quitar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_M')")
    public String quitar(@PathVariable long id, @PathVariable Adjunto clase, @RequestParam int version,
            RedirectAttributes redireccion) {
        try {
            adjuntos.quitar(id, version, clase);
            redireccion.addFlashAttribute(MENSAJE, "Documento quitado");
        } catch (AfiliadoInvalidoException e) {
            redireccion.addFlashAttribute("errorAdjunto", e.getMessage());
        }
        return redirigir(id) + "#adjuntos";
    }

    // ------------------------------------------------------------------ armado de la pantalla

    private String nueva(Model modelo, Rut rut, Map<String, String> valores, Map<String, String> errores) {
        modelo.addAttribute("solicitud", null);
        modelo.addAttribute("nueva", true);
        modelo.addAttribute("editable", true);
        modelo.addAttribute("titulo", "Nueva solicitud de incorporación");
        return comun(modelo, rut, valores, errores);
    }

    private String guardada(Model modelo, Solicitud solicitud, Map<String, String> valores,
            Map<String, String> errores) {
        DatosFicha d = solicitud.datos();
        modelo.addAttribute("solicitud", solicitud);
        modelo.addAttribute("nueva", false);
        modelo.addAttribute("editable", solicitud.estado() == Estado.EN_PREPARACION && puede("M"));
        modelo.addAttribute("titulo", "Solicitud " + solicitud.folioAnio() + "-" + solicitud.folio() + " · "
                + d.nombres() + " " + d.apellidoPaterno());
        Map<Adjunto, DocumentoGuardado> subidos = adjuntos.listar(solicitud.id());
        List<FilaAdjunto> filas = Arrays.stream(Adjunto.values()).map(a -> new FilaAdjunto(a, subidos.get(a))).toList();
        modelo.addAttribute("adjuntos", filas);
        boolean resuelve = solicitud.estado() == Estado.EN_REVISION && puede("CX");
        Long yo = usuarioActual.getIfAvailable() == null ? null : usuarioActual.getObject().id().orElse(null);
        modelo.addAttribute("resuelve", resuelve);
        modelo.addAttribute("propia",
                yo != null && (yo.equals(solicitud.creadaPor()) || yo.equals(solicitud.enviadaPor())));
        modelo.addAttribute("registrable", solicitud.estado() == Estado.APROBADA && puede("C"));
        return comun(modelo, solicitud.rut(), valores, errores);
    }

    private String comun(Model modelo, Rut rut, Map<String, String> valores, Map<String, String> errores) {
        modelo.addAttribute("rutNormalizado", rut.valor());
        modelo.addAttribute("rutFormateado", rut.formateado());
        modelo.addAttribute("v", valores);
        modelo.addAttribute(ERRORES, errores);
        modelo.addAttribute("pestana", AfiliadosControlador.pestana(errores));
        listas.agregar(modelo, valores);
        return VISTA_SOLICITUD;
    }

    private static Map<String, String> valores(Solicitud solicitud) {
        Map<String, String> valores = FormularioFicha.valores(solicitud.datos());
        valores.put("version", String.valueOf(solicitud.version()));
        return valores;
    }

    private boolean puede(String acciones) {
        return alcances.de(AfiliadosServicio.MODULO_MATRIZ, acciones).esTotal();
    }

    private static String redirigir(long id) {
        return "redirect:" + BASE + "/" + id;
    }
}
