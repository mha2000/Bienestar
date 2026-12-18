package cl.mineduc.bienestar;

import cl.mineduc.bienestar.acceso.internal.CorreoCapturado;
import cl.mineduc.bienestar.acceso.internal.RecaptchaControlable;
import cl.mineduc.bienestar.consejo.EnlacesDePrueba;
import cl.mineduc.bienestar.persona.internal.AvisosCapturados;
import cl.mineduc.bienestar.web.ControladorErroresPrueba;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Configuración común de las pruebas de integración. Spring reutiliza el contexto, y con él un solo
 * contenedor PostgreSQL 16, en todas las clases anotadas con {@link PruebaIntegracion}.
 */
@TestConfiguration(proxyBeanMethods = false)
public class ConfiguracionPruebas {

    /** Usuario inventado con el que operan las pruebas anotadas con {@link ComoUsuarioDePrueba}. */
    public static final long USUARIO_PRUEBA = 900_001L;

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:16");
    }

    /** Google simulado; reemplaza al verificador real en todas las pruebas de integración. */
    @Bean
    @Primary
    RecaptchaControlable recaptchaControlable() {
        return new RecaptchaControlable();
    }

    /** Correo simulado; ninguna prueba envía correo real. */
    @Bean
    @Primary
    CorreoCapturado correoCapturado() {
        return new CorreoCapturado();
    }

    /** Avisos de cambio de datos personales, simulados (D-E2-P1-4). */
    @Bean
    @Primary
    AvisosCapturados avisosCapturados() {
        return new AvisosCapturados();
    }

    /** Controlador que lanza cada clase de error, para probar la página de error común (plan E1-ERR). */
    @Bean
    ControladorErroresPrueba controladorErroresPrueba() {
        return new ControladorErroresPrueba();
    }

    /** Un módulo simulado que cita acuerdos del Consejo (RF-CSJ-002), mientras catalogo no exista. */
    @Bean
    EnlacesDePrueba enlacesDePrueba() {
        return new EnlacesDePrueba();
    }
}
