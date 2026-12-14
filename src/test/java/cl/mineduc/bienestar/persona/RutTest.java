package cl.mineduc.bienestar.persona;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RutTest {

    @ParameterizedTest
    @ValueSource(strings = {"12.345.678-5", "12345678-5", "123456785", " 12.345.678 - 5 ", "012345678-5"})
    @DisplayName("RNF-017: acepta un RUT válido escrito de distintas formas y lo normaliza")
    void normaliza(String escrito) {
        Rut rut = Rut.de(escrito);

        assertThat(rut.valor()).isEqualTo("12345678-5");
        assertThat(rut.formateado()).isEqualTo("12.345.678-5");
        assertThat(rut).hasToString("12345678-5");
    }

    @Test
    @DisplayName("RNF-017: dígito verificador K y 0, en mayúscula o minúscula")
    void digitosEspeciales() {
        assertThat(Rut.de("6-k").valor()).isEqualTo("6-K");
        assertThat(Rut.digitoVerificador("6")).isEqualTo("K");
        assertThat(Rut.digitoVerificador("3")).isEqualTo("5");
        assertThat(Rut.digitoVerificador("12345675")).isEqualTo("0");
        assertThat(Rut.de("9.876.543-3").formateado()).isEqualTo("9.876.543-3");
        assertThat(Rut.de("1-9").formateado()).isEqualTo("1-9");
    }

    @ParameterizedTest
    @ValueSource(strings = {"12.345.678-6", "abc", "", "12.345.678", "123456789-5", "12.345.678-X"})
    @DisplayName("RNF-017: rechaza formato o dígito verificador inválidos con «El RUT no es válido»")
    void rechaza(String escrito) {
        assertThatThrownBy(() -> Rut.de(escrito))
                .isInstanceOf(RutInvalidoException.class)
                .hasMessage("El RUT no es válido");
    }

    @Test
    @DisplayName("Un RUT sin normalizar no se puede construir directamente")
    void constructorExigeNormalizado() {
        assertThatThrownBy(() -> Rut.de(null)).isInstanceOf(RutInvalidoException.class);
        assertThatThrownBy(() -> new Rut("12.345.678-5")).isInstanceOf(RutInvalidoException.class);
        assertThatThrownBy(() -> new Rut("123456785")).isInstanceOf(RutInvalidoException.class);
    }

    @Test
    @DisplayName("Datos de la persona: nombres obligatorios, largos máximos y correo válido")
    void datosPersona() {
        Rut rut = RutsDePrueba.nuevo();

        DatosPersona datos = new DatosPersona(rut, " Persona ", "Inventada", null, "persona@ejemplo.cl");
        assertThat(datos.nombres()).isEqualTo("Persona");
        assertThat(datos.nombreCompleto()).isEqualTo("Persona Inventada");
        assertThat(new DatosPersona(rut, "A", "B", "C", " ").nombreCompleto()).isEqualTo("A B C");
        assertThatThrownBy(() -> new DatosPersona(null, "A", null, null, null)).hasMessage("El RUT es obligatorio");
        assertThatThrownBy(() -> new DatosPersona(rut, " ", null, null, null)).hasMessage("Debe ingresar los nombres");
        assertThatThrownBy(() -> new DatosPersona(rut, "A", "x".repeat(61), null, null))
                .hasMessage("El apellido paterno admite hasta 60 caracteres");
        assertThatThrownBy(() -> new DatosPersona(rut, "A", null, null, "sin-arroba"))
                .hasMessage("El correo institucional no es válido");
    }
}
