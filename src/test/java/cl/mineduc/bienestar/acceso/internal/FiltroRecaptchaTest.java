package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import cl.mineduc.bienestar.acceso.internal.VerificadorRecaptcha.Resultado;
import jakarta.servlet.FilterChain;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

class FiltroRecaptchaTest {

    private final AuthenticationFailureHandler fallo = mock(AuthenticationFailureHandler.class);
    private final RegistroIngresos registro = mock(RegistroIngresos.class);
    private final FilterChain cadena = mock(FilterChain.class);
    private final RecaptchaControlable google = new RecaptchaControlable();
    private final Instant inicio = Instant.parse("2026-12-11T12:00:00Z");

    private FiltroRecaptcha filtro(Instant ahora) {
        return new FiltroRecaptcha(google, fallo, registro, Clock.fixed(ahora, ZoneOffset.UTC));
    }

    private static MockHttpServletRequest ingreso(MockHttpSession sesion) {
        MockHttpServletRequest solicitud = new MockHttpServletRequest("POST", "/ingreso");
        solicitud.setSession(sesion);
        solicitud.addParameter("recaptcha", "token-inventado");
        return solicitud;
    }

    @Test
    @DisplayName("RF-ACC-001: con puntaje bajo rechaza y solo permite reintentar después de 30 segundos")
    void esperaTreintaSegundos() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        google.responder(Resultado.PUNTAJE_BAJO);
        filtro(inicio).doFilter(ingreso(sesion), new MockHttpServletResponse(), cadena);

        google.responder(Resultado.VALIDO);
        filtro(inicio.plus(Duration.ofSeconds(29))).doFilter(ingreso(sesion), new MockHttpServletResponse(), cadena);
        verify(cadena, never()).doFilter(any(), any());
        verify(fallo, org.mockito.Mockito.times(2)).onAuthenticationFailure(any(), any(),
                argThat(e -> e instanceof RecaptchaRechazado r && r.debeEsperar()));

        filtro(inicio.plus(Duration.ofSeconds(30))).doFilter(ingreso(sesion), new MockHttpServletResponse(), cadena);
        verify(cadena).doFilter(any(), any());
    }

    @Test
    @DisplayName("Solo actúa en el POST de ingreso")
    void soloIngreso() throws Exception {
        google.responder(Resultado.INVALIDO);
        MockHttpServletRequest otra = new MockHttpServletRequest("GET", "/ingreso");

        filtro(inicio).doFilter(otra, new MockHttpServletResponse(), cadena);

        verify(cadena).doFilter(any(), any());
        verifyNoInteractions(fallo);
        assertThat(google.ultimoToken()).isNull();
    }

    @Test
    @DisplayName("D-P3-2: el modo simulado solo parte con el perfil local")
    void modoSimuladoSoloLocal() {
        MockEnvironment produccion = new MockEnvironment();
        produccion.setActiveProfiles("produccion");
        MockEnvironment local = new MockEnvironment();
        local.setActiveProfiles("local");

        assertThatIllegalStateException().isThrownBy(() -> ConfiguracionRecaptcha.simulado(new MockEnvironment()));
        assertThatIllegalStateException().isThrownBy(() -> ConfiguracionRecaptcha.simulado(produccion));
        assertThat(ConfiguracionRecaptcha.simulado(local).verificar(null)).isEqualTo(Resultado.VALIDO);
    }

    @Test
    @DisplayName("Valores por defecto de reCAPTCHA: siteverify, 2 s y 3 s")
    void valoresPorDefecto() {
        PropiedadesRecaptcha propiedades = new PropiedadesRecaptcha(null, null, 0.5, false, null, null, null);

        assertThat(propiedades.url()).hasToString("https://www.google.com/recaptcha/api/siteverify");
        assertThat(propiedades.tiempoConexion()).isEqualTo(Duration.ofSeconds(2));
        assertThat(propiedades.tiempoLectura()).isEqualTo(Duration.ofSeconds(3));
        assertThat(propiedades.activoEnNavegador()).isFalse();
        assertThat(new PropiedadesRecaptcha("clave", null, 0.5, false, null, null, null).activoEnNavegador()).isTrue();
        assertThat(new PropiedadesRecaptcha("clave", null, 0.5, true, null, null, null).activoEnNavegador()).isFalse();
    }
}
