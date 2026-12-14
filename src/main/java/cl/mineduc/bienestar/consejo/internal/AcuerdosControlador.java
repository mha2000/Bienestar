package cl.mineduc.bienestar.consejo.internal;

import cl.mineduc.bienestar.consejo.internal.AcuerdosServicio.FichaAcuerdo;
import cl.mineduc.bienestar.consejo.internal.AcuerdosServicio.FormularioAcuerdo;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FichaSesion;
import java.util.HashMap;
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

/** PT-16 Consejo: ficha de acuerdo con sus enlaces (RF-CSJ-002; P-03). */
@Controller
class AcuerdosControlador {

    private final AcuerdosServicio acuerdos;
    private final SesionesServicio sesiones;

    AcuerdosControlador(AcuerdosServicio acuerdos, SesionesServicio sesiones) {
        this.acuerdos = acuerdos;
        this.sesiones = sesiones;
    }

    @GetMapping("/consejo/sesiones/{sesionId}/acuerdos/nuevo")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_C')")
    public String nuevo(@PathVariable long sesionId, Model modelo, RedirectAttributes redireccion) {
        FichaSesion sesion = sesiones.buscar(sesionId);
        if (!sesion.quorum()) {
            redireccion.addFlashAttribute("error", "La sesión no tiene quórum");
            return "redirect:/consejo/sesiones/" + sesionId;
        }
        Map<String, String> datos = new HashMap<>();
        datos.put("numero", String.valueOf(acuerdos.siguienteNumero(sesionId)));
        return ficha(modelo, null, sesion, datos, List.of());
    }

    @PostMapping("/consejo/sesiones/{sesionId}/acuerdos")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_C')")
    public String crear(@PathVariable long sesionId, @RequestParam Map<String, String> campos, Model modelo,
            RedirectAttributes redireccion) {
        try {
            long id = acuerdos.crear(sesionId, formulario(campos));
            redireccion.addFlashAttribute("mensaje", "Acuerdo guardado");
            return "redirect:/consejo/acuerdos/" + id;
        } catch (ConsejoInvalidoException e) {
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, null, sesiones.buscar(sesionId), campos, List.of());
        }
    }

    @GetMapping("/consejo/acuerdos/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_V')")
    public String ver(@PathVariable long id, Model modelo) {
        FichaAcuerdo ficha = acuerdos.ficha(id);
        Map<String, String> datos = new HashMap<>();
        datos.put("numero", String.valueOf(ficha.acuerdo().numero()));
        datos.put("materia", ficha.acuerdo().materia());
        datos.put("texto", ficha.acuerdo().texto());
        return ficha(modelo, id, sesiones.buscar(ficha.acuerdo().sesionId()), datos, ficha.enlaces());
    }

    @PostMapping("/consejo/acuerdos/{id}")
    @PreAuthorize("hasAuthority('PERMISO_CSJ_M')")
    public String actualizar(@PathVariable long id, @RequestParam Map<String, String> campos, Model modelo,
            RedirectAttributes redireccion) {
        try {
            acuerdos.actualizar(id, formulario(campos));
            redireccion.addFlashAttribute("mensaje", "Acuerdo guardado");
            return "redirect:/consejo/acuerdos/" + id;
        } catch (ConsejoInvalidoException e) {
            FichaAcuerdo ficha = acuerdos.ficha(id);
            modelo.addAttribute("errores", Map.of(e.campo(), e.getMessage()));
            return ficha(modelo, id, sesiones.buscar(ficha.acuerdo().sesionId()), campos, ficha.enlaces());
        }
    }

    private static String ficha(Model modelo, Long id, FichaSesion sesion, Map<String, String> datos,
            List<?> enlaces) {
        modelo.addAttribute("id", id);
        modelo.addAttribute("sesion", sesion);
        modelo.addAttribute("datos", datos);
        modelo.addAttribute("enlaces", enlaces);
        return "consejo/acuerdo";
    }

    private static FormularioAcuerdo formulario(Map<String, String> campos) {
        Integer numero = null;
        String texto = campos.get("numero");
        if (texto != null && !texto.isBlank()) {
            try {
                numero = Integer.valueOf(texto.strip());
            } catch (NumberFormatException e) {
                throw new ConsejoInvalidoException("numero", "El número de acuerdo debe estar entre 1 y "
                        + AcuerdosServicio.NUMERO_MAXIMO);
            }
        }
        return new FormularioAcuerdo(numero, campos.get("materia"), campos.get("texto"));
    }
}
