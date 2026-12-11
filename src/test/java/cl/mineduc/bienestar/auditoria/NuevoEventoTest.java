package cl.mineduc.bienestar.auditoria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NuevoEventoTest {

    @Test
    @DisplayName("RF-ACC-005: un evento válido conserva sus valores, incluidos los nulos")
    void eventoValido() {
        Map<String, Object> antes = new HashMap<>();
        antes.put("tope", 5000);
        antes.put("vigenteHasta", null);

        NuevoEvento evento = new NuevoEvento("catalogo", "beneficio_regla", 7L, "MODIFICAR", antes, Map.of("tope", 6000));

        assertThat(evento.antes()).containsEntry("tope", 5000).containsEntry("vigenteHasta", null);
        assertThat(evento.despues()).containsEntry("tope", 6000);
    }

    @Test
    @DisplayName("RF-ACC-005: los valores del evento no se pueden modificar después de crearlo")
    void valoresInmutables() {
        Map<String, Object> despues = new HashMap<>(Map.of("nombre", "Ejemplo"));
        NuevoEvento evento = NuevoEvento.creacion("catalogo", "institucion", 1L, despues);
        despues.put("nombre", "Otro");

        assertThat(evento.despues()).containsEntry("nombre", "Ejemplo");
        assertThat(evento.accion()).isEqualTo("CREAR");
        assertThat(evento.antes()).isNull();
        assertThatThrownBy(() -> evento.despues().put("x", 1)).isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"clave", "claveHash", "clave_hash", "password", "accessToken", "secreto", "contraseña"})
    @DisplayName("RF-ACC-005: la auditoría rechaza contraseñas, hashes, tokens y secretos")
    void rechazaCamposSensibles(String campo) {
        Map<String, Object> valores = Map.of(campo, "valor-inventado");

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NuevoEvento("acceso", "usuario", 1L, "MODIFICAR", null, valores))
                .withMessageContaining(campo);
    }

    @Test
    @DisplayName("RF-ACC-005: también revisa campos sensibles dentro de mapas y listas")
    void rechazaCamposSensiblesAnidados() {
        Map<String, Object> valores = Map.of("usuarios", List.of(Map.of("login", "u1", "password", "x")));

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NuevoEvento("acceso", "usuario", 1L, "MODIFICAR", valores, null));
    }

    @Test
    @DisplayName("RF-ACC-005: admite indicadores sin secreto, como debeCambiarClave")
    void admiteIndicadorDeClave() {
        NuevoEvento evento = new NuevoEvento("acceso", "usuario", 1L, "MODIFICAR",
                Map.of("debeCambiarClave", true), Map.of("debeCambiarClave", false));

        assertThat(evento.despues()).containsEntry("debeCambiarClave", false);
    }

    @Test
    @DisplayName("RF-ACC-005: módulo, entidad y acción son obligatorios y con largo máximo")
    void validaCamposObligatorios() {
        assertThatIllegalArgumentException().isThrownBy(() -> new NuevoEvento(" ", "e", null, "CREAR", null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new NuevoEvento(null, "e", null, "CREAR", null, null));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NuevoEvento("x".repeat(21), "e", null, "CREAR", null, null));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NuevoEvento("m", "e".repeat(61), null, "CREAR", null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new NuevoEvento("m", "e", null, "crear", null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new NuevoEvento("m", "e", null, null, null, null));
    }
}
