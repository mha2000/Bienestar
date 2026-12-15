package cl.mineduc.bienestar.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Da a cada solicitud un código de seguimiento (S-1 de E1-ERR, RNF-018): va en cada log JSON de la solicitud
 * (MDC), en el encabezado X-Codigo-Seguimiento y en la página de error, para que soporte encuentre el error en
 * Loki. Es aleatorio: no identifica la sesión ni al usuario.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class CodigoSeguimientoFiltro extends OncePerRequestFilter {

    static final String ATRIBUTO = "codigoSeguimiento";
    static final String CLAVE_MDC = "codigo_seguimiento";
    static final String ENCABEZADO = "X-Codigo-Seguimiento";

    /** Ocho caracteres en hexadecimal, en dos grupos: 7F3A-21C9. */
    static String nuevoCodigo() {
        String hex = HexFormat.of().withUpperCase().toHexDigits(ThreadLocalRandom.current().nextInt());
        return hex.substring(0, 4) + "-" + hex.substring(4);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest solicitud, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String codigo = nuevoCodigo();
        solicitud.setAttribute(ATRIBUTO, codigo);
        respuesta.setHeader(ENCABEZADO, codigo);
        conCodigo(codigo, () -> cadena.doFilter(solicitud, respuesta));
    }

    /** La página de error del contenedor se arma en otro despacho: conserva el código de la solicitud original. */
    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected void doFilterNestedErrorDispatch(HttpServletRequest solicitud, HttpServletResponse respuesta,
            FilterChain cadena) throws ServletException, IOException {
        Object codigo = solicitud.getAttribute(ATRIBUTO);
        conCodigo(codigo == null ? nuevoCodigo() : codigo.toString(), () -> cadena.doFilter(solicitud, respuesta));
    }

    private interface Paso {
        void ejecutar() throws ServletException, IOException;
    }

    private static void conCodigo(String codigo, Paso paso) throws ServletException, IOException {
        MDC.put(CLAVE_MDC, codigo);
        try {
            paso.ejecutar();
        } finally {
            MDC.remove(CLAVE_MDC);
        }
    }
}
