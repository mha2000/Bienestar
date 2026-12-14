package cl.mineduc.bienestar.acceso.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del módulo de acceso.
 *
 * @param primerAdministrador datos para crear el primer Administrador (D-5), desde ADMIN_LOGIN y
 *                            ADMIN_CLAVE_TEMPORAL
 */
@ConfigurationProperties("bienestar.acceso")
public record PropiedadesAcceso(PrimerAdministrador primerAdministrador) {

    public PropiedadesAcceso {
        if (primerAdministrador == null) {
            primerAdministrador = new PrimerAdministrador(null, null);
        }
    }

    /** Vacíos: no se crea. */
    public record PrimerAdministrador(String login, String claveTemporal) {

        boolean estaDefinido() {
            return login != null && !login.isBlank() && claveTemporal != null && !claveTemporal.isBlank();
        }
    }
}
