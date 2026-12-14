package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@PruebaIntegracion
class PrimerAdministradorIT {

    @Autowired
    UsuarioRepositorio usuarios;

    @Autowired
    PrimerAdministradorServicio servicio;

    @Autowired
    PasswordEncoder codificador;

    @Autowired
    Auditoria auditoria;

    @Autowired
    TransactionTemplate transaccion;

    @Test
    @DisplayName("D-5: al partir crea el primer Administrador, aprobado y con contraseña temporal (RN-047)")
    void creaElPrimerAdministrador() {
        UsuarioEntidad admin = transaccion.execute(estado ->
                usuarios.findByLogin(PruebaIntegracion.ADMIN_LOGIN).orElseThrow());

        assertThat(admin.estaHabilitado()).isTrue();
        assertThat(admin.isDebeCambiarClave()).isTrue();
        assertThat(admin.nombresDePerfiles()).containsExactly("Administrador");
        assertThat(admin.getClaveHash()).startsWith("{bcrypt}").doesNotContain(PruebaIntegracion.ADMIN_CLAVE_TEMPORAL);
        assertThat(codificador.matches(PruebaIntegracion.ADMIN_CLAVE_TEMPORAL, admin.getClaveHash())).isTrue();
        assertThat(auditoria.buscarPorEntidad("usuario", admin.getId()))
                .extracting(EventoAuditoria::accion)
                .containsExactly("CREAR");
    }

    @Test
    @DisplayName("D-5: si ya existe un Administrador activo no crea otro")
    void noDuplica() {
        long antes = usuarios.count();

        assertThat(servicio.crearSiFalta()).isFalse();
        assertThat(usuarios.count()).isEqualTo(antes);
    }
}
