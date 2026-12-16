package cl.mineduc.bienestar.comun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.comun.Alcance.Tipo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AlcanceTest {

    @Test
    @DisplayName("RN-028: cada alcance incluye solo los registros que le corresponden")
    void incluye() {
        assertThat(Alcance.total().incluye(5L)).isTrue();
        assertThat(Alcance.total().incluye(null)).isTrue();
        assertThat(Alcance.regional(5).incluye(5L)).isTrue();
        assertThat(Alcance.regional(5).incluye(6L)).isFalse();
        assertThat(Alcance.regional(5).incluye(null)).isFalse();
        assertThat(Alcance.ninguno().incluye(5L)).isFalse();
        assertThat(Alcance.ninguno().incluye(null)).isFalse();
    }

    @Test
    @DisplayName("RN-028: no se puede construir un alcance regional sin región, ni uno total con región")
    void coherencia() {
        assertThatThrownBy(() -> new Alcance(Tipo.REGIONAL, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Alcance(Tipo.TOTAL, 5L)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Alcance(null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(Alcance.total().esTotal()).isTrue();
        assertThat(Alcance.ninguno().esNinguno()).isTrue();
    }
}
