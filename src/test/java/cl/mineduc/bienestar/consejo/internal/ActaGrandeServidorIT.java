package cl.mineduc.bienestar.consejo.internal;

import static org.assertj.core.api.Assertions.assertThat;

import cl.mineduc.bienestar.ConfiguracionPruebas;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

/**
 * Plan E1-ERR, S-2 ajustada: con Tomcat real, un acta mayor que el máximo muestra la página de error 413. El
 * archivo se rechaza al leer el token CSRF del formulario, antes de llegar al controlador; en el navegador, la
 * ficha lo avisa antes de enviarlo. Usa su propio
 * servidor (puerto aleatorio) porque MockMvc no aplica el límite de carga ni el despacho de error del contenedor;
 * por eso levanta un contexto aparte del resto de las pruebas de integración.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ConfiguracionPruebas.class)
@TestPropertySource(properties = {
    "bienestar.documentos.directorio=" + PruebaIntegracion.DIRECTORIO_DOCUMENTOS,
    "bienestar.acceso.primer-administrador.login=" + PruebaIntegracion.ADMIN_LOGIN,
    "bienestar.acceso.primer-administrador.clave-temporal=" + PruebaIntegracion.ADMIN_CLAVE_TEMPORAL,
    "bienestar.recaptcha.clave-sitio=",
    "bienestar.recaptcha.clave-secreta=",
    "bienestar.recaptcha.modo-simulado=false"
})
class ActaGrandeServidorIT {

    private static final Pattern CSRF = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"");
    private static final Pattern COOKIE = Pattern.compile("SESSION=([^;]+)");

    @LocalServerPort
    int puerto;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    SesionesServicio sesiones;

    private final HttpClient cliente = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
    private String cookie;

    private HttpResponse<String> enviar(HttpRequest.Builder solicitud) throws Exception {
        // Como un navegador: pide HTML, para recibir la página de error y no la respuesta JSON
        solicitud.header("Accept", "text/html,application/xhtml+xml");
        if (cookie != null) {
            solicitud.header("Cookie", "SESSION=" + cookie);
        }
        HttpResponse<String> respuesta = cliente.send(solicitud.build(), HttpResponse.BodyHandlers.ofString());
        respuesta.headers().allValues("Set-Cookie").forEach(valor -> {
            Matcher m = COOKIE.matcher(valor);
            if (m.find()) {
                cookie = m.group(1);
            }
        });
        return respuesta;
    }

    private URI uri(String ruta) {
        return URI.create("http://localhost:" + puerto + ruta);
    }

    private static String csrf(String html) {
        Matcher m = CSRF.matcher(html);
        assertThat(m.find()).as("token CSRF en la página").isTrue();
        return m.group(1);
    }

    private void ingresar(String login) throws Exception {
        String token = csrf(enviar(HttpRequest.newBuilder(uri("/ingreso")).GET()).body());
        String formulario = "usuario=" + URLEncoder.encode(login, StandardCharsets.UTF_8) + "&clave="
                + URLEncoder.encode(UsuariosDePrueba.CLAVE, StandardCharsets.UTF_8) + "&_csrf=" + token;
        HttpResponse<String> respuesta = enviar(HttpRequest.newBuilder(uri("/ingreso"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formulario)));
        assertThat(respuesta.statusCode()).isEqualTo(302);
        assertThat(respuesta.headers().firstValue("Location")).get().asString().doesNotContain("error");
    }

    private static byte[] multipart(String limite, String token, byte[] archivo) {
        ByteArrayOutputStream cuerpo = new ByteArrayOutputStream();
        String inicio = "--" + limite + "\r\nContent-Disposition: form-data; name=\"_csrf\"\r\n\r\n" + token + "\r\n"
                + "--" + limite + "\r\nContent-Disposition: form-data; name=\"archivo\"; filename=\"acta.pdf\"\r\n"
                + "Content-Type: application/pdf\r\n\r\n";
        cuerpo.writeBytes(inicio.getBytes(StandardCharsets.UTF_8));
        cuerpo.writeBytes(archivo);
        cuerpo.writeBytes(("\r\n--" + limite + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return cuerpo.toByteArray();
    }

    @Test
    @DisplayName("Plan E1-ERR, S-2: un acta de 11 MB muestra «El archivo supera el máximo de 10 MB» y no se guarda")
    void actaDemasiadoGrande() throws Exception {
        long id = sesiones.crear(SesionesDePrueba.formulario(SesionesDePrueba.anioNuevo(), 1, 3, 2));
        ingresar(UsuariosDePrueba.crearLogin(contexto, "Jefatura de Bienestar"));
        String token = csrf(enviar(HttpRequest.newBuilder(uri("/consejo/sesiones/" + id)).GET()).body());

        byte[] pdf = new byte[11 * 1024 * 1024];
        Arrays.fill(pdf, (byte) 'a');
        System.arraycopy("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII), 0, pdf, 0, 9);
        String limite = "LimiteDePrueba7d93";
        HttpResponse<String> respuesta = enviar(HttpRequest.newBuilder(uri("/consejo/sesiones/" + id + "/acta"))
                .header("Content-Type", "multipart/form-data; boundary=" + limite)
                .POST(HttpRequest.BodyPublishers.ofByteArray(multipart(limite, token, pdf))));

        assertThat(respuesta.statusCode()).as(respuesta.body()).isEqualTo(413);
        assertThat(respuesta.body()).contains("El archivo supera el máximo de 10 MB.").doesNotContain("Exception");
        assertThat(sesiones.buscar(id).actaDocumentoId()).isNull();
        assertThat(enviar(HttpRequest.newBuilder(uri("/consejo/sesiones/" + id)).GET()).body())
                .contains("La sesión no tiene acta adjunta", "data-max-bytes=\"10485760\"");
    }

    @Test
    @DisplayName("Plan E1-ERR: con Tomcat real, 404 y 403 muestran la página de error con su mensaje")
    void paginasDelContenedor() throws Exception {
        ingresar(UsuariosDePrueba.crearLogin(contexto, "Beneficios"));

        HttpResponse<String> noExiste = enviar(HttpRequest.newBuilder(uri("/no-existe-esta-pagina")).GET());
        assertThat(noExiste.statusCode()).isEqualTo(404);
        assertThat(noExiste.body()).contains("La página solicitada no existe.");

        HttpResponse<String> denegado = enviar(HttpRequest.newBuilder(uri("/usuarios")).GET());
        assertThat(denegado.statusCode()).isEqualTo(403);
        assertThat(denegado.body()).contains("No tiene permiso para realizar esta operación.")
                .doesNotContain("Exception");
    }
}
