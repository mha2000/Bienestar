package cl.mineduc.bienestar;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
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
}
