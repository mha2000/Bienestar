package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import cl.mineduc.bienestar.persona.internal.AvisosCapturados;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Pantalla «Cuenta bancaria» del afiliado (RF-AFI-006; RN-040, RN-046, RN-055; E2-P4.3). Datos inventados. */
@PruebaIntegracion
class CuentasPantallasIT {

    private static final String NUMERO = "123456789012";

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AfiliadosServicio afiliados;

    @Autowired
    AvisosCapturados avisos;

    private Cookie jefatura;
    private long id;
    private long banco;
    private String ruta;
    private String correo;

    @BeforeEach
    void preparar() throws Exception {
        FichasDePrueba datos = new FichasDePrueba(jdbc);
        UsuariosDePrueba.comenzarSesion(contexto, null, "Jefatura de Bienestar");
        id = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        SecurityContextHolder.clearContext();
        jefatura = UsuariosDePrueba.ingresarComo(contexto, mvc, "Jefatura de Bienestar");
        banco = jdbc.queryForObject("select id from catalogo.banco where codigo = '012'", Long.class);
        ruta = "/afiliados/" + id + "/cuenta";
        correo = "primero." + id + "@ejemplo.cl";
        jdbc.update("update persona.persona set primer_correo = ? where id = (select persona_id from afiliado.afiliado "
                + "where id = ?)", correo, id);
    }

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, perfil);
    }

    private String html(Cookie sesion, String direccion) throws Exception {
        return cuerpo(mvc.perform(get(direccion).cookie(sesion)).andExpect(status().isOk()));
    }

    private static String cuerpo(ResultActions resultado) throws Exception {
        return resultado.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private ResultActions enviar(Cookie sesion, String direccion, Map<String, String> campos) throws Exception {
        MockHttpServletRequestBuilder peticion = post(direccion).cookie(sesion).with(csrf());
        campos.forEach(peticion::param);
        return mvc.perform(peticion);
    }

    private ResultActions registrar(Cookie sesion, String numero) throws Exception {
        return enviar(sesion, ruta, Map.of("banco_id", String.valueOf(banco), "tipo", "CORRIENTE", "numero", numero));
    }

    private long cuenta() {
        return jdbc.queryForObject("select id from afiliado.cuenta_bancaria where afiliado_id = ? order by id desc limit 1",
                Long.class, id);
    }

    private int version(long cuenta) {
        return jdbc.queryForObject("select version from afiliado.cuenta_bancaria where id = ?", Integer.class, cuenta);
    }

    @Test
    @DisplayName("La ficha ofrece «Cuenta bancaria»; la pantalla pide banco, tipo y número")
    void abrir() throws Exception {
        assertThat(html(jefatura, "/afiliados/" + id)).contains("Cuenta bancaria");

        assertThat(html(jefatura, ruta)).contains("Todavía no hay cuentas registradas", "Registrar una cuenta nueva",
                "Banco del Estado de Chile", "Cuenta RUT", "Número de cuenta");
    }

    @Test
    @DisplayName("S-2, S-5, S-6: Finanzas registra la cuenta; queda pendiente, se avisa a la persona sin el número y a la Jefatura se le muestra enmascarada")
    void registrarYAvisar() throws Exception {
        Cookie finanzas = ingresar("Finanzas");

        registrar(finanzas, "").andExpect(status().isOk());
        assertThat(cuerpo(registrar(finanzas, "12345"))).contains("El número de cuenta debe tener de 6 a 20 dígitos")
                .doesNotContain("12345\"");

        registrar(finanzas, NUMERO).andExpect(flash().attributeExists("mensaje"));

        assertThat(html(finanzas, ruta)).contains("Pendiente de aprobación", NUMERO)
                .contains("No se puede registrar otra");
        assertThat(html(jefatura, ruta)).contains("••••••••9012").doesNotContain(NUMERO);
        assertThat(avisos.para(correo)).hasSize(1);
        assertThat(avisos.para(correo).get(0).datosModificados().toString()).doesNotContain(NUMERO)
                .contains("cuenta bancaria");
    }

    @Test
    @DisplayName("RN-046: solo el Jefe de Finanzas aprueba; la cuenta queda en uso y se avisa otra vez")
    void aprobar() throws Exception {
        registrar(ingresar("Finanzas"), NUMERO);
        long cuenta = cuenta();
        String direccion = ruta + "/" + cuenta + "/aprobar";
        Map<String, String> campos = Map.of("version", String.valueOf(version(cuenta)));

        enviar(ingresar("Beneficios"), direccion, campos).andExpect(status().isForbidden());
        enviar(ingresar("Finanzas"), direccion, campos).andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("select estado from afiliado.cuenta_bancaria where id = ?", String.class, cuenta))
                .isEqualTo("PENDIENTE");

        Cookie jefe = ingresar("Jefe de Finanzas");
        assertThat(html(jefe, ruta)).contains("Aprobar", "Rechazar", NUMERO);
        enviar(jefe, direccion, campos).andExpect(flash().attribute("mensaje",
                "Cuenta aprobada: queda en uso para los pagos"));

        assertThat(html(jefe, ruta)).contains("Aprobada, en uso");
        assertThat(avisos.para(correo)).hasSize(2);
    }

    @Test
    @DisplayName("El Jefe de Finanzas rechaza con motivo; sin motivo, no")
    void rechazar() throws Exception {
        registrar(ingresar("Finanzas"), NUMERO);
        long cuenta = cuenta();
        Cookie jefe = ingresar("Jefe de Finanzas");
        String direccion = ruta + "/" + cuenta + "/rechazar";

        assertThat(cuerpo(enviar(jefe, direccion, Map.of("version", String.valueOf(version(cuenta)), "motivo", " "))
                .andExpect(status().isOk()))).contains("Debe ingresar el motivo");
        enviar(jefe, direccion, Map.of("version", String.valueOf(version(cuenta)), "motivo", "No coincide"))
                .andExpect(flash().attribute("mensaje", "Cuenta rechazada"));

        assertThat(html(jefe, ruta)).contains("Rechazada", "No coincide");
        assertThat(html(ingresar("Finanzas"), ruta)).contains("Registrar una cuenta nueva");
    }

    @Test
    @DisplayName("Una cuenta de otro afiliado en la dirección da 404, y sin permiso de ver no se entra")
    void ajena() throws Exception {
        FichasDePrueba datos = new FichasDePrueba(jdbc);
        UsuariosDePrueba.comenzarSesion(contexto, null, "Jefatura de Bienestar");
        long otro = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        SecurityContextHolder.clearContext();
        registrar(ingresar("Finanzas"), NUMERO);
        long cuenta = cuenta();

        enviar(ingresar("Jefe de Finanzas"), "/afiliados/" + otro + "/cuenta/" + cuenta + "/aprobar",
                Map.of("version", "0")).andExpect(status().isNotFound());
        enviar(ingresar("Jefe de Finanzas"), "/afiliados/" + otro + "/cuenta/" + cuenta + "/rechazar",
                Map.of("version", "0", "motivo", "x")).andExpect(status().isNotFound());
        mvc.perform(get(ruta)).andExpect(status().is3xxRedirection());
    }
}
