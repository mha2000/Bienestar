package cl.mineduc.bienestar.acceso.internal;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PropiedadesAcceso.class)
class ConfiguracionAcceso {

    /** bcrypt por defecto, con prefijo {bcrypt}; cabe en clave_hash varchar(100). */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    ApplicationRunner crearPrimerAdministrador(PrimerAdministradorServicio servicio) {
        return argumentos -> servicio.crearSiFalta();
    }
}
