package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.afiliado.internal.AfiliadosControlador.Opcion;
import cl.mineduc.bienestar.afiliado.internal.BusquedaAfiliados.Filtro;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.comun.AlcanceActual;
import cl.mineduc.bienestar.comun.ExportadorTabular;
import java.util.ArrayList;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * PT-06 Búsqueda de afiliados (RF-AFI-005; P-04). Los filtros se envían por POST, también al ordenar, paginar y
 * exportar: un RUT o un nombre nunca queda en la dirección, en el historial del navegador ni en los logs de acceso.
 */
@Controller
class BusquedaControlador {

    private final BusquedaAfiliados busqueda;
    private final Catalogos catalogos;
    private final AlcanceActual alcances;

    BusquedaControlador(BusquedaAfiliados busqueda, Catalogos catalogos, AlcanceActual alcances) {
        this.busqueda = busqueda;
        this.catalogos = catalogos;
        this.alcances = alcances;
    }

    /** Al entrar, los afiliados vigentes (S-4). */
    @GetMapping("/afiliados")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public String inicio(Model modelo) {
        return pantalla(modelo, Filtro.inicial());
    }

    @PostMapping("/afiliados/buscar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_V')")
    public String buscar(@RequestParam(required = false) String texto,
            @RequestParam(required = false) String estado, @RequestParam(required = false) String situacion,
            @RequestParam(required = false) Long institucion, @RequestParam(required = false) Long unidad,
            @RequestParam(required = false) Long region, @RequestParam(required = false) String direccion,
            @RequestParam(required = false) String ordenar, @RequestParam(defaultValue = "1") int pagina,
            Model modelo) {
        return pantalla(modelo, new Filtro(texto, estado, situacion, institucion, unidad, region,
                ordenar != null ? ordenar : direccion, pagina));
    }

    /** RN-030: exporta lo que cumple los filtros, solo con E en P-04. */
    @PostMapping("/afiliados/exportar")
    @PreAuthorize("hasAuthority('PERMISO_AFI_E')")
    public ResponseEntity<byte[]> exportar(@RequestParam(required = false) String texto,
            @RequestParam(required = false) String estado, @RequestParam(required = false) String situacion,
            @RequestParam(required = false) Long institucion, @RequestParam(required = false) Long unidad,
            @RequestParam(required = false) Long region, @RequestParam(required = false) String direccion,
            @RequestParam(defaultValue = "csv") String formato) {
        ExportadorTabular.Archivo archivo = busqueda.exportar(
                new Filtro(texto, estado, situacion, institucion, unidad, region, direccion, 1), formato);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(archivo.nombre()).build().toString())
                .contentType(MediaType.parseMediaType(archivo.tipo())).body(archivo.contenido());
    }

    private String pantalla(Model modelo, Filtro filtro) {
        modelo.addAttribute("filtro", filtro);
        modelo.addAttribute("resultado", busqueda.buscar(filtro));
        modelo.addAttribute("puedeRegistrar", !alcances.de(AfiliadosServicio.MODULO_MATRIZ, "CX").esNinguno());
        // Con alcance regional no se ofrece elegir región: solo ve la suya
        modelo.addAttribute("conFiltroDeRegion", alcances.de(AfiliadosServicio.MODULO_MATRIZ, "V").esTotal());
        List<Opcion> estados = new ArrayList<>(opciones(BusquedaAfiliados.ESTADOS));
        estados.add(new Opcion(BusquedaAfiliados.TODOS, "Todos"));
        modelo.addAttribute("estados", estados);
        modelo.addAttribute("situaciones", opciones(BusquedaAfiliados.SITUACIONES));
        modelo.addAttribute("instituciones", opciones(Catalogo.INSTITUCION));
        modelo.addAttribute("unidades", opciones(Catalogo.UNIDAD));
        modelo.addAttribute("regiones", opciones(Catalogo.REGION));
        return "afiliado/afiliados";
    }

    private List<Opcion> opciones(Catalogo catalogo) {
        return catalogos.vigentes(catalogo).stream()
                .map(v -> new Opcion(String.valueOf(v.id()), v.nombre())).toList();
    }

    private static List<Opcion> opciones(Map<String, String> valores) {
        return valores.entrySet().stream().map(e -> new Opcion(e.getKey(), e.getValue())).toList();
    }
}
