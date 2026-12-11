package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import cl.mineduc.bienestar.acceso.internal.VerificadorRecaptcha.Resultado;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class VerificadorGoogleTest {

    private static final URI URL = URI.create("https://www.google.com/recaptcha/api/siteverify");

    private MockRestServiceServer google;
    private VerificadorGoogle verificador;

    @BeforeEach
    void preparar() {
        RestClient.Builder constructor = RestClient.builder();
        google = MockRestServiceServer.bindTo(constructor).build();
        PropiedadesRecaptcha propiedades = new PropiedadesRecaptcha("clave-sitio-inventada",
                "clave-secreta-inventada", 0.5, false, null, Duration.ofSeconds(2), null);
        verificador = new VerificadorGoogle(constructor.build(), propiedades);
    }

    private void googleResponde(String json) {
        google.expect(requestTo(URL)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    @Test
    @DisplayName("RF-ACC-001: token válido de la acción de ingreso con puntaje 0,5 o más")
    void valido() {
        google.expect(requestTo(URL))
                .andExpect(content().formDataContains(java.util.Map.of(
                        "secret", "clave-secreta-inventada", "response", "token-inventado")))
                .andRespond(withSuccess("""
                        {"success": true, "score": 0.5, "action": "ingreso", "hostname": "localhost",
                         "challenge_ts": "2026-12-11T10:00:00Z"}""", MediaType.APPLICATION_JSON));

        assertThat(verificador.verificar("token-inventado")).isEqualTo(Resultado.VALIDO);
        google.verify();
    }

    @Test
    @DisplayName("RF-ACC-001: puntaje bajo el mínimo")
    void puntajeBajo() {
        googleResponde("""
                {"success": true, "score": 0.3, "action": "ingreso"}""");

        assertThat(verificador.verificar("token-inventado")).isEqualTo(Resultado.PUNTAJE_BAJO);
    }

    @Test
    @DisplayName("RF-ACC-001: token inválido, ausente o de otra acción se rechaza")
    void invalido() {
        googleResponde("""
                {"success": false, "error-codes": ["invalid-input-response"]}""");
        assertThat(verificador.verificar("token-vencido")).isEqualTo(Resultado.INVALIDO);

        google.reset();
        googleResponde("""
                {"success": false, "error-codes": ["missing-input-response"]}""");
        assertThat(verificador.verificar(null)).isEqualTo(Resultado.INVALIDO);

        google.reset();
        googleResponde("""
                {"success": true, "score": 0.9, "action": "otra"}""");
        assertThat(verificador.verificar("token-otra-accion")).isEqualTo(Resultado.INVALIDO);

        google.reset();
        googleResponde("""
                {"success": true, "action": "ingreso"}""");
        assertThat(verificador.verificar("token-sin-puntaje")).isEqualTo(Resultado.PUNTAJE_BAJO);
    }

    @Test
    @DisplayName("Una clave secreta inválida rechaza el ingreso y queda en el log")
    void claveSecretaInvalida() {
        googleResponde("""
                {"success": false, "error-codes": ["invalid-input-secret"]}""");

        assertThat(verificador.verificar("token-inventado")).isEqualTo(Resultado.INVALIDO);
    }

    @Test
    @DisplayName("RF-ACC-001: si Google no responde (tiempo agotado, red o 5xx), lo determina el servidor")
    void googleNoResponde() {
        google.expect(requestTo(URL)).andRespond(withException(new SocketTimeoutException("tiempo agotado")));
        assertThat(verificador.verificar("token-inventado")).isEqualTo(Resultado.NO_DISPONIBLE);

        google.reset();
        google.expect(requestTo(URL)).andRespond(withException(new IOException("sin red")));
        assertThat(verificador.verificar("token-inventado")).isEqualTo(Resultado.NO_DISPONIBLE);

        google.reset();
        google.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertThat(verificador.verificar("token-inventado")).isEqualTo(Resultado.NO_DISPONIBLE);
    }

    @Test
    @DisplayName("Un error 4xx de Google no es una caída: se rechaza")
    void error4xx() {
        google.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThat(verificador.verificar("token-inventado")).isEqualTo(Resultado.INVALIDO);
    }
}
