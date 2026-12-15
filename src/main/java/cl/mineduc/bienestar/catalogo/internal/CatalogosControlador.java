package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.ReglaVigente;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.catalogo.internal.Campo.Tipo;
import cl.mineduc.bienestar.catalogo.internal.CatalogosServicio.Registro;
import cl.mineduc.bienestar.comun.ExportadorTabular;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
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

/** PT-05 Catálogos: lista de catálogos, grilla y ficha genéricas (RF-CAT-001, D-P6-4; P-02). */
@Controller
class CatalogosControlador {

    /** Datos de un catálogo para las plantillas. */
    public record VistaCatalogo(String ruta, String titulo, String singular, String nuevo, boolean conCodigo) {
    }

    /** Catálogo en la lista agrupada, con su cantidad de valores activos. */
    public record Resumen(String ruta, String titulo, long activos) {
    }

    /** Pantalla propia que se muestra en un grupo de la lista, por ejemplo «Reglas y topes». */
    public record Enlace(String ruta, String titulo) {
    }

    /** Grupo de catálogos de la lista, con sus pantallas propias. */
    public record Grupo(String nombre, List<Resumen> catalogos, List<Enlace> pantallas) {
    }

    /** Pantallas propias del grupo Beneficios (P6B). */
    static final List<Enlace> PANTALLAS_BENEFICIOS = List.of(new Enlace("reglas", "Reglas y topes"),
            new Enlace("parametros", "Parámetros"), new Enlace("procesos", "Procesos anuales"));

    /**
     * Campo de la ficha. {@code tipo} es TEXTO, OPCION, REFERENCIA, ENTERO o SINO; {@code ayuda} es nula si no hay
     * texto de ayuda.
     */
    public record VistaCampo(String columna, String etiqueta, String tipo, int largo, boolean obligatorio,
            List<Opcion> opciones, String ayuda) {
    }

    /** Opción de una lista de selección. */
    public record Opcion(String valor, String etiqueta) {
    }

    /** Filtro por nivel superior de la grilla: provincia o región. */
    public record FiltroNivel(String parametro, String etiqueta, Long elegido, List<Opcion> opciones) {
    }

    private final CatalogosServicio servicio;
    private final ListadoCatalogo listado;
    private final ExportacionCatalogo exportacion;
    private final ReglasServicio reglas;

    CatalogosControlador(CatalogosServicio servicio, ListadoCatalogo listado, ExportacionCatalogo exportacion,
            ReglasServicio reglas) {
        this.servicio = servicio;
        this.listado = listado;
        this.exportacion = exportacion;
        this.reglas = reglas;
    }

    @GetMapping("/catalogos")
    @PreAuthorize("hasAuthority('PERMISO_CAT_V')")
    public String lista(Model modelo) {
        List<Grupo> grupos = new ArrayList<>();
        for (String grupo : DefinicionCatalogo.GRUPOS) {
            grupos.add(new Grupo(grupo, DefinicionCatalogo.todas().stream().filter(d -> d.grupo().equals(grupo))
                    .map(d -> new Resumen(d.ruta(), d.titulo(), listado.activos(d))).toList(),
                    "Beneficios".equals(grupo) ? PANTALLAS_BENEFICIOS : List.of()));
        }
        modelo.addAttribute("grupos", grupos);
        return "catalogo/catalogos";
    }

    @GetMapping("/catalogos/{ruta}")
    @PreAuthorize("hasAuthority('PERMISO_CAT_V')")
    public String grilla(@PathVariable String ruta, @RequestParam(required = false) String texto,
            @RequestParam(required = false) String estado, @RequestParam(required = false) Long padre,
            @RequestParam(required = false) Long abuelo, @RequestParam(defaultValue = "nombre") String orden,
            @RequestParam(defaultValue = "asc") String direccion, @RequestParam(defaultValue = "1") int pagina,
            Model modelo) {
        DefinicionCatalogo d = definicion(ruta);
        ListadoCatalogo.Filtro filtro = new ListadoCatalogo.Filtro(texto, estado, padre, abuelo, orden, direccion,
                pagina);
        modelo.addAttribute("catalogo", vista(d));
        modelo.addAttribute("filtro", filtro);
        modelo.addAttribute("resultado", listado.buscar(d, filtro));
        modelo.addAttribute("niveles", niveles(d, filtro));
        return "catalogo/grilla";
    }

    /** RN-030: exporta la grilla con los filtros aplicados; solo con E en P-02. */
    @GetMapping("/catalogos/{ruta}/exportar")
    @PreAuthorize("hasAuthority('PERMISO_CAT_E')")
    public ResponseEntity<byte[]> exportar(@PathVariable String ruta, @RequestParam(required = false) String texto,
            @RequestParam(required = false) String estado, @RequestParam(required = false) Long padre,
            @RequestParam(required = false) Long abuelo, @RequestParam(defaultValue = "nombre") String orden,
            @RequestParam(defaultValue = "asc") String direccion, @RequestParam(defaultValue = "csv") String formato) {
        DefinicionCatalogo d = definicion(ruta);
        ExportadorTabular.Archivo archivo = exportacion.exportar(d,
                new ListadoCatalogo.Filtro(texto, estado, padre, abuelo, orden, direccion, 1), formato);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(archivo.nombre()).build().toString())
                .contentType(MediaType.parseMediaType(archivo.tipo()))
                .body(archivo.contenido());
    }

    @GetMapping("/catalogos/{ruta}/nuevo")
    @PreAuthorize("hasAuthority('PERMISO_CAT_C')")
    public String nuevo(@PathVariable String ruta, Model modelo) {
        DefinicionCatalogo d = definicion(ruta);
        return ficha(modelo, d, null, new HashMap<>(), true);
    }

    @PostMapping("/catalogos/{ruta}")
    @PreAuthorize("hasAuthority('PERMISO_CAT_C')")
    public String crear(@PathVariable String ruta, @RequestParam Map<String, String> campos, Model modelo,
            RedirectAttributes redireccion) {
        DefinicionCatalogo d = definicion(ruta);
        try {
            long id = servicio.crear(d.catalogo(), campos);
            redireccion.addFlashAttribute("mensaje", "Valor guardado");
            return "redirect:/catalogos/" + ruta + "/" + id;
        } catch (CatalogoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, d, null, campos, true);
        }
    }

    @GetMapping("/catalogos/{ruta}/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CAT_V')")
    public String ver(@PathVariable String ruta, @PathVariable long id, Model modelo) {
        DefinicionCatalogo d = definicion(ruta);
        Registro registro = servicio.leer(d.catalogo(), id);
        Map<String, String> valores = new HashMap<>();
        registro.valores().forEach((columna, valor) -> valores.put(columna, valor == null ? null : valor.toString()));
        return ficha(modelo, d, registro, valores, registro.activo());
    }

    @PostMapping("/catalogos/{ruta}/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CAT_M')")
    public String actualizar(@PathVariable String ruta, @PathVariable long id,
            @RequestParam Map<String, String> campos, Model modelo, RedirectAttributes redireccion) {
        DefinicionCatalogo d = definicion(ruta);
        try {
            servicio.actualizar(d.catalogo(), id, campos);
            redireccion.addFlashAttribute("mensaje", "Valor guardado");
            return "redirect:/catalogos/" + ruta + "/" + id;
        } catch (CatalogoInvalidoException e) {
            Registro registro = servicio.leer(d.catalogo(), id);
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, d, registro, campos, registro.activo());
        }
    }

    /** RN-032, S-2 de P6A: desactivar exige N. */
    @PostMapping("/catalogos/{ruta}/{id}/desactivar")
    @PreAuthorize("hasAuthority('PERMISO_CAT_N')")
    public String desactivar(@PathVariable String ruta, @PathVariable long id, RedirectAttributes redireccion) {
        DefinicionCatalogo d = definicion(ruta);
        try {
            servicio.desactivar(d.catalogo(), id);
            redireccion.addFlashAttribute("mensaje", "Valor desactivado");
        } catch (CatalogoInvalidoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/catalogos/" + ruta + "/" + id;
    }

    /** S-2 de P6A: reactivar exige M. */
    @PostMapping("/catalogos/{ruta}/{id}/reactivar")
    @PreAuthorize("hasAuthority('PERMISO_CAT_M')")
    public String reactivar(@PathVariable String ruta, @PathVariable long id, RedirectAttributes redireccion) {
        DefinicionCatalogo d = definicion(ruta);
        try {
            servicio.reactivar(d.catalogo(), id);
            redireccion.addFlashAttribute("mensaje", "Valor reactivado");
        } catch (CatalogoInvalidoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/catalogos/" + ruta + "/" + id;
    }

    private String ficha(Model modelo, DefinicionCatalogo d, Registro registro, Map<String, String> valores,
            boolean activo) {
        List<VistaCampo> campos = new ArrayList<>();
        for (Campo c : d.campos()) {
            List<Opcion> opciones = new ArrayList<>();
            if (c.tipo() == Tipo.OPCION) {
                c.opciones().forEach((valor, etiqueta) -> opciones.add(new Opcion(valor, etiqueta)));
            } else if (c.tipo() == Tipo.REFERENCIA) {
                servicio.vigentes(c.referencia()).forEach(v -> opciones.add(new Opcion(String.valueOf(v.id()),
                        v.etiqueta())));
                // D-P6-3: el valor que ya tenía se sigue mostrando aunque esté inactivo
                Object actual = registro == null ? null : registro.valores().get(c.columna());
                if (actual instanceof Number n && opciones.stream().noneMatch(o -> o.valor().equals(
                        String.valueOf(n.longValue())))) {
                    servicio.buscar(c.referencia(), n.longValue()).ifPresent(v -> opciones.add(0,
                            new Opcion(String.valueOf(v.id()), v.etiqueta())));
                }
            }
            campos.add(new VistaCampo(c.columna(), c.etiqueta(), c.tipo().name(), c.largo(), c.obligatorio(),
                    opciones, ayuda(d, c)));
        }
        if (d.catalogo() == Catalogo.NEMONICO && registro != null) {
            reglasDelNemonico(modelo, registro.id());
        }
        modelo.addAttribute("catalogo", vista(d));
        modelo.addAttribute("id", registro == null ? null : registro.id());
        modelo.addAttribute("campos", campos);
        modelo.addAttribute("valores", valores);
        modelo.addAttribute("activo", activo);
        modelo.addAttribute("nombreValor", registro == null ? null
                : servicio.buscar(d.catalogo(), registro.id()).map(ValorCatalogo::nombre).orElse(null));
        return "catalogo/ficha";
    }

    /**
     * RF-CAT-002: la ficha del nemónico lista sus beneficios con las reglas vigentes hoy y sus códigos contables, y
     * avisa lo que falta para que un beneficio activo sea solicitable.
     */
    private void reglasDelNemonico(Model modelo, long nemonicoId) {
        LocalDate hoy = Formatos.hoy();
        List<CatalogosServicio.BeneficioDeNemonico> beneficios = servicio.beneficiosDe(nemonicoId);
        List<ReglaVigente> vigentes = reglas.vigentesDelNemonico(nemonicoId, hoy);
        Map<Long, String> resumen = new HashMap<>();
        List<String> avisos = new ArrayList<>();
        String medico = DefinicionCatalogo.TIPOS_BENEFICIO.get("MEDICO");
        for (CatalogosServicio.BeneficioDeNemonico b : beneficios) {
            List<ReglaVigente> suyas = vigentes.stream().filter(r -> r.beneficioId() == b.id()).toList();
            resumen.put(b.id(), suyas.isEmpty() ? "Sin regla vigente" : String.join(" · ", suyas.stream()
                    .map(r -> ReglasServicio.sistema(r.sistemaSalud()) + " ("
                            + (r.codigoContable() == null ? "sin código" : r.codigoContable()) + ")")
                    .toList()));
            if (!b.activo()) {
                continue;
            }
            List<String> sistemas = medico.equals(b.tipo()) ? List.of("FONASA", "ISAPRE") : new ArrayList<>();
            if (sistemas.isEmpty()) {
                suyas.forEach(r -> sistemas.add(r.sistemaSalud()));
                if (sistemas.isEmpty()) {
                    avisos.add(b.nombre() + ": falta la regla vigente");
                }
            }
            for (String sistema : sistemas) {
                String para = sistema == null ? "" : " para " + ReglasServicio.sistema(sistema);
                Optional<ReglaVigente> regla = suyas.stream()
                        .filter(r -> java.util.Objects.equals(r.sistemaSalud(), sistema)).findFirst();
                if (regla.isEmpty()) {
                    avisos.add(b.nombre() + ": falta la regla vigente" + para);
                } else if (regla.get().codigoContable() == null) {
                    avisos.add(b.nombre() + ": falta el código contable" + para);
                }
            }
        }
        modelo.addAttribute("beneficios", beneficios);
        modelo.addAttribute("reglasPorBeneficio", resumen);
        modelo.addAttribute("avisos", avisos);
        modelo.addAttribute("anioReglas", hoy.getYear());
    }

    /** RN-004: explica la carencia que se propone si el campo queda en blanco. */
    private static String ayuda(DefinicionCatalogo d, Campo c) {
        if (d.catalogo() == Catalogo.BENEFICIO && "carencia_meses".equals(c.columna())) {
            return "Si la deja en blanco: 1 mes para los beneficios médicos o de catástrofe y 6 para los demás (RN-004).";
        }
        return null;
    }

    /** Filtros por nivel superior: región y provincia en comunas; región en provincias. */
    private List<FiltroNivel> niveles(DefinicionCatalogo d, ListadoCatalogo.Filtro filtro) {
        List<FiltroNivel> niveles = new ArrayList<>();
        Optional<Campo> padre = d.padre();
        Optional<Campo> abuelo = ListadoCatalogo.abuelo(d);
        abuelo.ifPresent(a -> niveles.add(new FiltroNivel("abuelo", a.etiqueta(), filtro.abuelo(),
                opciones(servicio.vigentes(a.referencia())))));
        padre.ifPresent(p -> {
            List<ValorCatalogo> valores = abuelo.isPresent() && filtro.abuelo() != null
                    ? servicio.vigentesDe(p.referencia(), filtro.abuelo()) : servicio.vigentes(p.referencia());
            niveles.add(new FiltroNivel("padre", p.etiqueta(), filtro.padre(), opciones(valores)));
        });
        return niveles;
    }

    private static List<Opcion> opciones(List<ValorCatalogo> valores) {
        return valores.stream().map(v -> new Opcion(String.valueOf(v.id()), v.nombre())).toList();
    }

    private static VistaCatalogo vista(DefinicionCatalogo d) {
        return new VistaCatalogo(d.ruta(), d.titulo(), d.singular(), d.nuevo(), d.columnaCodigo() != null);
    }

    private static DefinicionCatalogo definicion(String ruta) {
        return DefinicionCatalogo.porRuta(ruta).orElseThrow(() -> new NoSuchElementException("No existe el catálogo "
                + ruta));
    }
}
