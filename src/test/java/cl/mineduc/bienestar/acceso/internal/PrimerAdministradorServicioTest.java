package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.mineduc.bienestar.auditoria.Auditoria;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class PrimerAdministradorServicioTest {

    private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
    private final PerfilRepositorio perfiles = mock(PerfilRepositorio.class);
    private final PasswordEncoder codificador = mock(PasswordEncoder.class);
    private final Auditoria auditoria = mock(Auditoria.class);

    private PrimerAdministradorServicio servicio(String login, String clave) {
        PropiedadesAcceso propiedades = new PropiedadesAcceso(new PropiedadesAcceso.PrimerAdministrador(login, clave));
        return new PrimerAdministradorServicio(usuarios, perfiles, codificador, auditoria, propiedades);
    }

    @Test
    @DisplayName("D-5: sin ADMIN_LOGIN o ADMIN_CLAVE_TEMPORAL no crea nada")
    void sinDatos() {
        assertThat(servicio(null, null).crearSiFalta()).isFalse();
        assertThat(servicio("admin", " ").crearSiFalta()).isFalse();
        assertThat(new PropiedadesAcceso(null).primerAdministrador().estaDefinido()).isFalse();
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("RN-047: no crea el Administrador con una contraseña temporal de menos de 12 caracteres")
    void claveCorta() {
        assertThat(servicio("admin", "corta-11-ch").crearSiFalta()).isFalse();
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("D-5: no crea el Administrador si el login ya existe")
    void loginExistente() {
        when(usuarios.existsByLogin("admin")).thenReturn(true);

        assertThat(servicio("admin", "Temporal-Inventada-2026").crearSiFalta()).isFalse();
        verify(usuarios, never()).saveAndFlush(any());
        verify(auditoria, never()).registrar(any());
    }
}
