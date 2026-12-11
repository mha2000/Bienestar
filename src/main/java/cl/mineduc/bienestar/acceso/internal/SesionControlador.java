package cl.mineduc.bienestar.acceso.internal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Renueva la sesión desde el aviso de expiración, sin recargar la página ni perder lo escrito (skill ux-ui). */
@RestController
class SesionControlador {

    static final String RUTA_CONTINUAR = "/sesion/continuar";

    /** Basta con la solicitud: Spring Session actualiza el último acceso. */
    @PostMapping(RUTA_CONTINUAR)
    ResponseEntity<Void> continuar() {
        return ResponseEntity.noContent().build();
    }
}
