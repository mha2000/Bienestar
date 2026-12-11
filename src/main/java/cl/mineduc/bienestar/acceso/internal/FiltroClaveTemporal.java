package cl.mineduc.bienestar.acceso.internal;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * RF-ACC-006: mientras la contraseña sea temporal, cualquier otra dirección lleva a PT-17. Se permiten solo el
 * cambio de clave, la salida, la renovación de sesión y los recursos estáticos.
 */
class FiltroClaveTemporal extends OncePerRequestFilter {

    private static final List<String> PERMITIDAS = List.of(ClaveControlador.RUTA, "/salir", "/sesion/", "/css/",
            "/img/", "/js/", "/webjars/", "/error", "/favicon.ico");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain cadena)
            throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof CuentaUsuario cuenta
                && cuenta.isDebeCambiarClave() && !permitida(request)) {
            response.sendRedirect(request.getContextPath() + ClaveControlador.RUTA);
            return;
        }
        cadena.doFilter(request, response);
    }

    private static boolean permitida(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return PERMITIDAS.stream().anyMatch(permitida -> ruta.equals(permitida) || permitida.endsWith("/")
                && ruta.startsWith(permitida));
    }
}
