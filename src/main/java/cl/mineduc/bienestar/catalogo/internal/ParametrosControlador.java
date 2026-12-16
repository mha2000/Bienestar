package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.catalogo.internal.CatalogosControlador.Opcion;
import cl.mineduc.bienestar.catalogo.internal.ParametrosServicio.DatosParametro;
import cl.mineduc.bienestar.catalogo.internal.ParametrosServicio.Filtro;
import cl.mineduc.bienestar.catalogo.internal.ParametrosServicio.Parametro;
import cl.mineduc.bienestar.comun.ExportadorTabular;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.Acuerdos;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * PT-05, Parámetros (RF-CAT-004, RN-056; P-02): grilla, ficha y nueva versión (S-2). Ver con V; crear con C;
 * modificar y nueva versión con M; exportar con E.
 */
@Controller
class ParametrosControlador {

    /** Fila de la grilla, con los valores ya formateados. */
    public record VistaFila(long id, String codigo, String valor, String vigencia, String definidoPor,
            String acuerdo) {
    }

    private final ParametrosServicio servicio;
    private final Acuerdos acuerdos;

    ParametrosControlador(ParametrosServicio servicio, Acuerdos acuerdos) {
        this.servicio = servicio;
        this.acuerdos = acuerdos;
    }

    @GetMapping("/catalogos/parametros")
    @PreAuthorize("hasAuthority('PERMISO_CAT_V')")
    public String grilla(@RequestParam(required = false) String texto,
            @RequestParam(required = false) String vigentesAl, @RequestParam(defaultValue = "1") int pagina,
            Model modelo) {
        Filtro filtro = filtro(texto, vigentesAl, pagina);
        ParametrosServicio.Pagina resultado = servicio.buscar(filtro);
        Map<Long, String> referencias = new HashMap<>();
        modelo.addAttribute("filtro", filtro);
        modelo.addAttribute("vigentesAl", filtro.vigentesAl() == null ? null : filtro.vigentesAl().toString());
        modelo.addAttribute("resultado", resultado);
        modelo.addAttribute("filas", resultado.filas().stream().map(p -> vista(p, referencias)).toList());
        return "catalogo/parametros";
    }

    @GetMapping("/catalogos/parametros/exportar")
    @PreAuthorize("hasAuthority('PERMISO_CAT_E')")
    public ResponseEntity<byte[]> exportar(@RequestParam(required = false) String texto,
            @RequestParam(required = false) String vigentesAl, @RequestParam(defaultValue = "csv") String formato) {
        ExportadorTabular.Archivo archivo = servicio.exportar(filtro(texto, vigentesAl, 1), formato);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(archivo.nombre()).build().toString())
                .contentType(MediaType.parseMediaType(archivo.tipo())).body(archivo.contenido());
    }

    @GetMapping("/catalogos/parametros/nuevo")
    @PreAuthorize("hasAuthority('PERMISO_CAT_C')")
    public String nuevo(Model modelo) {
        Map<String, String> valores = new HashMap<>();
        valores.put("vigente_desde", LocalDate.of(Formatos.hoy().getYear() + 1, 1, 1).toString());
        return ficha(modelo, null, valores, null);
    }

    @PostMapping("/catalogos/parametros")
    @PreAuthorize("hasAuthority('PERMISO_CAT_C')")
    public String crear(@RequestParam Map<String, String> campos, Model modelo, RedirectAttributes redireccion) {
        try {
            long id = servicio.crear(datos(campos));
            redireccion.addFlashAttribute("mensaje", "Parámetro guardado");
            return "redirect:/catalogos/parametros/" + id;
        } catch (CatalogoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, null, campos, null);
        }
    }

    @GetMapping("/catalogos/parametros/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CAT_V')")
    public String ver(@PathVariable long id, Model modelo) {
        Parametro p = servicio.leer(id);
        Map<String, String> valores = new HashMap<>();
        valores.put("codigo", p.codigo());
        valores.put("valor", Formatos.numero(p.valor()));
        valores.put("definido_por", p.definidoPor());
        if (p.futuro(Formatos.hoy())) {
            valores.put("vigente_desde", p.vigenteDesde().toString());
            valores.put("vigente_hasta", p.vigenteHasta() == null ? "" : p.vigenteHasta().toString());
            valores.put("acuerdo_id", p.acuerdoId() == null ? "" : String.valueOf(p.acuerdoId()));
        }
        return ficha(modelo, p, valores, null);
    }

    /** S-2: modificar un parámetro que aún no empieza. */
    @PostMapping("/catalogos/parametros/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CAT_M')")
    public String modificar(@PathVariable long id, @RequestParam Map<String, String> campos, Model modelo,
            RedirectAttributes redireccion) {
        Parametro p = servicio.leer(id);
        try {
            servicio.modificar(id, datos(campos));
            redireccion.addFlashAttribute("mensaje", "Parámetro guardado");
            return "redirect:/catalogos/parametros/" + id;
        } catch (CatalogoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, p, conCodigo(campos, p), null);
        }
    }

    /** S-2: nueva versión de un parámetro vigente, desde la fecha indicada. */
    @PostMapping("/catalogos/parametros/{id}/version")
    @PreAuthorize("hasAuthority('PERMISO_CAT_M')")
    public String nuevaVersion(@PathVariable long id, @RequestParam Map<String, String> campos, Model modelo,
            RedirectAttributes redireccion) {
        Parametro p = servicio.leer(id);
        try {
            long nuevo = servicio.nuevaVersion(id, datos(campos));
            redireccion.addFlashAttribute("mensaje", "Nueva versión creada");
            return "redirect:/catalogos/parametros/" + nuevo;
        } catch (CatalogoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, p, conCodigo(campos, p), "version");
        }
    }

    private String ficha(Model modelo, Parametro p, Map<String, String> valores, String modo) {
        boolean futuro = p == null || p.futuro(Formatos.hoy());
        modelo.addAttribute("parametro", p);
        modelo.addAttribute("titulo", p == null ? "Nuevo parámetro" : p.codigo());
        modelo.addAttribute("valores", valores);
        modelo.addAttribute("modo", modo != null ? modo : futuro ? "guardar" : "version");
        modelo.addAttribute("vigencia", p == null ? null : vigencia(p));
        List<Acuerdo> lista = new ArrayList<>(acuerdos.recientes(LocalDate.of(Formatos.hoy().getYear() - 2, 1, 1)));
        if (p != null && p.acuerdoId() != null && lista.stream().noneMatch(a -> a.id() == p.acuerdoId())) {
            acuerdos.buscar(p.acuerdoId()).ifPresent(a -> lista.add(0, a));
        }
        modelo.addAttribute("acuerdos", lista.stream()
                .map(a -> new Opcion(String.valueOf(a.id()), ReglasControlador.etiqueta(a))).toList());
        return "catalogo/parametro";
    }

    private static Map<String, String> conCodigo(Map<String, String> campos, Parametro p) {
        Map<String, String> valores = new HashMap<>(campos);
        valores.put("codigo", p.codigo());
        return valores;
    }

    private static DatosParametro datos(Map<String, String> campos) {
        return new DatosParametro(campos.get("codigo"),
                Formatos.leerDecimal("valor", campos.get("valor"), "El valor debe ser un número"),
                Formatos.leerFecha("vigente_desde", campos.get("vigente_desde"), "La fecha no es válida"),
                Formatos.leerFecha("vigente_hasta", campos.get("vigente_hasta"), "La fecha no es válida"),
                campos.get("definido_por"),
                Formatos.leerId("acuerdo_id", campos.get("acuerdo_id"), "Debe indicar el acuerdo del Consejo"));
    }

    private static Filtro filtro(String texto, String vigentesAl, int pagina) {
        LocalDate al;
        try {
            al = Formatos.leerFecha("vigentesAl", vigentesAl, "");
        } catch (CatalogoInvalidoException e) {
            al = null;
        }
        return new Filtro(texto, al, pagina);
    }

    private static String vigencia(Parametro p) {
        return Formatos.fecha(p.vigenteDesde()) + " a "
                + (p.vigenteHasta() == null ? "—" : Formatos.fecha(p.vigenteHasta()));
    }

    private VistaFila vista(Parametro p, Map<Long, String> referencias) {
        String acuerdo = p.acuerdoId() == null ? "" : referencias.computeIfAbsent(p.acuerdoId(),
                id -> acuerdos.buscar(id).map(a -> a.sesion() + " · N.º " + a.numero()).orElse(""));
        return new VistaFila(p.id(), p.codigo(), Formatos.numero(p.valor()), vigencia(p),
                p.definidoPor() == null ? "" : p.definidoPor(), acuerdo);
    }
}
