package cl.mineduc.bienestar.documento.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PropiedadesDocumentos.class)
class ConfiguracionDocumentos {

    /** En producción se reemplaza según el almacenamiento que se defina (pendiente en CLAUDE.md). */
    @Bean
    AlmacenArchivos almacenArchivos(PropiedadesDocumentos propiedades) {
        return new AlmacenEnDisco(propiedades.directorio());
    }

    @Bean
    ValidadorArchivo validadorArchivo(PropiedadesDocumentos propiedades) {
        return new ValidadorArchivo(propiedades.tamanoMaximo(), propiedades.tiposPermitidos());
    }
}
