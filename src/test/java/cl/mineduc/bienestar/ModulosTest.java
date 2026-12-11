package cl.mineduc.bienestar;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModulosTest {

    @Test
    @DisplayName("Los módulos respetan sus límites")
    void verificaLimitesDeModulos() {
        ApplicationModules.of(BienestarApplication.class).verify();
    }
}
