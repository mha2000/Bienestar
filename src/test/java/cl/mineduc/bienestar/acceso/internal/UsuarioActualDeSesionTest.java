package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class UsuarioActualDeSesionTest {

    private final UsuarioActualDeSesion usuarioActual = new UsuarioActualDeSesion();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("RF-ACC-005: la auditoría registra al usuario de la sesión")
    void usuarioDeLaSesion() {
        CuentaUsuario cuenta = new CuentaUsuario(7L, "jperez", "Nombre Inventado", "{bcrypt}x", true, false, false,
                List.of("Beneficios"));
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(cuenta, null, cuenta.getAuthorities()));

        assertThat(usuarioActual.id()).contains(7L);
    }

    @Test
    @DisplayName("Sin sesión, o con otro tipo de usuario, la operación es del sistema")
    void sinSesion() {
        assertThat(usuarioActual.id()).isEmpty();

        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("otro", "x"));
        assertThat(usuarioActual.id()).isEmpty();
    }

    @Test
    @DisplayName("La cuenta expone sus perfiles y borra el hash después del ingreso")
    void cuenta() {
        CuentaUsuario cuenta = new CuentaUsuario(7L, "jperez", "Nombre Inventado", "{bcrypt}x", false, true, true,
                List.of("Contador"));

        assertThat(cuenta.getUsername()).isEqualTo("jperez");
        assertThat(cuenta.getNombre()).isEqualTo("Nombre Inventado");
        assertThat(cuenta.isEnabled()).isFalse();
        assertThat(cuenta.isAccountNonLocked()).isFalse();
        assertThat(cuenta.isDebeCambiarClave()).isTrue();
        assertThat(cuenta.getAuthorities()).extracting(Object::toString).containsExactly("PERFIL_Contador");
        cuenta.eraseCredentials();
        assertThat(cuenta.getPassword()).isNull();
    }
}
