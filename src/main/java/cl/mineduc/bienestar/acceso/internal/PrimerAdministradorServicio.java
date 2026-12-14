package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea el primer Administrador desde la configuración (D-5), solo si no hay ningún Administrador activo. Debe
 * cambiar la contraseña temporal en su primer ingreso (RN-047).
 */
@Service
class PrimerAdministradorServicio {

    private static final Logger LOG = LoggerFactory.getLogger(PrimerAdministradorServicio.class);

    static final int LARGO_MINIMO_CLAVE = 12;
    static final String NOMBRE = "Administrador inicial";

    private final UsuarioRepositorio usuarios;
    private final PerfilRepositorio perfiles;
    private final PasswordEncoder codificador;
    private final Auditoria auditoria;
    private final PropiedadesAcceso.PrimerAdministrador datos;

    PrimerAdministradorServicio(UsuarioRepositorio usuarios, PerfilRepositorio perfiles, PasswordEncoder codificador,
            Auditoria auditoria, PropiedadesAcceso propiedades) {
        this.usuarios = usuarios;
        this.perfiles = perfiles;
        this.codificador = codificador;
        this.auditoria = auditoria;
        this.datos = propiedades.primerAdministrador();
    }

    /** @return verdadero si lo creó */
    @Transactional
    public boolean crearSiFalta() {
        if (usuarios.existeActivoConPerfil(PerfilEntidad.ADMINISTRADOR)) {
            return false;
        }
        if (!datos.estaDefinido()) {
            LOG.warn("No hay un Administrador activo. Defina ADMIN_LOGIN y ADMIN_CLAVE_TEMPORAL para crear el primero");
            return false;
        }
        if (datos.claveTemporal().length() < LARGO_MINIMO_CLAVE) {
            LOG.error("No se creó el primer Administrador: ADMIN_CLAVE_TEMPORAL debe tener al menos {} caracteres",
                    LARGO_MINIMO_CLAVE);
            return false;
        }
        if (usuarios.existsByLogin(datos.login())) {
            LOG.error("No se creó el primer Administrador: ya existe un usuario con el login de ADMIN_LOGIN");
            return false;
        }

        PerfilEntidad administrador = perfiles.findByNombre(PerfilEntidad.ADMINISTRADOR)
                .orElseThrow(() -> new IllegalStateException("Falta el perfil Administrador en la semilla"));
        UsuarioEntidad usuario = UsuarioEntidad.nuevoAprobado(datos.login(), NOMBRE,
                codificador.encode(datos.claveTemporal()), Instant.now().truncatedTo(ChronoUnit.MICROS), null);
        usuario.agregarPerfil(administrador);
        usuarios.saveAndFlush(usuario);

        auditoria.registrar(NuevoEvento.creacion("acceso", "usuario", usuario.getId(), Map.of(
                "login", usuario.getLogin(),
                "nombre", NOMBRE,
                "perfiles", usuario.nombresDePerfiles(),
                "debeCambiarClave", true,
                "origen", "primer Administrador desde la configuración")));
        LOG.info("Se creó el primer Administrador; debe cambiar su contraseña temporal al ingresar");
        return true;
    }
}
