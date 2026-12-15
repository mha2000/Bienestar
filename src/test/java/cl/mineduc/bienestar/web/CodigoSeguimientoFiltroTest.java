package cl.mineduc.bienestar.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.DispatcherType;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CodigoSeguimientoFiltroTest {

    private final CodigoSeguimientoFiltro filtro = new CodigoSeguimientoFiltro();

    @Test
    @DisplayName("RNF-018, S-1: código de 8 caracteres en hexadecimal, en dos grupos, distinto en cada solicitud")
    void formato() {
        Set<String> codigos = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String codigo = CodigoSeguimientoFiltro.nuevoCodigo();
            assertThat(codigo).matches("[0-9A-F]{4}-[0-9A-F]{4}");
            codigos.add(codigo);
        }
        assertThat(codigos).hasSizeGreaterThan(190);
    }

    @Test
    @DisplayName("RNF-018: el código está en el MDC durante la solicitud, en el encabezado y en un atributo; luego se limpia")
    void solicitud() throws Exception {
        MockHttpServletRequest solicitud = new MockHttpServletRequest("GET", "/");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        AtomicReference<String> enElLog = new AtomicReference<>();

        filtro.doFilter(solicitud, respuesta,
                new MockFilterChain(new jakarta.servlet.http.HttpServlet() {
                }, (req, res, cadena) -> enElLog.set(MDC.get(CodigoSeguimientoFiltro.CLAVE_MDC))));

        String codigo = (String) solicitud.getAttribute(CodigoSeguimientoFiltro.ATRIBUTO);
        assertThat(codigo).matches("[0-9A-F]{4}-[0-9A-F]{4}");
        assertThat(enElLog.get()).isEqualTo(codigo);
        assertThat(respuesta.getHeader(CodigoSeguimientoFiltro.ENCABEZADO)).isEqualTo(codigo);
        assertThat(MDC.get(CodigoSeguimientoFiltro.CLAVE_MDC)).isNull();
    }

    @Test
    @DisplayName("RNF-018: la página de error del contenedor conserva el código de la solicitud original")
    void despachoDeError() throws Exception {
        MockHttpServletRequest solicitud = new MockHttpServletRequest("GET", "/error");
        solicitud.setDispatcherType(DispatcherType.ERROR);
        solicitud.setAttribute(CodigoSeguimientoFiltro.ATRIBUTO, "ABCD-1234");
        solicitud.setAttribute(CodigoSeguimientoFiltro.class.getName() + ".FILTERED", Boolean.TRUE);
        AtomicReference<String> enElLog = new AtomicReference<>();

        filtro.doFilter(solicitud, new MockHttpServletResponse(),
                new MockFilterChain(new jakarta.servlet.http.HttpServlet() {
                }, (req, res, cadena) -> enElLog.set(MDC.get(CodigoSeguimientoFiltro.CLAVE_MDC))));

        assertThat(enElLog.get()).isEqualTo("ABCD-1234");
        assertThat(MDC.get(CodigoSeguimientoFiltro.CLAVE_MDC)).isNull();
    }
}
