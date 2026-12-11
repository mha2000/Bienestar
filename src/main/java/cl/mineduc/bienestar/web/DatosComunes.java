package cl.mineduc.bienestar.web;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Datos que usan todas las pantallas: duración de la sesión para el aviso de expiración. */
@ControllerAdvice
class DatosComunes {

    private final long segundosSesion;

    DatosComunes(@Value("${spring.session.timeout:30m}") Duration duracionSesion) {
        this.segundosSesion = duracionSesion.toSeconds();
    }

    @ModelAttribute("segundosSesion")
    long segundosSesion() {
        return segundosSesion;
    }
}
