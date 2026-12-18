package cl.mineduc.bienestar.afiliado.internal;

import static cl.mineduc.bienestar.afiliado.internal.Adjunto.DESIGNACION_BENEFICIARIO;
import static cl.mineduc.bienestar.afiliado.internal.Adjunto.FORMULARIO_AFILIACION;
import static cl.mineduc.bienestar.afiliado.internal.Adjunto.LIQUIDACION_SUELDO;
import static cl.mineduc.bienestar.afiliado.internal.Adjunto.REX_CARGAS;
import static cl.mineduc.bienestar.afiliado.internal.FichasDePrueba.afiliacion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

/** Adjuntos de la solicitud de incorporación y su descarga (D-E2-P2-2, E2-P2.2). Archivos inventados. */
@PruebaIntegracion
class AdjuntosIT {

    @Autowired
    AdjuntosServicio adjuntos;

    @Autowired
    SolicitudesServicio solicitudes;

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private long id;

    @BeforeEach
    void preparar() {
        datos = new FichasDePrueba(jdbc);
        int anio = LocalDate.now(ValidadorFicha.ZONA).getYear();
        jdbc.update("insert into catalogo.proceso_anual (anio, abierto_en, creado_en) values (?, current_date, now()) "
                + "on conflict (anio) do nothing", anio);
        jdbc.update("insert into catalogo.folio_secuencia (proceso, anio) values (?, ?) on conflict do nothing",
                ProcesoFolio.SOLICITUD_INCORPORACION.name(), anio);
        como("Beneficios");
        id = solicitudes.crear(RutsDePrueba.nuevo(),
                datos.con(afiliacion(null, "CONTRATA", datos.institucion(), null, null)));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    private void como(String... perfiles) {
        UsuariosDePrueba.comenzarSesion(contexto, null, perfiles);
    }

    private static byte[] pdf(String texto) {
        return ("%PDF-1.7\n% " + texto + "\n%%EOF").getBytes(StandardCharsets.US_ASCII);
    }

    private int version() {
        return solicitudes.leer(id).version();
    }

    private void adjuntar(Adjunto clase, String texto) {
        adjuntos.adjuntar(id, version(), clase, texto + ".pdf", pdf(texto));
    }

    @Test
    @DisplayName("Adjunta un archivo de cada clase y lo devuelve tal cual")
    void adjuntarYDescargar() {
        assertThat(adjuntos.listar(id)).isEmpty();

        adjuntar(FORMULARIO_AFILIACION, "formulario");
        adjuntar(REX_CARGAS, "rex");

        assertThat(adjuntos.listar(id)).containsOnlyKeys(FORMULARIO_AFILIACION, REX_CARGAS);
        AdjuntosServicio.Descarga descarga = adjuntos.descargar(id, FORMULARIO_AFILIACION);
        assertThat(descarga.contenido()).isEqualTo(pdf("formulario"));
        assertThat(descarga.documento().nombre()).isEqualTo("formulario.pdf");
    }

    @Test
    @DisplayName("RN-032: volver a adjuntar reemplaza, y el archivo anterior se conserva con borrado lógico")
    void reemplazar() {
        adjuntar(LIQUIDACION_SUELDO, "noviembre");
        adjuntar(LIQUIDACION_SUELDO, "diciembre");

        assertThat(adjuntos.descargar(id, LIQUIDACION_SUELDO).contenido()).isEqualTo(pdf("diciembre"));
        assertThat(jdbc.queryForObject("select count(*) from documento.documento where entidad = ? and entidad_id = ?",
                Integer.class, Adjunto.ENTIDAD, id)).isEqualTo(2);
    }

    @Test
    @DisplayName("Quitar un adjunto lo deja fuera de la solicitud; quitar lo que no está no existe")
    void quitar() {
        adjuntar(REX_CARGAS, "rex");

        adjuntos.quitar(id, version(), REX_CARGAS);

        assertThat(adjuntos.listar(id)).isEmpty();
        assertThatThrownBy(() -> adjuntos.descargar(id, REX_CARGAS)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> adjuntos.quitar(id, version(), REX_CARGAS))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("D-P2-2: se rechaza un archivo que no es PDF, JPEG ni PNG, y no queda nada guardado")
    void tipoNoPermitido() {
        int antes = version();

        assertThatThrownBy(() -> adjuntos.adjuntar(id, antes, FORMULARIO_AFILIACION, "programa.pdf",
                "esto no es un pdf".getBytes(StandardCharsets.US_ASCII))).isInstanceOf(AfiliadoInvalidoException.class);

        assertThat(adjuntos.listar(id)).isEmpty();
        assertThat(version()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Sin archivo, o con uno vacío, se pide elegir uno")
    void sinArchivo() {
        assertThatThrownBy(() -> adjuntos.adjuntar(id, version(), FORMULARIO_AFILIACION, "x.pdf", new byte[0]))
                .hasMessage("Debe elegir un archivo");
        assertThatThrownBy(() -> adjuntos.adjuntar(id, version(), FORMULARIO_AFILIACION, "x.pdf", null))
                .hasMessage("Debe elegir un archivo");
    }

    @Test
    @DisplayName("El nombre original se recorta y nunca queda en blanco")
    void nombres() {
        assertThat(AdjuntosServicio.nombre(null)).isEqualTo("adjunto");
        assertThat(AdjuntosServicio.nombre("   ")).isEqualTo("adjunto");
        assertThat(AdjuntosServicio.nombre("a".repeat(250) + ".pdf")).hasSize(200).endsWith(".pdf");
    }

    @Test
    @DisplayName("En revisión, los adjuntos ya no se cambian; devuelta, sí")
    void soloEnPreparacion() {
        adjuntar(FORMULARIO_AFILIACION, "formulario");
        adjuntar(LIQUIDACION_SUELDO, "liquidacion");
        adjuntar(DESIGNACION_BENEFICIARIO, "designacion");
        solicitudes.enviar(id, version());

        assertThatThrownBy(() -> adjuntar(LIQUIDACION_SUELDO, "otra"))
                .hasMessage("Solo se pueden cambiar los adjuntos de una solicitud en preparación");
        assertThatThrownBy(() -> adjuntos.quitar(id, version(), LIQUIDACION_SUELDO))
                .hasMessage("Solo se pueden cambiar los adjuntos de una solicitud en preparación");

        como("Jefatura de Bienestar");
        solicitudes.devolver(id, version(), "La liquidación no se lee");
        como("Beneficios");
        adjuntar(LIQUIDACION_SUELDO, "otra");
        assertThat(adjuntos.descargar(id, LIQUIDACION_SUELDO).contenido()).isEqualTo(pdf("otra"));
    }

    @Test
    @DisplayName("Cambiar un adjunto sube la versión: no se envía ni se cambia sobre una versión anterior")
    void version_() {
        int leida = version();
        adjuntar(FORMULARIO_AFILIACION, "formulario");

        assertThat(version()).isEqualTo(leida + 1);
        assertThatThrownBy(() -> adjuntos.adjuntar(id, leida, REX_CARGAS, "rex.pdf", pdf("rex")))
                .hasMessage(SolicitudesServicio.CAMBIADA);
        assertThatThrownBy(() -> adjuntos.quitar(id, leida, FORMULARIO_AFILIACION))
                .hasMessage(SolicitudesServicio.CAMBIADA);
    }

    @Test
    @DisplayName("Quien solo consulta ve los adjuntos, pero no los cambia")
    void soloConsulta() {
        adjuntar(FORMULARIO_AFILIACION, "formulario");
        for (String perfil : new String[] {"Finanzas", "Jefe de Finanzas"}) {
            como(perfil);
            assertThat(adjuntos.listar(id)).as(perfil).containsOnlyKeys(FORMULARIO_AFILIACION);
            assertThatThrownBy(() -> adjuntar(REX_CARGAS, "rex")).as(perfil).isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> adjuntos.quitar(id, version(), FORMULARIO_AFILIACION)).as(perfil)
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    @DisplayName("S-5: la Coordinación regional no ve ni descarga adjuntos; sin sesión tampoco")
    void sinVisibilidad() {
        adjuntar(FORMULARIO_AFILIACION, "formulario");

        UsuariosDePrueba.comenzarSesion(contexto, datos.region("05"), "Coordinación regional");
        assertThatThrownBy(() -> adjuntos.listar(id)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> adjuntos.descargar(id, FORMULARIO_AFILIACION))
                .isInstanceOf(NoSuchElementException.class);

        SecurityContextHolder.clearContext();
        assertThatThrownBy(() -> adjuntos.descargar(id, FORMULARIO_AFILIACION))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("Descarga por HTTP: como archivo adjunto para quien puede verla; 404 o 403 para el resto")
    void descargaHttp() throws Exception {
        adjuntar(FORMULARIO_AFILIACION, "formulario");
        // Sin esto, MockMvc usaría la sesión de la prueba en vez de la de cada cookie
        SecurityContextHolder.clearContext();
        String ruta = "/afiliados/solicitudes/" + id + "/adjuntos/";
        Cookie beneficios = UsuariosDePrueba.ingresarComo(contexto, mvc, "Beneficios");

        mvc.perform(get(ruta + "FORMULARIO_AFILIACION").cookie(beneficios)).andExpect(status().isOk())
                .andExpect(content().bytes(pdf("formulario")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        mvc.perform(get(ruta + "LIQUIDACION_SUELDO").cookie(beneficios)).andExpect(status().isNotFound());
        mvc.perform(get(ruta + "CUALQUIERA").cookie(beneficios)).andExpect(status().isNotFound());

        String login = UsuariosDePrueba.crearLogin(contexto, "Coordinación regional");
        jdbc.update("update acceso.usuario set region_id = ? where login = ?", datos.region("05"), login);
        Cookie coordinacion = UsuariosDePrueba.ingresar(mvc, login, UsuariosDePrueba.CLAVE);
        mvc.perform(get(ruta + "FORMULARIO_AFILIACION").cookie(coordinacion)).andExpect(status().isNotFound());

        // Un perfil sin ningún permiso sobre afiliados
        jdbc.update("insert into acceso.perfil (nombre, descripcion) values (?, 'Perfil de prueba sin permisos') "
                + "on conflict do nothing", "Sin permisos de prueba");
        Cookie sinPermiso = UsuariosDePrueba.ingresarComo(contexto, mvc, "Sin permisos de prueba");
        mvc.perform(get(ruta + "FORMULARIO_AFILIACION").cookie(sinPermiso)).andExpect(status().isForbidden());
    }
}
