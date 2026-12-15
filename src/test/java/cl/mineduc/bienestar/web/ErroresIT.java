package cl.mineduc.bienestar.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@PruebaIntegracion
@ComoUsuarioDePrueba
@ExtendWith(OutputCaptureExtension.class)
class ErroresIT {

    private static final String CODIGO = "[0-9A-F]{4}-[0-9A-F]{4}";

    @Autowired
    MockMvc mvc;

    private MockHttpServletResponse respuesta(MockHttpServletRequestBuilder solicitud) throws Exception {
        MockHttpServletResponse respuesta = mvc.perform(solicitud).andReturn().getResponse();
        respuesta.setCharacterEncoding("UTF-8");
        return respuesta;
    }

    private static void sinDetalleTecnico(String html) {
        assertThat(html).doesNotContain(ControladorErroresPrueba.DETALLE_TECNICO, "Exception", "at cl.mineduc",
                "java.", "org.springframework");
    }

    @Test
    @DisplayName("RNF-018: el 500 muestra un mensaje y el código de seguimiento, sin detalle técnico")
    void error500() throws Exception {
        MockHttpServletResponse respuesta = respuesta(get("/prueba-errores/500"));
        String html = respuesta.getContentAsString();

        assertThat(respuesta.getStatus()).isEqualTo(500);
        assertThat(html).contains("No fue posible completar la operación. Intente nuevamente.", "Código para soporte");
        String codigo = respuesta.getHeader(CodigoSeguimientoFiltro.ENCABEZADO);
        assertThat(codigo).matches(CODIGO);
        assertThat(html).contains(codigo);
        sinDetalleTecnico(html);
    }

    @Test
    @DisplayName("RNF-018: el 503 indica que el servicio no está disponible, con código de seguimiento")
    void error503() throws Exception {
        MockHttpServletResponse respuesta = respuesta(get("/prueba-errores/503"));
        String html = respuesta.getContentAsString();

        assertThat(respuesta.getStatus()).isEqualTo(503);
        assertThat(html).contains("El servicio no está disponible; intente en unos minutos.",
                respuesta.getHeader(CodigoSeguimientoFiltro.ENCABEZADO));
        sinDetalleTecnico(html);
    }

    @Test
    @DisplayName("Plan E1-ERR: 400, 404, 405 y 413 con su mensaje y sin código de seguimiento")
    void errores4xx() throws Exception {
        MockHttpServletResponse invalida = respuesta(get("/prueba-errores/numero").param("valor", "abc"));
        assertThat(invalida.getStatus()).isEqualTo(400);
        assertThat(invalida.getContentAsString()).contains("La solicitud no es válida.")
                .doesNotContain("Código para soporte");

        MockHttpServletResponse noExiste = respuesta(get("/esta-pagina-no-existe"));
        assertThat(noExiste.getStatus()).isEqualTo(404);
        assertThat(noExiste.getContentAsString()).contains("La página solicitada no existe.");

        MockHttpServletResponse metodo = respuesta(get("/prueba-errores/solo-post"));
        assertThat(metodo.getStatus()).isEqualTo(405);
        assertThat(metodo.getContentAsString()).contains("La página solicitada no existe.");

        MockHttpServletResponse grande = respuesta(get("/prueba-errores/413"));
        assertThat(grande.getStatus()).isEqualTo(413);
        assertThat(grande.getContentAsString()).contains("El archivo supera el máximo de 10 MB.")
                .doesNotContain("Código para soporte");
        sinDetalleTecnico(grande.getContentAsString());
    }

    @Test
    @DisplayName("Plan E1-ERR: el 403 sigue a cargo de Spring Security y no se convierte en 500")
    void error403() throws Exception {
        MockHttpServletResponse denegado = respuesta(get("/prueba-errores/denegado"));

        // MockMvc no hace el despacho de error del contenedor: aquí se verifica que el manejador común no lo
        // convierta en 500; la página de 403 la arma Tomcat con error.html
        assertThat(denegado.getStatus()).isEqualTo(403);
        assertThat(denegado.getContentAsString()).doesNotContain("No fue posible completar la operación");
    }

    @Test
    @DisplayName("RNF-018: el log del 500 lleva el código y la excepción, pero no los datos del formulario")
    void logDelError(CapturedOutput salida) throws Exception {
        MockHttpServletResponse respuesta = respuesta(post("/prueba-errores/solo-post").with(csrf())
                .param("rut", "11.111.111-1"));
        assertThat(respuesta.getStatus()).isEqualTo(200);

        String codigo = respuesta(get("/prueba-errores/500").param("clave", "Clave-Privada-99"))
                .getHeader(CodigoSeguimientoFiltro.ENCABEZADO);

        String log = salida.getAll();
        assertThat(log).contains(codigo, "IllegalStateException", "codigo_seguimiento")
                .doesNotContain("Clave-Privada-99", "11.111.111-1");
    }
}
