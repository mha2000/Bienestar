package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReglasClaveTest {

    private static final String TEMPORAL = "Temporal-Inventada-1";

    private static java.util.Map<String, String> validar(String nueva, String confirmacion) {
        return ReglasClave.validar(nueva, confirmacion, TEMPORAL::equals);
    }

    @Test
    @DisplayName("RN-047: acepta de 12 a 64 caracteres, distinta de la temporal y confirmada")
    void valida() {
        assertThat(validar("Nueva-Clave1", "Nueva-Clave1")).isEmpty();
        assertThat(validar("x".repeat(64), "x".repeat(64))).isEmpty();
    }

    @Test
    @DisplayName("RN-047: rechaza menos de 12 caracteres")
    void corta() {
        assertThat(validar("Corta-11-ch", "Corta-11-ch"))
                .containsEntry("nueva", "La contraseña debe tener al menos 12 caracteres");
        assertThat(validar(null, "")).containsKey("nueva");
    }

    @Test
    @DisplayName("RF-ACC-006: rechaza más de 64 caracteres o más de 72 bytes")
    void larga() {
        assertThat(validar("x".repeat(65), "x".repeat(65)))
                .containsEntry("nueva", "La contraseña admite hasta 64 caracteres");
        assertThat(validar("ñ".repeat(40), "ñ".repeat(40)))
                .containsEntry("nueva", "La contraseña es demasiado larga");
    }

    @Test
    @DisplayName("RF-ACC-006: rechaza una contraseña igual a la temporal")
    void igualALaTemporal() {
        assertThat(validar(TEMPORAL, TEMPORAL))
                .containsEntry("nueva", "La nueva contraseña debe ser distinta de la temporal");
    }

    @Test
    @DisplayName("RF-ACC-006: la confirmación debe coincidir")
    void noCoinciden() {
        assertThat(validar("Nueva-Clave-1", "Nueva-Clave-2"))
                .containsOnlyKeys("confirmacion")
                .containsEntry("confirmacion", "Las contraseñas no coinciden");
    }
}
