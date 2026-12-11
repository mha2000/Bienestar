package cl.mineduc.bienestar;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@PruebaIntegracion
class BaseDeDatosIT {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    @DisplayName("La aplicación parte y se conecta a PostgreSQL 16")
    void seConectaAPostgres16() {
        String version = jdbc.queryForObject("show server_version", String.class);

        assertThat(version).startsWith("16.");
    }
}
