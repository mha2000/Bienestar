package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** PT-07 Ficha de afiliado (RF-AFI-002; P-04; E2-P1.4). Solo RUT y nombres inventados. */
@PruebaIntegracion
class FichaPantallasIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    Personas personas;

    private FichasDePrueba datos;
    private long unidad;
    private Cookie jefatura;

    @BeforeEach
    void preparar() throws Exception {
        datos = new FichasDePrueba(jdbc);
        unidad = datos.unidad("05101");
        jefatura = ingresar("Jefatura de Bienestar");
    }

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, perfil);
    }

    private Cookie ingresarCoordinacion(String codigoRegion) throws Exception {
        String login = UsuariosDePrueba.crearLogin(contexto, "Coordinación regional");
        jdbc.update("update acceso.usuario set region_id = ? where login = ?", datos.region(codigoRegion), login);
        return UsuariosDePrueba.ingresar(mvc, login, UsuariosDePrueba.CLAVE);
    }

    private String html(Cookie sesion, String ruta) throws Exception {
        return cuerpo(mvc.perform(get(ruta).cookie(sesion)).andExpect(status().isOk()));
    }

    private static String cuerpo(ResultActions resultado) throws Exception {
        return resultado.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private Map<String, String> formulario() {
        Map<String, String> campos = new HashMap<>();
        campos.put("nombres", "Ana");
        campos.put("apellido_paterno", "Pérez");
        campos.put("apellido_materno", "Inventada");
        campos.put("fecha_nacimiento", "1980-03-12");
        campos.put("sexo", "F");
        campos.put("situacion_laboral", "ACTIVO");
        campos.put("calidad_juridica", "CONTRATA");
        campos.put("institucion_id", String.valueOf(datos.institucion()));
        campos.put("unidad_id", String.valueOf(unidad));
        campos.put("fecha_afiliacion", "2015-04-01");
        return campos;
    }

    private ResultActions enviar(Cookie sesion, String ruta, Map<String, String> campos) throws Exception {
        MockHttpServletRequestBuilder solicitud = post(ruta).cookie(sesion).with(csrf());
        campos.forEach(solicitud::param);
        return mvc.perform(solicitud);
    }

    /** Registra un afiliado desde la pantalla y devuelve la dirección de su ficha. */
    private String registrar(Map<String, String> campos) throws Exception {
        campos.put("rut", RutsDePrueba.nuevo().valor());
        return enviar(jefatura, "/afiliados", campos).andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Afiliado registrado"))
                .andReturn().getResponse().getRedirectedUrl();
    }

    @Test
    @DisplayName("RF-ACC-001: Afiliados está en el menú de quien tiene V en AFI")
    void menu() throws Exception {
        assertThat(html(jefatura, "/")).contains("href=\"/afiliados\"");
        assertThat(html(ingresar("Jefe de Finanzas"), "/")).contains("href=\"/afiliados\"");
    }

    @Test
    @DisplayName("D-E2-P1-1: solo la Jefatura ve el botón y puede registrar afiliados existentes")
    void soloLaJefaturaRegistra() throws Exception {
        assertThat(html(jefatura, "/afiliados")).contains("Registrar afiliado existente");
        assertThat(html(jefatura, "/afiliados/nuevo")).contains("Escriba su RUT");

        for (String perfil : new String[] {"Beneficios", "Administrador", "Finanzas", "Jefe de Finanzas"}) {
            Cookie sesion = ingresar(perfil);
            assertThat(html(sesion, "/afiliados")).as(perfil).doesNotContain("Registrar afiliado existente");
            mvc.perform(get("/afiliados/nuevo").cookie(sesion)).andExpect(status().isForbidden());
            enviar(sesion, "/afiliados/nuevo", Map.of("rut", "11111111-1")).andExpect(status().isForbidden());
            enviar(sesion, "/afiliados", formulario()).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("D-E2-P1-1: con un perfil que crea y otro que aprueba, tampoco")
    void dosPerfilesNoRegistran() throws Exception {
        String login = UsuariosDePrueba.crearLogin(contexto, "Beneficios");
        jdbc.update("insert into acceso.usuario_perfil (usuario_id, perfil_id) select u.id, p.id "
                + "from acceso.usuario u, acceso.perfil p where u.login = ? and p.nombre = 'Jefe de Finanzas'", login);
        Cookie sesion = UsuariosDePrueba.ingresar(mvc, login, UsuariosDePrueba.CLAVE);

        assertThat(html(sesion, "/afiliados")).doesNotContain("Registrar afiliado existente");
        mvc.perform(get("/afiliados/nuevo").cookie(sesion)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RF-AFI-002: el paso del RUT valida el dígito y parte con los datos de la persona si ya existe")
    void pasoDelRut() throws Exception {
        assertThat(cuerpo(enviar(jefatura, "/afiliados/nuevo", Map.of("rut", "123")).andExpect(status().isOk())))
                .contains("El RUT no es válido", "value=\"123\"");

        Rut nuevo = RutsDePrueba.nuevo();
        assertThat(cuerpo(enviar(jefatura, "/afiliados/nuevo", Map.of("rut", nuevo.valor())).andExpect(status().isOk())))
                .contains("Registrar afiliado", nuevo.formateado(), "name=\"rut\" value=\"" + nuevo.valor() + "\"");

        Rut existente = RutsDePrueba.nuevo();
        personas.registrar(new DatosPersona(existente, "Usuaria", "Previa", null, "previa@ejemplo.cl"));
        assertThat(cuerpo(enviar(jefatura, "/afiliados/nuevo", Map.of("rut", existente.valor()))))
                .contains("value=\"Usuaria\"", "value=\"Previa\"", "value=\"previa@ejemplo.cl\"");
    }

    @Test
    @DisplayName("RF-AFI-002: registra desde la pantalla y la ficha muestra lo guardado en cada pestaña")
    void registrarYVer() throws Exception {
        Map<String, String> campos = formulario();
        campos.put("estado_civil", "CASADO");
        campos.put("correo_personal", "ana@ejemplo.cl");
        campos.put("particular_calle", "Calle Inventada 123");
        campos.put("particular_comuna", String.valueOf(datos.comuna("05101")));
        campos.put("contacto_0_nombre", "Contacto Uno");
        campos.put("contacto_0_telefono", "900000001");
        campos.put("contacto_1_nombre", "");
        campos.put("contacto_1_correo", "");
        campos.put("contacto_1_telefono", "");
        campos.put("escalafon", "PROFESIONAL");
        campos.put("grado", "12");
        campos.put("asignacion_profesional", "true");

        String ficha = html(jefatura, registrar(campos));

        assertThat(ficha).contains("Ana Pérez Inventada", "Vigente", "Habilitado", "value=\"1980-03-12\"",
                        "value=\"ana@ejemplo.cl\"", "value=\"Calle Inventada 123\"", "value=\"Contacto Uno\"",
                        "value=\"12\"", "value=\"2015-04-01\"", "Guardar")
                .contains("<option value=\"CASADO\" selected=\"selected\">Casado</option>",
                        "<option value=\"PROFESIONAL\" selected=\"selected\">Profesional</option>",
                        "<option value=\"true\" selected=\"selected\">Sí</option>",
                        "<option value=\"" + unidad + "\" selected=\"selected\">")
                .doesNotContain("Puede ver esta ficha, pero no modificarla", "no tiene una unidad con comuna");
    }

    @Test
    @DisplayName("S-1, S-6: un error se muestra junto a su campo, abre su pestaña y conserva lo escrito")
    void errores() throws Exception {
        Map<String, String> campos = formulario();
        campos.put("rut", RutsDePrueba.nuevo().valor());
        campos.remove("calidad_juridica");

        String html = cuerpo(enviar(jefatura, "/afiliados", campos).andExpect(status().isOk()));

        assertThat(html).contains("Debe elegir la calidad jurídica", "value=\"Pérez\"", "is-invalid")
                .containsPattern("value=\"laboral\"\\s+checked=\"checked\"")
                .doesNotContain("name=\"indicador_titulo\"", "name=\"serbima\"");

        campos.put("calidad_juridica", "PLANTA");
        campos.put("institucion_salud_id", "no-es-un-numero");
        assertThat(cuerpo(enviar(jefatura, "/afiliados", campos))).contains("Debe elegir Fonasa o la Isapre")
                .containsPattern("value=\"prevision\"\\s+checked=\"checked\"");

        campos.remove("institucion_salud_id");
        campos.put("fecha_afiliacion", "no-es-fecha");
        assertThat(cuerpo(enviar(jefatura, "/afiliados", campos))).contains("La fecha no es válida");

        campos.put("fecha_afiliacion", "2015-04-01");
        campos.put("grado", "doce");
        assertThat(cuerpo(enviar(jefatura, "/afiliados", campos))).contains("El grado debe estar entre 1 y 99");

        campos.remove("grado");
        campos.put("correo_personal", "sin-arroba");
        assertThat(cuerpo(enviar(jefatura, "/afiliados", campos))).contains("El correo personal no es válido")
                .containsPattern("value=\"personal\"\\s+checked=\"checked\"");

        campos.put("rut", "123");
        assertThat(cuerpo(enviar(jefatura, "/afiliados", campos))).contains("El RUT no es válido");
    }

    @Test
    @DisplayName("RF-AFI-002: registrar dos veces el mismo RUT avisa que ya es afiliada vigente")
    void yaVigente() throws Exception {
        Map<String, String> campos = formulario();
        registrar(campos);

        assertThat(cuerpo(enviar(jefatura, "/afiliados/nuevo", Map.of("rut", campos.get("rut")))))
                .contains("Esta persona ya es afiliada vigente");
    }

    @Test
    @DisplayName("RF-AFI-002: Beneficios modifica la ficha; una versión antigua no pisa el cambio")
    void modificar() throws Exception {
        String ruta = registrar(formulario());
        Cookie beneficios = ingresar("Beneficios");
        assertThat(html(beneficios, ruta)).contains("name=\"version\" value=\"0\"", "Guardar")
                .doesNotContain("Anular este registro");

        Map<String, String> cambio = formulario();
        cambio.put("version", "0");
        cambio.put("laboral_telefono", "224000000");
        cambio.put("situacion_laboral", "JUBILADO");
        enviar(beneficios, ruta, cambio).andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Ficha guardada"));
        assertThat(html(beneficios, ruta)).contains("value=\"224000000\"", "name=\"version\" value=\"1\"",
                "<option value=\"JUBILADO\" selected=\"selected\">Jubilado</option>");

        cambio.put("laboral_telefono", "224999999");
        assertThat(cuerpo(enviar(beneficios, ruta, cambio).andExpect(status().isOk())))
                .contains("Otra persona modificó esta ficha. Vuelva a abrirla antes de guardar");
        assertThat(html(beneficios, ruta)).contains("value=\"224000000\"");

        cambio.put("version", "1");
        cambio.put("correo_personal", "sin-arroba");
        assertThat(cuerpo(enviar(beneficios, ruta, cambio))).contains("El correo personal no es válido");
    }

    @Test
    @DisplayName("P-04: Finanzas y el Jefe de Finanzas ven la ficha en solo lectura y no pueden guardarla")
    void soloLectura() throws Exception {
        String ruta = registrar(formulario());
        for (String perfil : new String[] {"Finanzas", "Jefe de Finanzas"}) {
            Cookie sesion = ingresar(perfil);
            assertThat(html(sesion, ruta)).as(perfil).contains("Puede ver esta ficha, pero no modificarla",
                    "disabled=\"disabled\"").doesNotContain(" Guardar</", "Anular este registro");
            enviar(sesion, ruta, Map.of("version", "0")).andExpect(status().isForbidden());
            enviar(sesion, ruta + "/anular", Map.of("motivo", "Motivo")).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("D-E2-P1-2, RN-028: la Coordinación regional ve la ficha completa de su región; la de otra no existe")
    void coordinacion() throws Exception {
        Map<String, String> campos = formulario();
        campos.put("particular_calle", "Calle Particular 9");
        String ruta = registrar(campos);

        assertThat(html(ingresarCoordinacion("05"), ruta)).contains("Puede ver esta ficha, pero no modificarla",
                "value=\"Calle Particular 9\"", "value=\"1980-03-12\"");
        Cookie otra = ingresarCoordinacion("13");
        mvc.perform(get(ruta).cookie(otra)).andExpect(status().isNotFound());
        mvc.perform(get("/afiliados/999999999").cookie(otra)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("D-E2-3: sin unidad, la ficha avisa que ninguna Coordinación regional la verá")
    void avisoSinRegion() throws Exception {
        Map<String, String> campos = formulario();
        campos.remove("unidad_id");

        assertThat(html(jefatura, registrar(campos))).contains("no tiene una unidad con comuna");
    }

    @Test
    @DisplayName("D-P6-3: la ficha sigue mostrando la unidad que se desactivó después, marcada como inactiva")
    void unidadInactiva() throws Exception {
        String ruta = registrar(formulario());
        jdbc.update("update catalogo.unidad set activo = false where id = ?", unidad);

        assertThat(html(jefatura, ruta)).contains("(inactivo)</option>");
    }

    @Test
    @DisplayName("S-2: el Administrador anula con motivo y la ficha deja de existir")
    void anular() throws Exception {
        String ruta = registrar(formulario());
        Cookie administrador = ingresar("Administrador");
        assertThat(html(administrador, ruta)).contains("Anular este registro", "data-confirmar");

        enviar(administrador, ruta + "/anular", Map.of("motivo", " ")).andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "Debe ingresar el motivo de la anulación"));
        enviar(administrador, ruta + "/anular", Map.of("motivo", "Registro duplicado"))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("mensaje", "Registro anulado"));

        mvc.perform(get(ruta).cookie(administrador)).andExpect(status().isNotFound());
        enviar(jefatura, ruta + "/anular", Map.of("motivo", "Motivo")).andExpect(status().isForbidden());
    }
}
