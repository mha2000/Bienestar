package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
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
class PerfilesIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    PerfilRepositorio perfiles;

    @Autowired
    UsuarioRepositorio usuarioRepositorio;

    @Autowired
    PasswordEncoder codificador;

    @Autowired
    TransactionTemplate transaccion;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    Auditoria auditoria;

    UsuariosDePrueba usuarios;

    @BeforeEach
    void preparar() {
        usuarios = new UsuariosDePrueba(usuarioRepositorio, perfiles, codificador, transaccion, jdbc);
    }

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresar(mvc, usuarios.crear(perfil).getLogin(), UsuariosDePrueba.CLAVE);
    }

    private static String nombreNuevo() {
        return "Perfil inventado " + ThreadLocalRandom.current().nextInt(100_000, 999_999);
    }

    private Map<String, String> permisosDe(String nombre) {
        return transaccion.execute(estado -> perfiles.findByNombre(nombre).orElseThrow().getPermisos().stream()
                .collect(Collectors.toMap(PermisoModulo::moduloCodigo, p -> p.letras() + ":" + p.alcance())));
    }

    @Test
    @DisplayName("RF-ACC-004: el Administrador ve la lista y crea un perfil con permisos por módulo, auditado")
    void crearPerfil() throws Exception {
        Cookie sesion = ingresar("Administrador");
        String nombre = nombreNuevo();

        String lista = mvc.perform(get("/perfiles").cookie(sesion)).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString();
        assertThat(lista).contains("Jefatura de Bienestar", "Nuevo perfil");
        mvc.perform(get("/perfiles/nuevo").cookie(sesion)).andExpect(status().isOk());

        mvc.perform(post("/perfiles").cookie(sesion).with(csrf()).param("nombre", nombre)
                        .param("descripcion", "Perfil de prueba").param("permiso_AFI", "V", "C")
                        .param("alcance_AFI", "R").param("permiso_REP", "V"))
                .andExpect(redirectedUrlPattern("/perfiles/*"));

        assertThat(permisosDe(nombre)).containsOnly(Map.entry("AFI", "VC:R"), Map.entry("REP", "V:T"));
        long id = perfiles.findByNombre(nombre).orElseThrow().getId();
        assertThat(auditoria.buscarPorEntidad("perfil", id)).singleElement()
                .satisfies(e -> assertThat(e.accion()).isEqualTo("CREAR"));
        String ficha = mvc.perform(get("/perfiles/" + id).cookie(sesion)).andReturn().getResponse()
                .getContentAsString();
        assertThat(ficha).contains("value=\"" + nombre + "\"", "Guardar")
                .containsPattern("name=\"permiso_AFI\"\\s+value=\"C\"\\s+aria-label=\"[^\"]*\"\\s+checked")
                .containsPattern("name=\"alcance_AFI\"[\\s\\S]{0,300}value=\"R\" selected")
                .doesNotContainPattern("name=\"permiso_AFI\"\\s+value=\"M\"\\s+aria-label=\"[^\"]*\"\\s+checked");
    }

    @Test
    @DisplayName("RF-ACC-004: modificar permisos audita los valores anterior y nuevo")
    void modificarPerfil() throws Exception {
        Cookie sesion = ingresar("Administrador");
        String nombre = nombreNuevo();
        mvc.perform(post("/perfiles").cookie(sesion).with(csrf()).param("nombre", nombre).param("permiso_CAT", "V"));
        long id = perfiles.findByNombre(nombre).orElseThrow().getId();

        mvc.perform(post("/perfiles/" + id).cookie(sesion).with(csrf()).param("nombre", nombre)
                        .param("permiso_CAT", "V", "M").param("permiso_BEN", "V"))
                .andExpect(redirectedUrlPattern("/perfiles/*"));

        assertThat(permisosDe(nombre)).containsOnly(Map.entry("CAT", "VM:T"), Map.entry("BEN", "V:T"));
        EventoAuditoria cambio = auditoria.buscarPorEntidad("perfil", id).getLast();
        assertThat(cambio.accion()).isEqualTo("MODIFICAR");
        assertThat(cambio.antes().get("permisos")).isEqualTo(Map.of("CAT", "V:T"));
        assertThat(cambio.despues().get("permisos")).isEqualTo(Map.of("BEN", "V:T", "CAT", "VM:T"));
    }

    @Test
    @DisplayName("RF-ACC-004: nombre obligatorio y único; los errores se muestran junto al campo")
    void validaciones() throws Exception {
        Cookie sesion = ingresar("Administrador");

        assertThat(enviar(post("/perfiles").param("nombre", " "), sesion)).contains("Debe ingresar el nombre del perfil");
        assertThat(enviar(post("/perfiles").param("nombre", "Finanzas"), sesion)).contains("Ya existe un perfil con ese nombre");
        assertThat(enviar(post("/perfiles").param("nombre", nombreNuevo()).param("descripcion", "x".repeat(201)), sesion))
                .contains("La descripción admite hasta 200 caracteres");
    }

    @Test
    @DisplayName("C-04: el perfil Administrador no se renombra ni pierde Ver y Modificar en ACC")
    void protegeAdministrador() throws Exception {
        Cookie sesion = ingresar("Administrador");
        long id = perfiles.findByNombre("Administrador").orElseThrow().getId();

        assertThat(enviar(post("/perfiles/" + id).param("nombre", "Otro nombre").param("permiso_ACC", "V", "M"), sesion))
                .contains("El perfil Administrador no se puede renombrar");
        assertThat(enviar(post("/perfiles/" + id).param("nombre", "Administrador").param("permiso_ACC", "V"), sesion))
                .contains("El perfil Administrador debe conservar Ver y Modificar en Accesos (ACC)");
        assertThat(permisosDe("Administrador").get("ACC")).isEqualTo("VCMN:T");
    }

    @Test
    @DisplayName("C-09: al perfil Finanzas no se le puede dar Anular (RN-057)")
    void finanzasSinAnular() throws Exception {
        Cookie sesion = ingresar("Administrador");
        long id = perfiles.findByNombre("Finanzas").orElseThrow().getId();

        assertThat(enviar(post("/perfiles/" + id).param("nombre", "Finanzas").param("permiso_PAG", "V", "N"), sesion))
                .contains("El perfil Finanzas no puede anular registros (RN-057)");
        assertThat(permisosDe("Finanzas").get("PAG")).isEqualTo("VCM:T");
    }

    @Test
    @DisplayName("P-01: la Jefatura de Bienestar ve los perfiles pero no los crea ni modifica")
    void jefaturaSoloVe() throws Exception {
        Cookie sesion = ingresar("Jefatura de Bienestar");
        long id = perfiles.findByNombre("Beneficios").orElseThrow().getId();

        String ficha = mvc.perform(get("/perfiles/" + id).cookie(sesion)).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString();
        assertThat(ficha).contains("Puede ver este perfil, pero no modificarlo").doesNotContain(">Guardar<");
        assertThat(mvc.perform(get("/perfiles").cookie(sesion)).andReturn().getResponse().getContentAsString())
                .doesNotContain("Nuevo perfil");
        mvc.perform(get("/perfiles/nuevo").cookie(sesion)).andExpect(status().isForbidden());
        mvc.perform(post("/perfiles/" + id).cookie(sesion).with(csrf()).param("nombre", "Beneficios"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/perfiles").cookie(sesion).with(csrf()).param("nombre", nombreNuevo()))
                .andExpect(status().isForbidden());
    }

    private String enviar(MockHttpServletRequestBuilder solicitud, Cookie sesion) throws Exception {
        MvcResult resultado = mvc.perform(solicitud.cookie(sesion).with(csrf())).andExpect(status().isOk()).andReturn();
        return resultado.getResponse().getContentAsString();
    }
}
