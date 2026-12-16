package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import jakarta.servlet.http.Cookie;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@PruebaIntegracion
class UsuariosIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    CorreoCapturado correo;

    @Autowired
    Auditoria auditoria;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    UsuarioRepositorio usuarioRepositorio;

    @Autowired
    PerfilRepositorio perfilRepositorio;

    @Autowired
    PasswordEncoder codificador;

    @Autowired
    TransactionTemplate transaccion;

    @Autowired
    cl.mineduc.bienestar.persona.Personas personas;

    UsuariosDePrueba usuarios;
    Cookie administrador;

    @BeforeEach
    void preparar() throws Exception {
        usuarios = new UsuariosDePrueba(usuarioRepositorio, perfilRepositorio, codificador, transaccion, jdbc);
        administrador = ingresar("Administrador");
    }

    @AfterEach
    void restaurar() {
        correo.fallar(false);
    }

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresar(mvc, usuarios.crear(perfil).getLogin(), UsuariosDePrueba.CLAVE);
    }

    private long perfil(String nombre) {
        return perfilRepositorio.findByNombre(nombre).orElseThrow().getId();
    }

    private static String loginNuevo() {
        return "usuario." + ThreadLocalRandom.current().nextInt(1_000_000, 9_999_999);
    }

    private MockHttpServletRequestBuilder alta(Rut rut, String login) {
        return post("/usuarios").cookie(administrador).with(csrf())
                .param("rut", rut.formateado()).param("nombres", "Persona").param("apellidoPaterno", "Inventada")
                .param("correoInstitucional", login + "@ejemplo.cl").param("login", login).param("cargo", "Analista")
                .param("perfiles", String.valueOf(perfil("Beneficios")));
    }

    private long idDe(String login) {
        return usuarioRepositorio.findByLogin(login).orElseThrow().getId();
    }

    private long region(String codigo) {
        return jdbc.queryForObject("select id from catalogo.region where codigo = ?", Long.class, codigo);
    }

    /** Alta con el perfil y la región indicados (región vacía si es null). */
    private MockHttpServletRequestBuilder altaRegional(String login, String perfil, String region) {
        MockHttpServletRequestBuilder solicitud = post("/usuarios").cookie(administrador).with(csrf())
                .param("rut", RutsDePrueba.nuevo().formateado()).param("nombres", "Persona")
                .param("apellidoPaterno", "Regional").param("correoInstitucional", login + "@ejemplo.cl")
                .param("login", login).param("perfiles", String.valueOf(perfil(perfil)));
        return region == null ? solicitud : solicitud.param("region", region);
    }

    @Test
    @DisplayName("D-P4-3, D-P6-5: la Coordinación regional exige la región del usuario; los demás perfiles no")
    void regionDelUsuario() throws Exception {
        assertThat(html(altaRegional(loginNuevo(), "Coordinación regional", null)))
                .contains(UsuariosServicio.REGION_EXIGIDA);
        assertThat(html(altaRegional(loginNuevo(), "Coordinación regional", "abc")))
                .contains("Debe elegir la región");

        String login = loginNuevo();
        long valparaiso = region("05");
        String ficha = mvc.perform(altaRegional(login, "Coordinación regional", String.valueOf(valparaiso)))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertThat(usuarioRepositorio.findByLogin(login).orElseThrow().getRegionId()).isEqualTo(valparaiso);
        assertThat(html(get(ficha).cookie(administrador)))
                .containsPattern("value=\"" + valparaiso + "\"\\s+selected");
        long id = usuarioRepositorio.findByLogin(login).orElseThrow().getId();
        assertThat(auditoria.buscarPorEntidad("usuario", id).get(0).despues())
                .containsEntry("regionId", (int) valparaiso);

        String sinRegion = loginNuevo();
        mvc.perform(altaRegional(sinRegion, "Beneficios", null)).andExpect(status().is3xxRedirection());
        assertThat(usuarioRepositorio.findByLogin(sinRegion).orElseThrow().getRegionId()).isNull();
    }

    private String html(MockHttpServletRequestBuilder solicitud) throws Exception {
        MvcResult resultado = mvc.perform(solicitud).andExpect(status().isOk()).andReturn();
        return resultado.getResponse().getContentAsString();
    }

    @Test
    @DisplayName("RF-ACC-003: crea el usuario de una persona nueva, «Por aprobar», y envía la temporal por correo")
    void crearUsuario() throws Exception {
        Rut rut = RutsDePrueba.nuevo();
        String login = loginNuevo();

        mvc.perform(alta(rut, login)).andExpect(redirectedUrlPattern("/usuarios/*"));

        UsuarioEntidad usuario = usuarioRepositorio.findByLogin(login).orElseThrow();
        assertThat(usuario.getRun()).isEqualTo(rut.valor());
        assertThat(usuario.estaAprobado()).isFalse();
        assertThat(usuario.isDebeCambiarClave()).isTrue();
        assertThat(personas.buscarPorRut(rut)).isPresent();
        CorreoCapturado.Mensaje mensaje = correo.ultimoPara(login);
        assertThat(mensaje.destinatario()).isEqualTo(login + "@ejemplo.cl");
        assertThat(mensaje.clave()).hasSize(GeneradorClave.LARGO);
        assertThat(codificador.matches(mensaje.clave(), usuario.getClaveHash())).isTrue();
        EventoAuditoria creacion = auditoria.buscarPorEntidad("usuario", usuario.getId()).getFirst();
        assertThat(creacion.accion()).isEqualTo("CREAR");
        assertThat(creacion.despues()).containsKeys("login", "rut", "perfiles").doesNotContainKey("clave");
        assertThat(creacion.despues().toString()).doesNotContain(mensaje.clave());
        assertThat(html(get("/usuarios/" + usuario.getId()).cookie(administrador))).contains("Por aprobar");
    }

    @Test
    @DisplayName("RN-001, D-P4-2: no ingresa hasta que la Jefatura de Bienestar aprueba; luego cambia la temporal")
    void aprobacionDeIngreso() throws Exception {
        String login = loginNuevo();
        mvc.perform(alta(RutsDePrueba.nuevo(), login));
        String clave = correo.ultimoPara(login).clave();
        long id = idDe(login);

        mvc.perform(post("/ingreso").param("usuario", login).param("clave", clave).with(csrf()))
                .andExpect(redirectedUrl("/ingreso"));
        mvc.perform(post("/usuarios/" + id + "/aprobar").cookie(administrador).with(csrf()))
                .andExpect(status().isForbidden());

        Cookie jefatura = ingresar("Jefatura de Bienestar");
        mvc.perform(post("/usuarios/" + id + "/aprobar").cookie(jefatura).with(csrf()))
                .andExpect(redirectedUrl("/usuarios/" + id));

        mvc.perform(post("/ingreso").param("usuario", login).param("clave", clave).with(csrf()))
                .andExpect(redirectedUrl("/clave"));
        assertThat(auditoria.buscarPorEntidad("usuario", id)).extracting(EventoAuditoria::accion)
                .containsSubsequence("CREAR", "APROBAR");
        mvc.perform(post("/usuarios/" + id + "/aprobar").cookie(jefatura).with(csrf()));
        assertThat(auditoria.buscarPorEntidad("usuario", id)).filteredOn(e -> e.accion().equals("APROBAR")).hasSize(1);
    }

    @Test
    @DisplayName("RF-ACC-003: una persona ya registrada se reutiliza; su RUT no admite un segundo usuario")
    void personaExistente() throws Exception {
        Rut rut = RutsDePrueba.nuevo();
        transaccion.executeWithoutResult(e -> personas.registrar(new DatosPersona(rut, "Previa", null, null, null)));
        String login = loginNuevo();

        mvc.perform(alta(rut, login)).andExpect(redirectedUrlPattern("/usuarios/*"));

        assertThat(personas.buscarPorRut(rut).orElseThrow().datos().apellidoPaterno()).isEqualTo("Inventada");
        assertThat(html(alta(rut, loginNuevo()))).contains("El usuario ya está registrado");
    }

    @Test
    @DisplayName("RF-ACC-003: validaciones junto a cada campo, conservando lo escrito")
    void validaciones() throws Exception {
        String login = loginNuevo();
        mvc.perform(alta(RutsDePrueba.nuevo(), login));

        assertThat(html(post("/usuarios").cookie(administrador).with(csrf()).param("rut", "12.345.678-9")
                .param("nombres", "Persona").param("correoInstitucional", "x@ejemplo.cl").param("login", loginNuevo())
                .param("perfiles", String.valueOf(perfil("Beneficios")))))
                .contains("El RUT no es válido", "value=\"12.345.678-9\"");
        assertThat(html(alta(RutsDePrueba.nuevo(), login))).contains("El nombre de usuario ya existe");
        assertThat(html(post("/usuarios").cookie(administrador).with(csrf()).param("rut", RutsDePrueba.nuevo().valor())
                .param("nombres", "Persona").param("correoInstitucional", "x@ejemplo.cl").param("login", "a b")
                .param("perfiles", String.valueOf(perfil("Beneficios")))))
                .contains("El nombre de usuario debe tener");
        assertThat(html(post("/usuarios").cookie(administrador).with(csrf())
                .param("rut", RutsDePrueba.nuevo().valor()).param("nombres", "Sin correo").param("login", loginNuevo())
                .param("perfiles", String.valueOf(perfil("Beneficios")))))
                .contains("Debe ingresar el correo para recibir la contraseña");
        String sinPerfiles = html(post("/usuarios").cookie(administrador).with(csrf())
                .param("rut", RutsDePrueba.nuevo().valor()).param("nombres", "Escrito")
                .param("correoInstitucional", "x@ejemplo.cl").param("login", loginNuevo()));
        assertThat(sinPerfiles).contains("Debe asignar al menos un perfil", "value=\"Escrito\"");
    }

    @Test
    @DisplayName("D-P4-4: si el correo no se puede enviar, no se guarda el usuario ni la persona")
    void correoCaido() throws Exception {
        Rut rut = RutsDePrueba.nuevo();
        String login = loginNuevo();
        correo.fallar(true);

        assertThat(html(alta(rut, login))).contains("No fue posible enviar el correo; intente nuevamente");

        assertThat(usuarioRepositorio.findByLogin(login)).isEmpty();
        assertThat(personas.buscarPorRut(rut)).isEmpty();
    }

    @Test
    @DisplayName("RN-039 y RN-047: desbloquear y enviar una nueva contraseña temporal")
    void desbloquearYNuevaTemporal() throws Exception {
        String login = loginNuevo();
        mvc.perform(alta(RutsDePrueba.nuevo(), login));
        long id = idDe(login);
        String primera = correo.ultimoPara(login).clave();
        jdbc.update("update acceso.usuario set bloqueado_hasta = now() + interval '10 minutes', intentos_fallidos = 2"
                + " where id = ?", id);

        mvc.perform(post("/usuarios/" + id + "/desbloquear").cookie(administrador).with(csrf()))
                .andExpect(redirectedUrl("/usuarios/" + id));
        mvc.perform(post("/usuarios/" + id + "/clave-temporal").cookie(administrador).with(csrf()))
                .andExpect(redirectedUrl("/usuarios/" + id));

        UsuarioEntidad usuario = usuarioRepositorio.findById(id).orElseThrow();
        assertThat(usuario.estaBloqueado(java.time.Instant.now())).isFalse();
        String segunda = correo.ultimoPara(login).clave();
        assertThat(segunda).isNotEqualTo(primera);
        assertThat(codificador.matches(segunda, usuario.getClaveHash())).isTrue();
        assertThat(auditoria.buscarPorEntidad("usuario", id)).extracting(EventoAuditoria::accion)
                .contains("DESBLOQUEAR", "NUEVA_CLAVE_TEMPORAL");
    }

    @Test
    @DisplayName("RN-032, D-P4-6: desactivar cierra las sesiones abiertas del usuario; reactivar lo habilita")
    void desactivarYReactivar() throws Exception {
        UsuarioEntidad usuario = usuarios.crear("Beneficios");
        Cookie sesionDelUsuario = UsuariosDePrueba.ingresar(mvc, usuario.getLogin(), UsuariosDePrueba.CLAVE);
        mvc.perform(get("/").cookie(sesionDelUsuario)).andExpect(status().isOk());

        mvc.perform(post("/usuarios/" + usuario.getId() + "/desactivar").cookie(administrador).with(csrf()))
                .andExpect(redirectedUrl("/usuarios/" + usuario.getId()));

        mvc.perform(get("/").cookie(sesionDelUsuario)).andExpect(redirectedUrl("/ingreso?expirada"));
        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", UsuariosDePrueba.CLAVE)
                .with(csrf())).andExpect(redirectedUrl("/ingreso"));

        mvc.perform(post("/usuarios/" + usuario.getId() + "/reactivar").cookie(administrador).with(csrf()));
        mvc.perform(post("/ingreso").param("usuario", usuario.getLogin()).param("clave", UsuariosDePrueba.CLAVE)
                .with(csrf())).andExpect(redirectedUrl("/"));
        assertThat(auditoria.buscarPorEntidad("usuario", usuario.getId())).extracting(EventoAuditoria::accion)
                .containsSubsequence("DESACTIVAR", "REACTIVAR");
    }

    @Test
    @DisplayName("RF-ACC-003: modificar datos y perfiles queda auditado con los valores anterior y nuevo")
    void modificar() throws Exception {
        Rut rut = RutsDePrueba.nuevo();
        String login = loginNuevo();
        mvc.perform(alta(rut, login));
        long id = idDe(login);

        mvc.perform(post("/usuarios/" + id).cookie(administrador).with(csrf()).param("nombres", "Persona")
                        .param("apellidoPaterno", "Cambiada").param("correoInstitucional", "nuevo@ejemplo.cl")
                        .param("cargo", "Jefa").param("perfiles", String.valueOf(perfil("Finanzas"))))
                .andExpect(redirectedUrl("/usuarios/" + id));

        EventoAuditoria cambio = auditoria.buscarPorEntidad("usuario", id).getLast();
        assertThat(cambio.accion()).isEqualTo("MODIFICAR");
        assertThat(cambio.antes()).containsEntry("perfiles", java.util.List.of("Beneficios"));
        assertThat(cambio.despues()).containsEntry("perfiles", java.util.List.of("Finanzas"))
                .containsEntry("nombre", "Persona Cambiada");
        assertThat(html(post("/usuarios/" + id).cookie(administrador).with(csrf()).param("nombres", "Persona")
                .param("correoInstitucional", "nuevo@ejemplo.cl"))).contains("Debe asignar al menos un perfil");
    }

    @Test
    @DisplayName("PT-03: lista con filtros por RUT, texto y estado; orden y página en el servidor")
    void lista() throws Exception {
        Rut rut = RutsDePrueba.nuevo();
        String login = loginNuevo();
        mvc.perform(alta(rut, login));

        assertThat(html(get("/usuarios").cookie(administrador).param("rut", rut.formateado())))
                .contains(login, rut.formateado()).contains("Mostrando 1 a 1 de 1");
        assertThat(html(get("/usuarios").cookie(administrador).param("texto", login).param("estado", "Por aprobar")))
                .contains(login);
        assertThat(html(get("/usuarios").cookie(administrador).param("texto", login).param("estado", "Inactivo")))
                .contains("No hay usuarios que cumplan los filtros");
        assertThat(html(get("/usuarios").cookie(administrador).param("orden", "rut").param("direccion", "desc")
                .param("pagina", "999").param("perfil", String.valueOf(perfil("Beneficios"))))).contains("Usuarios");
        assertThat(html(get("/usuarios").cookie(administrador).param("rut", "no-es-rut"))).contains("Mostrando 0 a 0 de 0");
    }

    @Test
    @DisplayName("PT-03: al salir del campo RUT valida el dígito y trae a la persona existente")
    void consultaPorRut() throws Exception {
        Rut rut = RutsDePrueba.nuevo();
        transaccion.executeWithoutResult(e -> personas.registrar(
                new DatosPersona(rut, "Conocida", "Inventada", null, "c@ejemplo.cl")));

        assertThat(html(get("/usuarios/persona").cookie(administrador).param("rut", rut.valor())))
                .contains("\"existe\":true", "\"nombres\":\"Conocida\"", rut.formateado());
        assertThat(html(get("/usuarios/persona").cookie(administrador).param("rut", "1-1")))
                .contains("\"valido\":false", "El RUT no es válido");
        assertThat(html(get("/usuarios/persona").cookie(administrador).param("rut", RutsDePrueba.nuevo().valor())))
                .contains("\"existe\":false");
    }

    @Test
    @DisplayName("P-01: la Jefatura de Bienestar ve los usuarios pero no los crea ni modifica")
    void jefaturaSoloVe() throws Exception {
        Cookie jefatura = ingresar("Jefatura de Bienestar");
        long id = usuarios.crear("Beneficios").getId();

        assertThat(html(get("/usuarios/" + id).cookie(jefatura))).contains("Puede ver este usuario, pero no modificarlo")
                .doesNotContain(">Desactivar<");
        assertThat(html(get("/usuarios").cookie(jefatura))).doesNotContain("Nuevo usuario");
        mvc.perform(get("/usuarios/nuevo").cookie(jefatura)).andExpect(status().isForbidden());
        mvc.perform(post("/usuarios/" + id + "/desactivar").cookie(jefatura).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/usuarios/persona").cookie(jefatura).param("rut", "1-9")).andExpect(status().isForbidden());
        mvc.perform(get("/usuarios/nuevo").cookie(administrador)).andExpect(status().isOk());
    }
}
