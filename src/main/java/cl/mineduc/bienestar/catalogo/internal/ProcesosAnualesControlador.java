package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** PT-05, Procesos anuales (RF-CAT-004, RN-011; P-02): ver con V; abrir y cerrar con M (S-4). */
@Controller
class ProcesosAnualesControlador {

    /** Último folio emitido de un proceso. */
    public record VistaFolio(String proceso, int ultimo) {
    }

    private final ProcesosAnualesServicio servicio;

    ProcesosAnualesControlador(ProcesosAnualesServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/catalogos/procesos")
    @PreAuthorize("hasAuthority('PERMISO_CAT_V')")
    public String lista(@RequestParam(required = false) Integer anio, Model modelo) {
        List<ProcesosAnualesServicio.Proceso> procesos = servicio.listar();
        Integer elegido = anio != null ? anio : procesos.isEmpty() ? null : procesos.get(0).anio();
        modelo.addAttribute("procesos", procesos);
        modelo.addAttribute("siguiente", servicio.siguienteAnio());
        modelo.addAttribute("elegido", elegido);
        if (elegido != null) {
            Map<ProcesoFolio, Integer> folios = servicio.folios(elegido);
            modelo.addAttribute("folios", folios.entrySet().stream()
                    .map(e -> new VistaFolio(e.getKey().nombre(), e.getValue())).toList());
        }
        return "catalogo/procesos";
    }

    @PostMapping("/catalogos/procesos/abrir")
    @PreAuthorize("hasAuthority('PERMISO_CAT_M')")
    public String abrir(@RequestParam(required = false) String anio, RedirectAttributes redireccion) {
        try {
            Integer numero = Formatos.vacio(anio) ? null : leerAnio(anio);
            servicio.abrir(numero);
            redireccion.addFlashAttribute("mensaje", "Proceso " + numero + " abierto");
            return "redirect:/catalogos/procesos?anio=" + numero;
        } catch (CatalogoInvalidoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
            return "redirect:/catalogos/procesos";
        }
    }

    @PostMapping("/catalogos/procesos/{anio}/cerrar")
    @PreAuthorize("hasAuthority('PERMISO_CAT_M')")
    public String cerrar(@PathVariable int anio, RedirectAttributes redireccion) {
        try {
            servicio.cerrar(anio);
            redireccion.addFlashAttribute("mensaje", "Proceso " + anio + " cerrado");
        } catch (CatalogoInvalidoException e) {
            redireccion.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/catalogos/procesos?anio=" + anio;
    }

    private static int leerAnio(String texto) {
        try {
            return Integer.parseInt(texto.strip());
        } catch (NumberFormatException e) {
            throw new CatalogoInvalidoException("anio", "Ingrese un año entre 2000 y 2100");
        }
    }
}
