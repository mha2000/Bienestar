package cl.mineduc.bienestar.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Inicio provisional: el menú según perfil llega en P4 y la PT-02 completa, después. */
@Controller
class InicioControlador {

    @GetMapping("/")
    String inicio() {
        return "inicio";
    }
}
