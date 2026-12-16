package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.mineduc.bienestar.acceso.internal.UsuariosServicio.FormularioUsuario;
import cl.mineduc.bienestar.acceso.internal.UsuariosServicio.UsuarioInvalidoException;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.persona.Personas;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.test.util.ReflectionTestUtils;

/** C-04: siempre debe quedar al menos un Administrador activo. */
class UsuariosServicioTest {

    private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
    private final PerfilRepositorio perfiles = mock(PerfilRepositorio.class);
    private final Personas personas = mock(Personas.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<cl.mineduc.bienestar.auditoria.UsuarioActual> actual = mock(ObjectProvider.class);
    @SuppressWarnings("unchecked")
    private final FindByIndexNameSessionRepository<Session> sesiones = mock(FindByIndexNameSessionRepository.class);

    private UsuariosServicio servicio;
    private UsuarioEntidad unicoAdministrador;
    private PerfilEntidad administrador;
    private PerfilEntidad beneficios;

    @BeforeEach
    void preparar() {
        servicio = new UsuariosServicio(usuarios, perfiles, personas, mock(PasswordEncoder.class),
                mock(CorreoClaveTemporal.class), mock(Auditoria.class), actual, sesiones, mock(Catalogos.class));
        administrador = PerfilEntidad.nuevo("Administrador", null);
        ReflectionTestUtils.setField(administrador, "id", 1L);
        beneficios = PerfilEntidad.nuevo("Beneficios", null);
        ReflectionTestUtils.setField(beneficios, "id", 2L);
        unicoAdministrador = UsuarioEntidad.nuevoAprobado("admin", "Admin", "{bcrypt}x", Instant.now(), null);
        unicoAdministrador.agregarPerfil(administrador);
        ReflectionTestUtils.setField(unicoAdministrador, "id", 10L);
        ReflectionTestUtils.setField(unicoAdministrador, "run", "12345678-5");
        ReflectionTestUtils.setField(unicoAdministrador, "personaId", 5L);
        when(usuarios.findById(10L)).thenReturn(Optional.of(unicoAdministrador));
        when(usuarios.existeOtroAdministradorActivo(anyLong())).thenReturn(false);
    }

    @Test
    @DisplayName("C-04: no se desactiva al último Administrador activo")
    void noDesactivaAlUltimo() {
        assertThatThrownBy(() -> servicio.desactivar(10L))
                .isInstanceOf(UsuarioInvalidoException.class)
                .hasMessage(UsuariosServicio.ULTIMO_ADMINISTRADOR);
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("C-04: no se le quita el perfil Administrador al último Administrador activo")
    void noQuitaElPerfil() {
        when(perfiles.findAllById(Set.of(2L))).thenReturn(List.of(beneficios));
        FormularioUsuario formulario = new FormularioUsuario(null, "Admin", null, null, "a@ejemplo.cl", null, null,
                Set.of(2L));

        assertThatThrownBy(() -> servicio.actualizar(10L, formulario))
                .isInstanceOf(UsuarioInvalidoException.class)
                .hasMessage(UsuariosServicio.ULTIMO_ADMINISTRADOR)
                .satisfies(e -> assertThat(((UsuarioInvalidoException) e).campo()).isEqualTo("perfiles"));
    }

    @Test
    @DisplayName("D-E2-P1-3: sin correo de acceso no se envía una contraseña temporal, aunque la persona tenga correo")
    void nuevaTemporalSinCorreo() {
        when(personas.buscar(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.nuevaClaveTemporal(10L))
                .hasMessage("El usuario no tiene correo para recibir la contraseña; complete su ficha");
    }
}
