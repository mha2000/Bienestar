package cl.mineduc.bienestar;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

/**
 * Prueba de integración con la aplicación completa y PostgreSQL 16 en Testcontainers. Todas las clases
 * *IT usan esta anotación, sin agregar otra configuración, para compartir el mismo contexto y contenedor.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest
@AutoConfigureMockMvc
@Import(ConfiguracionPruebas.class)
@TestPropertySource(properties = {
    "bienestar.documentos.directorio=" + PruebaIntegracion.DIRECTORIO_DOCUMENTOS,
    "bienestar.acceso.primer-administrador.login=" + PruebaIntegracion.ADMIN_LOGIN,
    "bienestar.acceso.primer-administrador.clave-temporal=" + PruebaIntegracion.ADMIN_CLAVE_TEMPORAL,
    // Independientes del .env de quien desarrolla: sin claves reales ni modo simulado
    "bienestar.recaptcha.clave-sitio=",
    "bienestar.recaptcha.clave-secreta=",
    "bienestar.recaptcha.modo-simulado=false"
})
public @interface PruebaIntegracion {

    /** Carpeta de documentos de las pruebas, dentro de target para que mvn clean la borre. */
    String DIRECTORIO_DOCUMENTOS = "target/almacen-documentos-pruebas";

    /** Primer Administrador inventado que se crea al partir el contexto de pruebas. */
    String ADMIN_LOGIN = "admin.prueba";

    /** Contraseña temporal inventada, solo para pruebas. */
    String ADMIN_CLAVE_TEMPORAL = "Temporal-Inventada-2026";
}
