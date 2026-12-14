package cl.mineduc.bienestar.web;

import java.time.Duration;
import java.util.NoSuchElementException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.ModelAndView;

/** Datos que usan todas las pantallas (duración de la sesión para el aviso de expiración) y el error 404. */
@ControllerAdvice
class DatosComunes {

    private final long segundosSesion;

    DatosComunes(@Value("${spring.session.timeout:30m}") Duration duracionSesion) {
        this.segundosSesion = duracionSesion.toSeconds();
    }

    /** Un registro que no existe se muestra como «La página solicitada no existe» (404). */
    @ExceptionHandler(NoSuchElementException.class)
    ModelAndView noEncontrado() {
        ModelAndView vista = new ModelAndView("error", HttpStatus.NOT_FOUND);
        vista.addObject("status", HttpStatus.NOT_FOUND.value());
        return vista;
    }

    @ModelAttribute("segundosSesion")
    long segundosSesion() {
        return segundosSesion;
    }
}
