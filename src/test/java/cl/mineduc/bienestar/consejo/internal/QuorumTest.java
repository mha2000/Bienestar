package cl.mineduc.bienestar.consejo.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class QuorumTest {

    @Test
    @DisplayName("RN-036: mayoría absoluta de los integrantes, con cantidades pares e impares")
    void mayoriaAbsoluta() {
        assertThat(Quorum.tiene(5, 3)).isTrue();
        assertThat(Quorum.tiene(5, 2)).isFalse();
        assertThat(Quorum.tiene(4, 3)).isTrue();
        assertThat(Quorum.tiene(4, 2)).isFalse();
        assertThat(Quorum.tiene(1, 1)).isTrue();
        assertThat(Quorum.tiene(1, 0)).isFalse();
        assertThat(Quorum.tiene(0, 0)).isFalse();
    }
}
