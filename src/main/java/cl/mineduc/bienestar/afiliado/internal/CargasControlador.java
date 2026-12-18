package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.AfiliadosControlador.Opcion;
import cl.mineduc.bienestar.afiliado.internal.CargasServicio.Carga;
import cl.mineduc.bienestar.afiliado.internal.CargasServicio.DatosCarga;
import cl.mineduc.bienestar.afiliado.internal.CargasServicio.Prorroga;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.format.annotation.DateTimeFormat;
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
 * Pantalla PT-08 «Cargas» (RF-CAR-001 y 002; plan E2-P5.3): lista de las cargas de un afiliado con filtros, registro
 * con el respaldo, y la carga con sus prórrogas. Las reglas, el permiso y el alcance los aplica el servicio; aquí solo
 * se decide qué acciones se ofrecen. El RUT y los datos de la persona viajan en el cuerpo de un POST, nunca en la
 * dirección.
 */
@Controller
class CargasControlador {

    private static final String LISTA = "afiliado/cargas";
    private static final String DETALLE = "afiliado/carga";
    private static final String MENSAJE = "mensaje";
    private static final String ERRORES = "errores";
    private static final Map<String, String> ESTADOS = Map.of("PENDIENTE", "Pendiente de aprobación",
            "APROBADA", "Aprobada", "RECHAZADA", "Rechazada");

    /** Una carga de la lista, con textos para mostrar. */
    public record FilaCarga(long id, String persona, String parentesco, String estado, String codigoEstado,
            LocalDate inicio, LocalDate termino, boolean vigente) {
    }

    private final AfiliadosServicio afiliados;
    private final CargasServicio cargas;
    private final Catalogos catalogos;

    CargasControlador(AfiliadosServicio afiliados, CargasServicio cargas, Catalogos catalogos) {
        this.afiliados = afiliados;
        this.cargas = cargas;
        this.catalogos = catalogos;
    }

    // ---------------------------------------------------------------- lista

    @GetMapping("/afiliados/{id}/cargas")
    @PreAuthorize("hasAuthority('PERMISO_CAR_V')")
    public String lista(@PathVariable long id, @RequestParam(defaultValue = "") String estado,
            @RequestParam(defaultValue = "") String vigencia, @RequestParam(name = "parentesco_id", required = false)
            Long parentesco, Model modelo) {
        return pantallaLista(modelo, id, estado, vigencia, parentesco, Map.of(), Map.of());
    }

    @PostMapping("/afiliados/{id}/cargas")
    @PreAuthorize("hasAuthority('PERMISO_CAR_C')")
    public String registrar(@PathVariable long id, @RequestParam(defaultValue = "") String rut,
            @RequestParam(defaultValue = "") String nombres,
            @RequestParam(name = "apellido_paterno", defaultValue = "") String paterno,
            @RequestParam(name = "apellido_materno", defaultValue = "") String materno,
            @RequestParam(defaultValue = "") String sexo,
            @RequestParam(name = "fecha_nacimiento", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate nacimiento,
            @RequestParam(name = "parentesco_id", required = false) Long parentesco,
            @RequestParam(defaultValue = "") String rex,
            @RequestParam(name = "fecha_inicio", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate inicio,
            @RequestParam(name = "fecha_termino", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate termino,
            @RequestParam(required = false) MultipartFile archivo, Model modelo, RedirectAttributes redireccion) {
        try {
            long nueva = cargas.registrar(id, new DatosCarga(rut, nombres, paterno, materno, sexo, nacimiento,
                    parentesco, rex, inicio, termino), nombre(archivo), bytes(archivo));
            redireccion.addFlashAttribute(MENSAJE, "Carga registrada. Queda pendiente hasta que la apruebe la Jefatura");
            return "redirect:/cargas/" + nueva;
        } catch (AfiliadoInvalidoException e) {
            Map<String, String> valores = new LinkedHashMap<>();
            valores.put("rut", rut);
            valores.put("nombres", nombres);
            valores.put("apellido_paterno", paterno);
            valores.put("apellido_materno", materno);
            valores.put("sexo", sexo);
            valores.put("fecha_nacimiento", nacimiento == null ? "" : nacimiento.toString());
            valores.put("parentesco_id", parentesco == null ? "" : String.valueOf(parentesco));
            valores.put("rex", rex);
            valores.put("fecha_inicio", inicio == null ? "" : inicio.toString());
            valores.put("fecha_termino", termino == null ? "" : termino.toString());
            return pantallaLista(modelo, id, "", "", null, Map.of(e.campo(), e.getMessage()), valores);
        }
    }

    private String pantallaLista(Model modelo, long id, String estado, String vigencia, Long parentesco,
            Map<String, String> errores, Map<String, String> valores) {
        Ficha ficha = afiliados.ficha(id);
        List<FilaCarga> filas = cargas.listar(id).stream()
                .filter(c -> estado.isEmpty() || c.estado().equals(estado))
                .filter(c -> parentesco == null || c.parentescoId() == parentesco)
                .map(c -> new FilaCarga(c.id(), nombre(c), c.parentesco(), ESTADOS.getOrDefault(c.estado(), c.estado()),
                        c.estado(), c.inicio(), cargas.terminoVigente(c.id()), cargas.disponible(c.id())))
                .filter(f -> !"SI".equals(vigencia) || f.vigente())
                .filter(f -> !"NO".equals(vigencia) || !f.vigente())
                .toList();
        encabezado(modelo, ficha);
        modelo.addAttribute("filas", filas);
        modelo.addAttribute("filtroEstado", estado);
        modelo.addAttribute("filtroVigencia", vigencia);
        modelo.addAttribute("filtroParentesco", parentesco == null ? "" : String.valueOf(parentesco));
        modelo.addAttribute("estados", ESTADOS.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> new Opcion(e.getKey(), e.getValue())).toList());
        modelo.addAttribute("parentescos", parentescos());
        modelo.addAttribute("puedeRegistrar", "VIGENTE".equals(ficha.estado()) && cargas.puedeRegistrar());
        modelo.addAttribute(ERRORES, errores);
        modelo.addAttribute("valores", valores);
        return LISTA;
    }

    // -------------------------------------------------------------- detalle

    @GetMapping("/cargas/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CAR_V')")
    public String ver(@PathVariable long id, Model modelo) {
        return pantallaCarga(modelo, id, Map.of(), Map.of());
    }

    @PostMapping("/cargas/{id}/aprobar")
    @PreAuthorize("hasAuthority('PERMISO_CAR_X')")
    public String aprobar(@PathVariable long id, @RequestParam int version, Model modelo, RedirectAttributes r) {
        return resolver(id, modelo, r, "Carga aprobada", () -> cargas.aprobar(id, version));
    }

    @PostMapping("/cargas/{id}/rechazar")
    @PreAuthorize("hasAuthority('PERMISO_CAR_X')")
    public String rechazar(@PathVariable long id, @RequestParam int version,
            @RequestParam(defaultValue = "") String motivo, Model modelo, RedirectAttributes r) {
        return resolver(id, modelo, r, "Carga rechazada", () -> cargas.rechazar(id, version, motivo));
    }

    @PostMapping("/cargas/{id}/prorrogas")
    @PreAuthorize("hasAuthority('PERMISO_CAR_C')")
    public String prorrogar(@PathVariable long id, @RequestParam(defaultValue = "") String rex,
            @RequestParam(name = "fecha_termino", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate termino, @RequestParam(required = false) MultipartFile archivo, Model modelo,
            RedirectAttributes r) {
        try {
            cargas.registrarProrroga(id, rex, termino, nombre(archivo), bytes(archivo));
            r.addFlashAttribute(MENSAJE, "Prórroga registrada. Vale cuando la apruebe la Jefatura");
            return volver(id);
        } catch (AfiliadoInvalidoException e) {
            return pantallaCarga(modelo, id, Map.of(e.campo(), e.getMessage()), Map.of("rex", rex, "fecha_termino",
                    termino == null ? "" : termino.toString()));
        }
    }

    @PostMapping("/cargas/{id}/prorrogas/{prorroga}/aprobar")
    @PreAuthorize("hasAuthority('PERMISO_CAR_X')")
    public String aprobarProrroga(@PathVariable long id, @PathVariable long prorroga, @RequestParam int version,
            Model modelo, RedirectAttributes r) {
        propia(id, prorroga);
        return resolver(id, modelo, r, "Prórroga aprobada", () -> cargas.aprobarProrroga(prorroga, version));
    }

    @PostMapping("/cargas/{id}/prorrogas/{prorroga}/rechazar")
    @PreAuthorize("hasAuthority('PERMISO_CAR_X')")
    public String rechazarProrroga(@PathVariable long id, @PathVariable long prorroga, @RequestParam int version,
            @RequestParam(defaultValue = "") String motivo, Model modelo, RedirectAttributes r) {
        propia(id, prorroga);
        return resolver(id, modelo, r, "Prórroga rechazada", () -> cargas.rechazarProrroga(prorroga, version, motivo));
    }

    @GetMapping("/cargas/{id}/respaldo")
    @PreAuthorize("hasAuthority('PERMISO_CAR_V')")
    public ResponseEntity<byte[]> respaldo(@PathVariable long id) {
        return descarga(cargas.respaldo(id));
    }

    @GetMapping("/cargas/{id}/prorrogas/{prorroga}/respaldo")
    @PreAuthorize("hasAuthority('PERMISO_CAR_V')")
    public ResponseEntity<byte[]> respaldoProrroga(@PathVariable long id, @PathVariable long prorroga) {
        propia(id, prorroga);
        return descarga(cargas.respaldoProrroga(prorroga));
    }

    private String pantallaCarga(Model modelo, long id, Map<String, String> errores, Map<String, String> valores) {
        Carga carga = cargas.leer(id);
        Ficha ficha = afiliados.ficha(carga.afiliadoId());
        List<Prorroga> prorrogas = cargas.prorrogas(id);
        boolean pendiente = prorrogas.stream().anyMatch(p -> CargasServicio.PENDIENTE.equals(p.estado()));
        encabezado(modelo, ficha);
        modelo.addAttribute("carga", carga);
        modelo.addAttribute("nombreCarga", nombre(carga));
        modelo.addAttribute("estadoCarga", ESTADOS.getOrDefault(carga.estado(), carga.estado()));
        modelo.addAttribute("terminoVigente", cargas.terminoVigente(id));
        modelo.addAttribute("vigente", cargas.disponible(id));
        modelo.addAttribute("prorrogas", prorrogas.stream().map(p -> new FilaProrroga(p, ESTADOS
                .getOrDefault(p.estado(), p.estado()))).toList());
        modelo.addAttribute("puedeAprobar", cargas.puedeAprobar());
        modelo.addAttribute("puedeProrrogar", cargas.puedeRegistrar() && CargasServicio.APROBADA.equals(carga.estado())
                && !pendiente);
        modelo.addAttribute(ERRORES, errores);
        modelo.addAttribute("valores", valores);
        return DETALLE;
    }

    /** Una prórroga con su estado en texto. */
    public record FilaProrroga(Prorroga prorroga, String estado) {
    }

    private String resolver(long id, Model modelo, RedirectAttributes redireccion, String mensaje, Runnable accion) {
        try {
            accion.run();
            redireccion.addFlashAttribute(MENSAJE, mensaje);
            return volver(id);
        } catch (AfiliadoInvalidoException e) {
            return pantallaCarga(modelo, id, Map.of(e.campo(), e.getMessage()), Map.of());
        }
    }

    // ----------------------------------------------------------------- apoyo

    /** La prórroga de la dirección debe ser de esa carga, que además el usuario puede ver. */
    private void propia(long cargaId, long prorrogaId) {
        if (cargas.prorrogas(cargaId).stream().noneMatch(p -> p.id() == prorrogaId)) {
            throw new NoSuchElementException("No existe la prórroga " + prorrogaId);
        }
    }

    private void encabezado(Model modelo, Ficha ficha) {
        DatosFicha d = ficha.datos();
        modelo.addAttribute("ficha", ficha);
        modelo.addAttribute("titulo", Stream.of(d.nombres(), d.apellidoPaterno(), d.apellidoMaterno())
                .filter(s -> s != null).collect(Collectors.joining(" ")));
        modelo.addAttribute("rutFormateado", ficha.rut().formateado());
    }

    private List<Opcion> parentescos() {
        return catalogos.vigentes(Catalogo.PARENTESCO).stream()
                .map((ValorCatalogo v) -> new Opcion(String.valueOf(v.id()), v.nombre()))
                .sorted(Comparator.comparing(Opcion::etiqueta)).toList();
    }

    private static String nombre(Carga c) {
        return Stream.of(c.nombres(), c.apellidoPaterno(), c.apellidoMaterno()).filter(s -> s != null)
                .collect(Collectors.joining(" "));
    }

    private static String nombre(MultipartFile archivo) {
        return archivo == null ? null : archivo.getOriginalFilename();
    }

    private static byte[] bytes(MultipartFile archivo) {
        try {
            return archivo == null ? null : archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ResponseEntity<byte[]> descarga(AdjuntosServicio.Descarga d) {
        // Siempre como descarga, nunca abierto dentro del sistema: el archivo lo subió otra persona
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(d.documento().nombre(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(d.documento().mime())).body(d.contenido());
    }

    private static String volver(long id) {
        return "redirect:/cargas/" + id;
    }
}
