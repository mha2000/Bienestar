package cl.mineduc.bienestar.acceso.internal;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.NuevoEvento;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Persona;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutInvalidoException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * RF-ACC-003: usuarios del sistema. Cada operación queda auditada, sin claves ni hashes (RF-ACC-005). La persona
 * se gestiona por la interfaz pública de persona; la lista usa solo tablas de acceso (A-5).
 */
@Service
class UsuariosServicio {

    private static final String MODULO = "acceso";
    private static final String ENTIDAD = "usuario";
    static final String ULTIMO_ADMINISTRADOR = "Debe existir al menos un usuario Administrador activo";

    /** Datos de la ficha, tal como llegan del formulario. */
    record FormularioUsuario(String rut, String nombres, String apellidoPaterno, String apellidoMaterno,
            String correoInstitucional, String login, String cargo, Set<Long> perfiles, Long region) {

        /** Sin región (D-P4-3): para los perfiles que no la exigen. */
        FormularioUsuario(String rut, String nombres, String apellidoPaterno, String apellidoMaterno,
                String correoInstitucional, String login, String cargo, Set<Long> perfiles) {
            this(rut, nombres, apellidoPaterno, apellidoMaterno, correoInstitucional, login, cargo, perfiles, null);
        }
    }

    static final String REGION_EXIGIDA = "Los perfiles de alcance regional exigen la región del usuario";

    /** Error de validación de un campo, o general si el campo es {@code null}. */
    static class UsuarioInvalidoException extends RuntimeException {

        private final String campo;

        UsuarioInvalidoException(String campo, String mensaje) {
            super(mensaje);
            this.campo = campo;
        }

        String campo() {
            return campo;
        }
    }

    private final UsuarioRepositorio usuarios;
    private final PerfilRepositorio perfiles;
    private final Catalogos catalogos;
    private final Personas personas;
    private final PasswordEncoder codificador;
    private final CorreoClaveTemporal correo;
    private final Auditoria auditoria;
    private final ObjectProvider<UsuarioActual> usuarioActual;
    private final FindByIndexNameSessionRepository<? extends Session> sesiones;

    @SuppressWarnings("java:S107")
    UsuariosServicio(UsuarioRepositorio usuarios, PerfilRepositorio perfiles, Personas personas,
            PasswordEncoder codificador, CorreoClaveTemporal correo, Auditoria auditoria,
            ObjectProvider<UsuarioActual> usuarioActual, FindByIndexNameSessionRepository<? extends Session> sesiones,
            Catalogos catalogos) {
        this.usuarios = usuarios;
        this.catalogos = catalogos;
        this.perfiles = perfiles;
        this.personas = personas;
        this.codificador = codificador;
        this.correo = correo;
        this.auditoria = auditoria;
        this.usuarioActual = usuarioActual;
        this.sesiones = sesiones;
    }

    @Transactional(readOnly = true)
    public UsuarioEntidad buscar(long id) {
        return usuarios.findById(id).orElseThrow(() -> new NoSuchElementException("No existe el usuario " + id));
    }

    @Transactional(readOnly = true)
    public Optional<Persona> personaDe(UsuarioEntidad usuario) {
        return usuario.getPersonaId() == null ? Optional.empty() : personas.buscar(usuario.getPersonaId());
    }

    /** Crea el usuario «Por aprobar» y le envía la contraseña temporal; si el correo falla, no se guarda nada. */
    @Transactional
    public UsuarioEntidad crear(FormularioUsuario formulario) {
        Rut rut = rut(formulario.rut());
        DatosPersona datos = datosPersona(rut, formulario);
        String login = login(formulario.login());
        String cargo = cargo(formulario.cargo());
        Set<PerfilEntidad> asignados = perfilesDe(formulario.perfiles());
        Long region = region(formulario.region(), null, asignados);
        if (usuarios.existsByRun(rut.valor())) {
            throw new UsuarioInvalidoException("rut", "El usuario ya está registrado");
        }
        Persona persona = personas.buscarPorRut(rut)
                .map(existente -> personas.actualizar(existente.id(), paraPersona(existente, datos)))
                .orElseGet(() -> personas.registrar(datos));

        String clave = GeneradorClave.nueva();
        UsuarioEntidad usuario = UsuarioEntidad.nuevoPorAprobar(login, datos.nombreCompleto(), rut.valor(), cargo,
                persona.id(), codificador.encode(clave), ahora(), actual());
        asignados.forEach(usuario::agregarPerfil);
        usuario.asignarRegion(region);
        usuario.asignarCorreoAcceso(datos.correoInstitucional());
        usuarios.saveAndFlush(usuario);
        auditoria.registrar(NuevoEvento.creacion(MODULO, ENTIDAD, usuario.getId(), valores(usuario)));
        correo.enviar(datos.correoInstitucional(), datos.nombreCompleto(), login, clave);
        return usuario;
    }

    @Transactional
    public UsuarioEntidad actualizar(long id, FormularioUsuario formulario) {
        UsuarioEntidad usuario = buscar(id);
        Rut rut = usuario.getRun() != null ? new Rut(usuario.getRun()) : rut(formulario.rut());
        if (usuario.getRun() == null && usuarios.existsByRun(rut.valor())) {
            throw new UsuarioInvalidoException("rut", "El usuario ya está registrado");
        }
        DatosPersona datos = datosPersona(rut, formulario);
        String cargo = cargo(formulario.cargo());
        Set<PerfilEntidad> asignados = perfilesDe(formulario.perfiles());
        Long region = region(formulario.region(), usuario.getRegionId(), asignados);
        boolean dejaDeSerAdministrador = esAdministrador(usuario)
                && asignados.stream().noneMatch(PerfilEntidad::esAdministrador);
        if (dejaDeSerAdministrador && usuario.estaHabilitado() && !usuarios.existeOtroAdministradorActivo(id)) {
            throw new UsuarioInvalidoException("perfiles", ULTIMO_ADMINISTRADOR);
        }
        Optional<Persona> existente = usuario.getPersonaId() != null ? personas.buscar(usuario.getPersonaId())
                : personas.buscarPorRut(rut);
        String correoAnterior = usuario.getCorreoAcceso();
        if (correoAnterior != null && !correoAnterior.equals(datos.correoInstitucional())) {
            existente.ifPresent(p -> personas.avisarCambio(p.id(), Set.of("correo para recibir la contraseña")));
        }
        Persona persona = existente.map(p -> personas.actualizar(p.id(), paraPersona(p, datos)))
                .orElseGet(() -> personas.registrar(datos));

        Map<String, Object> antes = valores(usuario);
        usuario.actualizarDatos(datos.nombreCompleto(), rut.valor(), cargo, persona.id(), asignados, ahora(), actual());
        usuario.asignarRegion(region);
        usuario.asignarCorreoAcceso(datos.correoInstitucional());
        usuarios.saveAndFlush(usuario);
        Map<String, Object> despues = valores(usuario);
        if (!antes.equals(despues)) {
            auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, id, "MODIFICAR", antes, despues));
        }
        return usuario;
    }

    /** RN-001, D-P4-2: la Jefatura de Bienestar aprueba el ingreso. */
    @Transactional
    public void aprobar(long id) {
        UsuarioEntidad usuario = buscar(id);
        if (usuario.estaAprobado()) {
            throw new UsuarioInvalidoException(null, "El ingreso de este usuario ya está aprobado");
        }
        usuario.aprobar(ahora(), actual());
        usuarios.saveAndFlush(usuario);
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, id, "APROBAR", Map.of("aprobado", false),
                Map.of("aprobado", true)));
    }

    /** RN-039: desbloqueo anticipado. */
    @Transactional
    public void desbloquear(long id) {
        UsuarioEntidad usuario = buscar(id);
        usuario.desbloquear(ahora(), actual());
        usuarios.saveAndFlush(usuario);
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, id, "DESBLOQUEAR", null, Map.of("bloqueado", false)));
    }

    /** RN-047: nueva contraseña temporal por correo; si el correo falla, la contraseña no cambia. */
    @Transactional
    public void nuevaClaveTemporal(long id) {
        UsuarioEntidad usuario = buscar(id);
        // D-E2-P1-3: nunca el correo de la persona, que se puede editar sin permisos sobre usuarios
        String destinatario = usuario.getCorreoAcceso();
        if (destinatario == null) {
            throw new UsuarioInvalidoException(null,
                    "El usuario no tiene correo para recibir la contraseña; complete su ficha");
        }
        String clave = GeneradorClave.nueva();
        usuario.asignarClaveTemporal(codificador.encode(clave), ahora(), actual());
        usuarios.saveAndFlush(usuario);
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, id, "NUEVA_CLAVE_TEMPORAL", null,
                Map.of("debeCambiarClave", true)));
        correo.enviar(destinatario, usuario.getNombre(), usuario.getLogin(), clave);
    }

    /** RN-032: desactivar en vez de eliminar; cierra de inmediato sus sesiones abiertas (D-P4-6). */
    @Transactional
    public void desactivar(long id) {
        UsuarioEntidad usuario = buscar(id);
        if (esAdministrador(usuario) && usuario.estaHabilitado() && !usuarios.existeOtroAdministradorActivo(id)) {
            throw new UsuarioInvalidoException(null, ULTIMO_ADMINISTRADOR);
        }
        usuario.cambiarActivo(false, ahora(), actual());
        usuarios.saveAndFlush(usuario);
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, id, "DESACTIVAR", Map.of("activo", true),
                Map.of("activo", false)));
        sesiones.findByPrincipalName(usuario.getLogin()).keySet().forEach(sesiones::deleteById);
    }

    @Transactional
    public void reactivar(long id) {
        UsuarioEntidad usuario = buscar(id);
        usuario.cambiarActivo(true, ahora(), actual());
        usuarios.saveAndFlush(usuario);
        auditoria.registrar(new NuevoEvento(MODULO, ENTIDAD, id, "REACTIVAR", Map.of("activo", false),
                Map.of("activo", true)));
    }

    @Transactional(readOnly = true)
    public List<PerfilEntidad> todosLosPerfiles() {
        return perfiles.findAll().stream().sorted((a, b) -> a.getNombre().compareTo(b.getNombre())).toList();
    }

    // ------------------------------------------------------------ validaciones

    private static Rut rut(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new UsuarioInvalidoException("rut", "Debe ingresar el RUT");
        }
        try {
            return Rut.de(texto);
        } catch (RutInvalidoException e) {
            throw new UsuarioInvalidoException("rut", e.getMessage());
        }
    }

    /**
     * Lo que Usuarios escribe en la persona: nombres y apellidos. El correo del formulario es el de acceso; solo pasa a
     * ser el institucional de la persona si esta no tenía ninguno (D-E2-P1-3).
     */
    private static DatosPersona paraPersona(Persona existente, DatosPersona datos) {
        String institucional = existente.datos().correoInstitucional();
        return new DatosPersona(datos.rut(), datos.nombres(), datos.apellidoPaterno(), datos.apellidoMaterno(),
                institucional != null ? institucional : datos.correoInstitucional());
    }

    private static DatosPersona datosPersona(Rut rut, FormularioUsuario formulario) {
        DatosPersona datos;
        try {
            datos = new DatosPersona(rut, formulario.nombres(), formulario.apellidoPaterno(),
                    formulario.apellidoMaterno(), formulario.correoInstitucional());
        } catch (IllegalArgumentException e) {
            throw new UsuarioInvalidoException(campoDe(e.getMessage()), e.getMessage());
        }
        if (datos.correoInstitucional() == null) {
            throw new UsuarioInvalidoException("correoInstitucional",
                    "Debe ingresar el correo para recibir la contraseña");
        }
        return datos;
    }

    private static String campoDe(String mensaje) {
        if (mensaje.contains("nombres")) {
            return "nombres";
        }
        if (mensaje.contains("apellido paterno")) {
            return "apellidoPaterno";
        }
        if (mensaje.contains("apellido materno")) {
            return "apellidoMaterno";
        }
        return "correoInstitucional";
    }

    private String login(String texto) {
        String login = texto == null ? "" : texto.strip();
        if (!login.matches("[A-Za-z0-9._-]{3,60}")) {
            throw new UsuarioInvalidoException("login",
                    "El nombre de usuario debe tener de 3 a 60 letras, números, puntos, guiones o guiones bajos");
        }
        if (usuarios.existsByLogin(login)) {
            throw new UsuarioInvalidoException("login", "El nombre de usuario ya existe");
        }
        return login;
    }

    private static String cargo(String texto) {
        String cargo = texto == null ? "" : texto.strip();
        if (cargo.length() > 100) {
            throw new UsuarioInvalidoException("cargo", "El cargo admite hasta 100 caracteres");
        }
        return cargo.isEmpty() ? null : cargo;
    }

    private Set<PerfilEntidad> perfilesDe(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new UsuarioInvalidoException("perfiles", "Debe asignar al menos un perfil");
        }
        Set<PerfilEntidad> asignados = new HashSet<>(perfiles.findAllById(ids));
        if (asignados.size() != ids.size()) {
            throw new UsuarioInvalidoException("perfiles", "Uno de los perfiles no existe");
        }
        return asignados;
    }

    /**
     * D-P4-3, D-P6-5: la región debe existir y estar activa, salvo que sea la que el usuario ya tenía (D-P6-3). Los
     * perfiles con alcance regional la exigen.
     */
    private Long region(Long region, Long actual, Set<PerfilEntidad> asignados) {
        if (region != null) {
            ValorCatalogo valor = catalogos.buscar(Catalogo.REGION, region)
                    .orElseThrow(() -> new UsuarioInvalidoException("region", "Debe elegir la región"));
            if (!valor.activo() && !region.equals(actual)) {
                throw new UsuarioInvalidoException("region", "La región elegida está inactiva");
            }
        } else if (asignados.stream().anyMatch(PerfilEntidad::tieneAlcanceRegional)) {
            throw new UsuarioInvalidoException("region", REGION_EXIGIDA);
        }
        return region;
    }

    private static boolean esAdministrador(UsuarioEntidad usuario) {
        return usuario.getPerfiles().stream().anyMatch(PerfilEntidad::esAdministrador);
    }

    static Map<String, Object> valores(UsuarioEntidad usuario) {
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("login", usuario.getLogin());
        valores.put("nombre", usuario.getNombre());
        valores.put("rut", usuario.getRun());
        valores.put("cargo", usuario.getCargo());
        valores.put("perfiles", new ArrayList<>(usuario.nombresDePerfiles()));
        valores.put("regionId", usuario.getRegionId());
        valores.put("correoAcceso", usuario.getCorreoAcceso());
        return valores;
    }

    private Long actual() {
        UsuarioActual usuario = usuarioActual.getIfAvailable();
        return usuario == null ? null : usuario.id().orElse(null);
    }

    private static Instant ahora() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
