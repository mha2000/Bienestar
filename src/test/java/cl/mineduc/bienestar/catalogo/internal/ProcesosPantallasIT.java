package cl.mineduc.bienestar.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.servlet.MockMvc;

/** PT-05, Procesos anuales (RF-CAT-004, RN-011; P-02 y S-4). Usa los años 2070 en adelante. */
@PruebaIntegracion
class ProcesosPantallasIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    private Cookie ingresar(String perfil) throws Exception {
        return UsuariosDePrueba.ingresarComo(contexto, mvc, perfil);
    }

    private String html(Cookie sesion, String ruta) throws Exception {
        return mvc.perform(get(ruta).cookie(sesion)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("RF-CAT-004, S-4: el Administrador abre y cierra un año desde la pantalla, con confirmación")
    void administradorAbreYCierra() throws Exception {
        Cookie administrador = ingresar("Administrador");
        assertThat(html(administrador, "/catalogos")).contains("href=\"/catalogos/procesos\"", "Procesos anuales");
        assertThat(html(administrador, "/catalogos/procesos")).contains("Abrir año",
                "los folios de todos los procesos partirán en 1");

        mvc.perform(post("/catalogos/procesos/abrir").cookie(administrador).with(csrf()).param("anio", "2070"))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("mensaje", "Proceso 2070 abierto"));
        assertThat(html(administrador, "/catalogos/procesos?anio=2070")).contains("Folios 2070",
                "Solicitudes de beneficio", "Postulaciones", "Cerrar el proceso 2070");
        mvc.perform(post("/catalogos/procesos/abrir").cookie(administrador).with(csrf()).param("anio", "2070"))
                .andExpect(flash().attribute("error", "El proceso anual 2070 ya está abierto"));
        mvc.perform(post("/catalogos/procesos/abrir").cookie(administrador).with(csrf()).param("anio", "dos mil"))
                .andExpect(flash().attribute("error", "Ingrese un año entre 2000 y 2100"));
        mvc.perform(post("/catalogos/procesos/abrir").cookie(administrador).with(csrf()))
                .andExpect(flash().attribute("error", "Debe ingresar el año"));

        mvc.perform(post("/catalogos/procesos/2070/cerrar").cookie(administrador).with(csrf()))
                .andExpect(flash().attribute("mensaje", "Proceso 2070 cerrado"));
        mvc.perform(post("/catalogos/procesos/2070/cerrar").cookie(administrador).with(csrf()))
                .andExpect(flash().attribute("error", "El proceso anual 2070 no está abierto"));
        assertThat(html(administrador, "/catalogos/procesos?anio=2070")).contains("Cerrado")
                .doesNotContain("Cerrar el proceso 2070");
    }

    @Test
    @DisplayName("P-02: la Jefatura y Beneficios consultan sin abrir ni cerrar; el Jefe de Finanzas no entra")
    void permisos() throws Exception {
        Cookie jefatura = ingresar("Jefatura de Bienestar");
        assertThat(html(jefatura, "/catalogos/procesos")).contains("Procesos anuales").doesNotContain("Abrir año");
        mvc.perform(post("/catalogos/procesos/abrir").cookie(jefatura).with(csrf()).param("anio", "2071"))
                .andExpect(status().isForbidden());

        Cookie beneficios = ingresar("Beneficios");
        html(beneficios, "/catalogos/procesos");
        mvc.perform(post("/catalogos/procesos/2071/cerrar").cookie(beneficios).with(csrf()))
                .andExpect(status().isForbidden());

        Cookie jefeFinanzas = ingresar("Jefe de Finanzas");
        mvc.perform(get("/catalogos/procesos").cookie(jefeFinanzas)).andExpect(status().isForbidden());
    }
}
