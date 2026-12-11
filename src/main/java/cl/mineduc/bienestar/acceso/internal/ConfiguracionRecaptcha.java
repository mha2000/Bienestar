package cl.mineduc.bienestar.acceso.internal;

import java.net.http.HttpClient;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PropiedadesRecaptcha.class)
class ConfiguracionRecaptcha {

    private static final Logger LOG = LoggerFactory.getLogger(ConfiguracionRecaptcha.class);

    static final String PERFIL_LOCAL = "local";

    @Bean
    VerificadorRecaptcha verificadorRecaptcha(PropiedadesRecaptcha propiedades, Environment ambiente) {
        if (propiedades.modoSimulado()) {
            return simulado(ambiente);
        }
        HttpClient http = HttpClient.newBuilder().connectTimeout(propiedades.tiempoConexion()).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(propiedades.tiempoLectura());
        return new VerificadorGoogle(RestClient.builder().requestFactory(fabrica).build(), propiedades);
    }

    /** D-P3-2: el modo simulado solo existe en desarrollo, con el perfil local; en otro caso la aplicación no parte. */
    static VerificadorRecaptcha simulado(Environment ambiente) {
        if (!Arrays.asList(ambiente.getActiveProfiles()).contains(PERFIL_LOCAL)) {
            throw new IllegalStateException(
                    "bienestar.recaptcha.modo-simulado solo se permite con el perfil 'local'");
        }
        LOG.warn("reCAPTCHA en modo simulado: no se verifica con Google. Solo para desarrollo local");
        return token -> VerificadorRecaptcha.Resultado.VALIDO;
    }
}
