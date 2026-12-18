package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.AfiliadosControlador.Opcion;
import cl.mineduc.bienestar.afiliado.internal.AdjuntosServicio.Descarga;
import cl.mineduc.bienestar.afiliado.internal.DesafiliacionesServicio.Desafiliacion;
import cl.mineduc.bienestar.afiliado.internal.EstadosServicio.Cambio;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.comun.NombresDeUsuarios;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.Acuerdos;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Estado e historial de un afiliado (RF-AFI-003, RF-AFI-004; E2-P3.3): morosidad manual, desafiliaciones con la
 * resolución del Consejo y el historial de cambios. Se abre desde la ficha. Los permisos y el alcance por región los
 * aplican los servicios; aquí solo se decide qué acciones se ofrecen.
 *
 * <p>Los datos de cada acción viajan en el cuerpo de un POST; las direcciones solo llevan ids.
 */
@Controller
class EstadosControlador {

    private static final String VISTA = "afiliado/estado";
    private static final String MENSAJE = "mensaje";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private static final Map<String, String> ESTADOS = mapa("VIGENTE", "Vigente", "RENUNCIADO", "Renunciado",
            "FALLECIDO", "Fallecido", "DESAFILIADO", "Desafiliado");
    private static final Map<String, String> ATRIBUTOS = mapa(EstadosServicio.ESTADO, "Estado de la afiliación",
            EstadosServicio.MOROSIDAD, "Morosidad", EstadosServicio.HABILITACION, "Habilitación");
    private static final Map<String, String> MOTIVOS = mapa("RENUNCIA", "Renuncia", "FALLECIMIENTO", "Fallecimiento",
            "DESVINCULACION", "Desvinculación", "NO_PAGO_APORTE", "No pago de aporte", "PERMISO_SIN_GOCE",
            "Permiso sin goce de sueldo", "OTRO", "Otro");

    /** Fila del historial, ya con textos para mostrar. */
    public record FilaHistorial(String cuando, String atributo, String cambio, String motivo, String quien) {
    }

    /** Una desafiliación, ya con textos para mostrar. */
    public record FilaDesafiliacion(long id, int version, String folio, String motivo, String detalle,
            String solicitada, boolean conRespaldo, boolean pendiente, String resolucion, String acuerdo,
            String baja) {
    }

    private final AfiliadosServicio afiliados;
    private final EstadosServicio estados;
    private final DesafiliacionesServicio desafiliaciones;
    private final Acuerdos acuerdos;
    private final NombresDeUsuarios nombres;
    private final AlcanceActual alcances;

    EstadosControlador(AfiliadosServicio afiliados, EstadosServicio estados, DesafiliacionesServicio desafiliaciones,
            Acuerdos acuerdos, NombresDeUsuarios nombres, AlcanceActual alcances) {
        this.afiliados = afiliados;
        this.estados = estados;
        this.desafiliaciones = desafiliaciones;
        this.acuerdos = acuerdos;
        this.nombres = nombres;
        this.alcances = alcances;
    }

    @GetMapping("/afiliados/{id}/estado")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public String ver(@PathVariable long id, Model modelo) {
        return pantalla(modelo, id, Map.of());
    }

    @PostMapping("/afiliados/{id}/estado/morosidad")
    @PreAuthorize("hasAuthority('PERMISO_AFI_M') and hasAuthority('PERMISO_AFI_X')")
    public String morosidad(@PathVariable long id, @RequestParam int version, @RequestParam boolean moroso,
            @RequestParam(defaultValue = "") String motivo, Model modelo, RedirectAttributes redireccion) {
        try {
            estados.cambiarMorosidad(id, version, moroso, motivo);
            redireccion.addFlashAttribute(MENSAJE, moroso ? "Afiliado marcado como moroso" : "Morosidad quitada");
            return volver(id);
        } catch (AfiliadoInvalidoException e) {
            return pantalla(modelo, id, Map.of(e.campo(), e.getMessage()));
        }
    }

    @PostMapping("/afiliados/{id}/estado/renuncia")
    @PreAuthorize("hasAuthority('PERMISO_AFI_C')")
    public String solicitarRenuncia(@PathVariable long id,
            @RequestParam(name = "fecha_solicitud", defaultValue = "") String fecha,
            @RequestParam(required = false) MultipartFile archivo, Model modelo, RedirectAttributes redireccion) {
        try {
            desafiliaciones.solicitarRenuncia(id, fecha("fecha_solicitud", fecha),
                    archivo == null ? null : archivo.getOriginalFilename(), archivo == null ? null : archivo.getBytes());
            redireccion.addFlashAttribute(MENSAJE, "Solicitud de renuncia registrada. Espera la resolución del Consejo");
            return volver(id);
        } catch (AfiliadoInvalidoException e) {
            return pantalla(modelo, id, Map.of(e.campo(), e.getMessage()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @PostMapping("/afiliados/{id}/estado/renuncia/{desafiliacion}/resolver")
    @PreAuthorize("hasAuthority('PERMISO_AFI_M') and hasAuthority('PERMISO_AFI_X')")
    public String resolver(@PathVariable long id, @PathVariable long desafiliacion, @RequestParam int version,
            @RequestParam(required = false) Long acuerdo, @RequestParam(defaultValue = "") String resolucion,
            @RequestParam(defaultValue = "") String fecha, Model modelo, RedirectAttributes redireccion) {
        propia(id, desafiliacion);
        try {
            boolean acepta = "ACEPTA".equals(resolucion);
            if (!acepta && !"RECHAZA".equals(resolucion)) {
                throw new AfiliadoInvalidoException("resolucion", "Debe elegir la resolución del Consejo");
            }
            desafiliaciones.resolverRenuncia(desafiliacion, version, acuerdo, acepta,
                    acepta ? fecha("fecha", fecha) : null);
            redireccion.addFlashAttribute(MENSAJE, acepta ? "Renuncia aceptada: el afiliado quedó Renunciado"
                    : "Renuncia rechazada: el afiliado sigue vigente");
            return volver(id);
        } catch (AfiliadoInvalidoException e) {
            return pantalla(modelo, id, Map.of(e.campo(), e.getMessage()));
        }
    }

    @PostMapping("/afiliados/{id}/estado/baja")
    @PreAuthorize("hasAuthority('PERMISO_AFI_M') and hasAuthority('PERMISO_AFI_X')")
    public String baja(@PathVariable long id, @RequestParam int version, @RequestParam(defaultValue = "") String motivo,
            @RequestParam(defaultValue = "") String detalle, @RequestParam(defaultValue = "") String fecha, Model modelo,
            RedirectAttributes redireccion) {
        try {
            desafiliaciones.darDeBaja(id, version, motivo, detalle, fecha("fecha", fecha));
            redireccion.addFlashAttribute(MENSAJE, "Baja registrada");
            return volver(id);
        } catch (AfiliadoInvalidoException e) {
            return pantalla(modelo, id, Map.of(e.campo(), e.getMessage()));
        }
    }

    /** El respaldo de la solicitud de renuncia, siempre como archivo adjunto. */
    @GetMapping("/afiliados/{id}/estado/renuncia/{desafiliacion}/respaldo")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public ResponseEntity<byte[]> respaldo(@PathVariable long id, @PathVariable long desafiliacion) {
        propia(id, desafiliacion);
        Descarga descarga = desafiliaciones.respaldo(desafiliacion);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(descarga.documento().nombre(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(descarga.documento().mime())).body(descarga.contenido());
    }

    // ------------------------------------------------------------------ armado de la pantalla

    /** La desafiliación de la dirección debe ser de ese afiliado, que además el usuario puede ver. */
    private void propia(long afiliadoId, long desafiliacionId) {
        if (desafiliaciones.listar(afiliadoId).stream().noneMatch(d -> d.id() == desafiliacionId)) {
            throw new NoSuchElementException("No existe la desafiliación " + desafiliacionId);
        }
    }

    private String pantalla(Model modelo, long id, Map<String, String> errores) {
        Ficha ficha = afiliados.ficha(id);
        boolean vigente = "VIGENTE".equals(ficha.estado());
        List<Desafiliacion> lista = desafiliaciones.listar(id);
        boolean pendiente = lista.stream().anyMatch(Desafiliacion::pendiente);
        List<Cambio> cambios = estados.historial(id);
        Map<Long, String> quienes = nombres.de(cambios.stream().map(Cambio::cambiadoPor).toList());
        boolean cambia = puede("MX");

        modelo.addAttribute("ficha", ficha);
        modelo.addAttribute("titulo", titulo(ficha));
        modelo.addAttribute("rutFormateado", ficha.rut().formateado());
        modelo.addAttribute("estado", ESTADOS.getOrDefault(ficha.estado(), ficha.estado()));
        modelo.addAttribute("vigente", vigente);
        modelo.addAttribute("errores", errores);
        modelo.addAttribute("puedeMorosidad", cambia && vigente);
        modelo.addAttribute("puedeSolicitar", puede("C") && vigente && !pendiente);
        modelo.addAttribute("puedeResolver", cambia && vigente);
        modelo.addAttribute("hayPendiente", pendiente);
        modelo.addAttribute("hoy", LocalDate.now(ValidadorFicha.ZONA).toString());
        modelo.addAttribute("desafiliaciones", lista.stream().map(this::fila).toList());
        modelo.addAttribute("historial", cambios.stream().map(c -> fila(c, quienes)).toList());
        modelo.addAttribute("motivosBaja", DesafiliacionesServicio.MOTIVOS_BAJA.stream()
                .map(m -> new Opcion(m, MOTIVOS.get(m))).sorted(java.util.Comparator.comparing(Opcion::etiqueta))
                .toList());
        modelo.addAttribute("acuerdos", acuerdos.recientes(LocalDate.now(ValidadorFicha.ZONA).minusYears(2)).stream()
                .map(a -> new Opcion(String.valueOf(a.id()), a.referencia() + " · " + a.materia())).toList());
        return VISTA;
    }

    private FilaDesafiliacion fila(Desafiliacion d) {
        String acuerdo = d.acuerdoId() == null ? null
                : acuerdos.buscar(d.acuerdoId()).map(Acuerdo::referencia).orElse(null);
        String resolucion = d.resolucion() == null ? null
                : "ACEPTA".equals(d.resolucion()) ? "Aceptada" : "Rechazada";
        return new FilaDesafiliacion(d.id(), d.version(), d.folio(), MOTIVOS.getOrDefault(d.motivo(), d.motivo()),
                d.detalle(), d.fechaSolicitud() == null ? null : d.fechaSolicitud().format(FECHA),
                d.documentoId() != null, d.pendiente(), resolucion, acuerdo,
                d.fecha() == null ? null : d.fecha().format(FECHA));
    }

    private static FilaHistorial fila(Cambio c, Map<Long, String> quienes) {
        String cambio = valor(c.atributo(), c.anterior()) + " → " + valor(c.atributo(), c.nuevo());
        return new FilaHistorial(c.cambiadoEn().atZoneSameInstant(ValidadorFicha.ZONA).format(FECHA_HORA),
                ATRIBUTOS.getOrDefault(c.atributo(), c.atributo()), cambio, c.motivo(),
                c.cambiadoPor() == null ? "Sistema" : quienes.getOrDefault(c.cambiadoPor(), "Usuario eliminado"));
    }

    private static String valor(String atributo, String valor) {
        if (valor == null) {
            return "—";
        }
        if (EstadosServicio.ESTADO.equals(atributo)) {
            return ESTADOS.getOrDefault(valor, valor);
        }
        return EstadosServicio.SI.equals(valor) ? "Sí" : EstadosServicio.NO.equals(valor) ? "No" : valor;
    }

    private static String titulo(Ficha ficha) {
        DatosFicha d = ficha.datos();
        return java.util.stream.Stream.of(d.nombres(), d.apellidoPaterno(), d.apellidoMaterno())
                .filter(s -> s != null).collect(Collectors.joining(" "));
    }

    private boolean puede(String acciones) {
        return alcances.de(AfiliadosServicio.MODULO_MATRIZ, acciones).esTotal();
    }

    private static LocalDate fecha(String campo, String texto) {
        if (texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            throw new AfiliadoInvalidoException(campo, "La fecha no es válida");
        }
    }

    private static String volver(long id) {
        return "redirect:/afiliados/" + id + "/estado";
    }

    private static Map<String, String> mapa(String... pares) {
        Map<String, String> mapa = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            mapa.put(pares[i], pares[i + 1]);
        }
        return mapa;
    }
}
