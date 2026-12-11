package cl.mineduc.bienestar.acceso.internal;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración de reCAPTCHA v3 (CLAUDE.md, D-P3-2). La clave secreta viene de RECAPTCHA_SECRET_KEY: .env en
 * desarrollo y Vault en los demás ambientes; nunca en el repositorio.
 *
 * @param claveSitio     clave pública, para el navegador
 * @param claveSecreta   clave secreta, para verificar con Google
 * @param puntajeMinimo  puntaje mínimo aceptado (0,5)
 * @param modoSimulado   omite la verificación; solo se permite con el perfil {@code local}
 * @param url            dirección de verificación de Google
 * @param tiempoConexion tiempo máximo para conectar con Google
 * @param tiempoLectura  tiempo máximo para recibir la respuesta
 */
@ConfigurationProperties("bienestar.recaptcha")
public record PropiedadesRecaptcha(String claveSitio, String claveSecreta, double puntajeMinimo, boolean modoSimulado,
        URI url, Duration tiempoConexion, Duration tiempoLectura) {

    /** Acción que el navegador declara al pedir el token. */
    public static final String ACCION = "ingreso";

    public PropiedadesRecaptcha {
        if (url == null) {
            url = URI.create("https://www.google.com/recaptcha/api/siteverify");
        }
        if (tiempoConexion == null) {
            tiempoConexion = Duration.ofSeconds(2);
        }
        if (tiempoLectura == null) {
            tiempoLectura = Duration.ofSeconds(3);
        }
    }

    /** El navegador carga reCAPTCHA solo si hay clave pública y no está en modo simulado. */
    public boolean activoEnNavegador() {
        return !modoSimulado && claveSitio != null && !claveSitio.isBlank();
    }
}
