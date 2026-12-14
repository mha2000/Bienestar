package cl.mineduc.bienestar.acceso.internal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** PT-17 Cambio de contraseña temporal (RF-ACC-006). */
@Controller
class ClaveControlador {

    static final String RUTA = "/clave";

    private final CambioClaveServicio servicio;
    private final HttpSessionSecurityContextRepository contextos = new HttpSessionSecurityContextRepository();

    ClaveControlador(CambioClaveServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping(RUTA)
    String formulario(@AuthenticationPrincipal CuentaUsuario cuenta) {
        return cuenta.isDebeCambiarClave() ? "acceso/clave" : "redirect:/";
    }

    @PostMapping(RUTA)
    String cambiar(@AuthenticationPrincipal CuentaUsuario cuenta, @RequestParam(defaultValue = "") String nueva,
            @RequestParam(defaultValue = "") String confirmacion, Model modelo, RedirectAttributes redireccion,
            HttpServletRequest request, HttpServletResponse response) {
        if (!cuenta.isDebeCambiarClave()) {
            return "redirect:/";
        }
        Map<String, String> errores = servicio.validar(cuenta.getId(), nueva, confirmacion);
        if (!errores.isEmpty()) {
            modelo.addAttribute("errores", errores);
            return "acceso/clave";
        }

        CuentaUsuario actualizada = servicio.cambiar(cuenta.getId(), nueva);
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(actualizada, null,
                actualizada.getAuthorities()));
        SecurityContextHolder.setContext(contexto);
        contextos.saveContext(contexto, request, response);

        redireccion.addFlashAttribute("claveCambiada", true);
        return "redirect:/";
    }
}
