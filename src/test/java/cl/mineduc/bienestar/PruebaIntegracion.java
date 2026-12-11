package cl.mineduc.bienestar;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Prueba de integración con la aplicación completa y PostgreSQL 16 en Testcontainers. Todas las clases
 * *IT usan esta anotación, sin agregar otra configuración, para compartir el mismo contexto y contenedor.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest
@Import(ConfiguracionPruebas.class)
public @interface PruebaIntegracion {
}
