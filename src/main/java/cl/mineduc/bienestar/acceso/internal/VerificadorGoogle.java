package cl.mineduc.bienestar.acceso.internal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Verifica el token con la API siteverify de Google. Nunca registra el token ni la clave secreta. */
class VerificadorGoogle implements VerificadorRecaptcha {

    private static final Logger LOG = LoggerFactory.getLogger(VerificadorGoogle.class);

    private final RestClient cliente;
    private final PropiedadesRecaptcha propiedades;

    VerificadorGoogle(RestClient cliente, PropiedadesRecaptcha propiedades) {
        this.cliente = cliente;
        this.propiedades = propiedades;
    }

    /** Respuesta de Google; los campos que no se usan se ignoran. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record RespuestaGoogle(boolean success, Double score, String action,
            @JsonProperty("error-codes") List<String> errorCodes) {
    }

    @Override
    public Resultado verificar(String token) {
        MultiValueMap<String, String> formulario = new LinkedMultiValueMap<>();
        formulario.add("secret", propiedades.claveSecreta() == null ? "" : propiedades.claveSecreta());
        formulario.add("response", token == null ? "" : token);

        RespuestaGoogle respuesta;
        try {
            respuesta = cliente.post()
                    .uri(propiedades.url())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(formulario)
                    .retrieve()
                    .body(RespuestaGoogle.class);
        } catch (RestClientResponseException e) {
            return segunEstado(e.getStatusCode());
        } catch (RestClientException e) {
            // Error de red o tiempo agotado: lo determina el servidor, nunca el navegador
            return Resultado.NO_DISPONIBLE;
        }
        return interpretar(respuesta);
    }

    private static Resultado segunEstado(HttpStatusCode estado) {
        if (estado.is5xxServerError()) {
            return Resultado.NO_DISPONIBLE;
        }
        LOG.error("Google reCAPTCHA respondió {}: revise la configuración", estado.value());
        return Resultado.INVALIDO;
    }

    private Resultado interpretar(RespuestaGoogle respuesta) {
        if (respuesta == null || !respuesta.success()) {
            List<String> errores = respuesta == null || respuesta.errorCodes() == null ? List.of() : respuesta.errorCodes();
            if (errores.contains("invalid-input-secret") || errores.contains("missing-input-secret")) {
                LOG.atError().addKeyValue("evento", "RECAPTCHA_CONFIGURACION")
                        .log("La clave secreta de reCAPTCHA no es válida: ningún ingreso será aceptado");
            }
            return Resultado.INVALIDO;
        }
        if (!PropiedadesRecaptcha.ACCION.equals(respuesta.action())) {
            return Resultado.INVALIDO;
        }
        if (respuesta.score() == null || respuesta.score() < propiedades.puntajeMinimo()) {
            return Resultado.PUNTAJE_BAJO;
        }
        return Resultado.VALIDO;
    }
}
