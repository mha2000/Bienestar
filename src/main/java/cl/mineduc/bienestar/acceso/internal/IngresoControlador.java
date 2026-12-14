package cl.mineduc.bienestar.acceso.internal;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** PT-01 Ingreso. El POST lo procesan reCAPTCHA y Spring Security. */
@Controller
class IngresoControlador {

    private final PropiedadesRecaptcha recaptcha;

    IngresoControlador(PropiedadesRecaptcha recaptcha) {
        this.recaptcha = recaptcha;
    }

    @GetMapping(ManejadoresIngreso.RUTA_INGRESO)
    String ingreso(Authentication autenticacion, Model modelo,
            @RequestParam(required = false) String salida, @RequestParam(required = false) String expirada) {
        if (autenticacion != null && autenticacion.isAuthenticated()
                && !(autenticacion instanceof AnonymousAuthenticationToken)) {
            return "redirect:/";
        }
        modelo.addAttribute("salida", salida != null);
        modelo.addAttribute("expirada", expirada != null);
        modelo.addAttribute("recaptchaActivo", recaptcha.activoEnNavegador());
        modelo.addAttribute("claveSitio", recaptcha.claveSitio());
        modelo.addAttribute("accionRecaptcha", PropiedadesRecaptcha.ACCION);
        return "acceso/ingreso";
    }
}
