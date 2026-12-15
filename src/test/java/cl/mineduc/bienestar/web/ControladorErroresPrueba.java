package cl.mineduc.bienestar.web;

import java.sql.SQLException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Solo en pruebas: lanza cada clase de error para verificar la página común (plan E1-ERR). Registrado en
 * {@link cl.mineduc.bienestar.ConfiguracionPruebas}.
 */
@Controller
public class ControladorErroresPrueba {

    static final String DETALLE_TECNICO = "SELECT secreto FROM tabla_interna";

    @GetMapping("/prueba-errores/500")
    public String interno() {
        throw new IllegalStateException(DETALLE_TECNICO);
    }

    @GetMapping("/prueba-errores/503")
    public String noDisponible() {
        throw new CannotGetJdbcConnectionException("Sin conexión", new SQLException(DETALLE_TECNICO));
    }

    @GetMapping("/prueba-errores/413")
    public String demasiadoGrande() {
        throw new MaxUploadSizeExceededException(10L * 1024 * 1024);
    }

    @GetMapping("/prueba-errores/numero")
    @ResponseBody
    public String numero(@RequestParam int valor) {
        return String.valueOf(valor);
    }

    @PostMapping("/prueba-errores/solo-post")
    @ResponseBody
    public String soloPost() {
        return "ok";
    }

    @GetMapping("/prueba-errores/denegado")
    @PreAuthorize("hasAuthority('PERMISO_QUE_NADIE_TIENE')")
    @ResponseBody
    public String denegado() {
        return "no debería llegar";
    }
}
