package cl.mineduc.bienestar.afiliado.internal;

import static cl.mineduc.bienestar.afiliado.internal.FichasDePrueba.afiliacion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.afiliado.internal.BusquedaAfiliados.Fila;
import cl.mineduc.bienestar.afiliado.internal.BusquedaAfiliados.Filtro;
import cl.mineduc.bienestar.afiliado.internal.BusquedaAfiliados.Pagina;
import cl.mineduc.bienestar.persona.Antecedentes;
import cl.mineduc.bienestar.persona.DatosPersona;
import cl.mineduc.bienestar.persona.Personas;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Búsqueda y exportación de afiliados (RF-AFI-005, RN-028, RN-030; E2-P1.5). Cada prueba usa un apellido materno propio
 * y filtra por él, porque la base es compartida.
 */
@PruebaIntegracion
class BusquedaAfiliadosIT {

    @Autowired
    BusquedaAfiliados busqueda;

    @Autowired
    AfiliadosServicio servicio;

    @Autowired
    Personas personas;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private String marca;
    private long valparaiso;
    private long santiago;
    private long ana;
    private long jose;
    private long sinUnidad;
    private Rut rutAna;

    @BeforeEach
    void preparar() {
        como("Jefatura de Bienestar");
        datos = new FichasDePrueba(jdbc);
        // Solo letras, para que no se confunda con un RUT ni con otra prueba
        marca = "Q" + UUID.randomUUID().toString().replaceAll("[^a-f]", "") + "z";
        valparaiso = datos.unidad("05101");
        santiago = datos.unidad("13101");
        rutAna = RutsDePrueba.nuevo();
        ana = registrar(rutAna, "Ana María", "Núñez", "ACTIVO", valparaiso);
        jose = registrar(RutsDePrueba.nuevo(), "José", "Álvarez", "ACTIVO", santiago);
        sinUnidad = registrar(RutsDePrueba.nuevo(), "Luis", "Soto", "JUBILADO", null);
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    private void como(String perfil) {
        UsuariosDePrueba.comenzarSesion(contexto, null, perfil);
    }

    private void comoCoordinacion(String codigoRegion) {
        UsuariosDePrueba.comenzarSesion(contexto, datos.region(codigoRegion), "Coordinación regional");
    }

    private long registrar(Rut rut, String nombres, String paterno, String situacion, Long unidad) {
        String calidad = "ACTIVO".equals(situacion) ? "PLANTA" : null;
        return servicio.registrarExistente(rut, new DatosFicha(nombres, paterno, marca, null,
                new Antecedentes(LocalDate.of(1980, 3, 12), "F", null, null, null, null),
                afiliacion(situacion, calidad, datos.institucion(), unidad, LocalDate.of(2015, 4, 1))));
    }

    private Pagina buscar(String texto) {
        return busqueda.buscar(new Filtro(texto, null, null, null, null, null, null, 1));
    }

    @Test
    @DisplayName("RF-AFI-005: encuentra por nombre y apellido sin distinguir mayúsculas ni tildes, en cualquier orden")
    void porNombre() {
        assertThat(buscar(marca).filas()).extracting(Fila::id).containsExactlyInAnyOrder(ana, jose, sinUnidad);
        assertThat(buscar("nunez " + marca).filas()).extracting(Fila::id).containsExactly(ana);
        assertThat(buscar(marca + " NÚÑEZ maria").filas()).extracting(Fila::id).containsExactly(ana);
        assertThat(buscar("jose alvarez " + marca).filas()).extracting(Fila::id).containsExactly(jose);
        assertThat(buscar("noexiste " + marca).total()).isZero();
    }

    @Test
    @DisplayName("RF-AFI-005: encuentra por RUT, con o sin puntos, y por sus primeros dígitos")
    void porRut() {
        assertThat(buscar(rutAna.formateado()).filas()).extracting(Fila::id).contains(ana);
        assertThat(buscar(rutAna.valor()).filas()).extracting(Fila::id).contains(ana);
        String cuerpo = rutAna.valor().split("-")[0];
        assertThat(buscar(cuerpo).filas()).extracting(Fila::id).contains(ana);
    }

    @Test
    @DisplayName("RF-AFI-005: los comodines de SQL se buscan como texto")
    void comodines() {
        assertThat(buscar("% " + marca).total()).isZero();
        assertThat(buscar("_ " + marca).total()).isZero();
        assertThat(buscar("\\ " + marca).total()).isZero();
    }

    @Test
    @DisplayName("RF-AFI-005: filtros de situación, institución, unidad y región")
    void filtros() {
        assertThat(busqueda.buscar(new Filtro(marca, null, "JUBILADO", null, null, null, null, 1)).filas())
                .extracting(Fila::id).containsExactly(sinUnidad);
        assertThat(busqueda.buscar(new Filtro(marca, null, null, datos.institucion(), null, null, null, 1)).total())
                .isEqualTo(3);
        assertThat(busqueda.buscar(new Filtro(marca, null, null, -1L, null, null, null, 1)).total()).isZero();
        assertThat(busqueda.buscar(new Filtro(marca, null, null, null, santiago, null, null, 1)).filas())
                .extracting(Fila::id).containsExactly(jose);
        assertThat(busqueda.buscar(new Filtro(marca, null, null, null, null, datos.region("05"), null, 1)).filas())
                .extracting(Fila::id).containsExactly(ana);
    }

    @Test
    @DisplayName("S-4: parte mostrando los vigentes; los demás estados se ven al elegirlos; las anuladas nunca")
    void estados() {
        jdbc.update("update afiliado.afiliado set estado_afiliacion = 'RENUNCIADO' where id = ?", jose);
        jdbc.update("update afiliado.afiliado set eliminado_en = now(), motivo_anulacion = 'Prueba' where id = ?",
                sinUnidad);

        assertThat(buscar(marca).filas()).extracting(Fila::id).containsExactly(ana);
        assertThat(busqueda.buscar(new Filtro(marca, "RENUNCIADO", null, null, null, null, null, 1)).filas())
                .extracting(Fila::id).containsExactly(jose);
        assertThat(busqueda.buscar(new Filtro(marca, "TODOS", null, null, null, null, null, 1)).filas())
                .extracting(Fila::id).containsExactlyInAnyOrder(ana, jose);
        assertThat(busqueda.buscar(new Filtro(marca, "CUALQUIERA", null, null, null, null, null, 1)).filas())
                .extracting(Fila::id).containsExactly(ana);
    }

    @Test
    @DisplayName("RF-AFI-005: la grilla muestra los valores listos y se ordena por apellido en ambos sentidos")
    void valoresYOrden() {
        Pagina ascendente = buscar(marca);
        assertThat(ascendente.filas()).extracting(Fila::id).containsExactly(jose, ana, sinUnidad);
        assertThat(busqueda.buscar(new Filtro(marca, null, null, null, null, null, "desc", 1)).filas())
                .extracting(Fila::id).containsExactly(sinUnidad, ana, jose);

        Fila fila = ascendente.filas().get(1);
        assertThat(fila.rut()).isEqualTo(rutAna.formateado());
        assertThat(fila.nombre()).isEqualTo("Núñez " + marca + ", Ana María");
        assertThat(fila.situacion()).isEqualTo("Activo");
        assertThat(fila.unidad()).startsWith("Unidad inventada");
        assertThat(fila.region()).isEqualTo("Valparaíso");
        assertThat(fila.estado()).isEqualTo("Vigente");
        assertThat(ascendente.filas().get(2).unidad()).isEmpty();
        assertThat(ascendente.filas().get(2).region()).isEmpty();
    }

    @Test
    @DisplayName("RF-AFI-005: pagina de a 20 y una página que no existe lleva a la última")
    void paginas() {
        for (int i = 0; i < 19; i++) {
            registrar(RutsDePrueba.nuevo(), "Persona", "Zeta", "ACTIVO", valparaiso);
        }

        Pagina primera = buscar(marca);
        assertThat(primera.total()).isEqualTo(22);
        assertThat(primera.filas()).hasSize(20);
        assertThat(primera.paginas()).isEqualTo(2);
        assertThat(primera.desde()).isOne();
        assertThat(primera.hasta()).isEqualTo(20);
        Pagina ultima = busqueda.buscar(new Filtro(marca, null, null, null, null, null, null, 99));
        assertThat(ultima.pagina()).isEqualTo(2);
        assertThat(ultima.filas()).hasSize(2);
        assertThat(ultima.desde()).isEqualTo(21);
        assertThat(buscar("noexiste " + marca).desde()).isZero();
    }

    @Test
    @DisplayName("RF-AFI-005: aceptación, un coordinador regional busca y solo ve afiliados de su región")
    void coordinacion() {
        comoCoordinacion("05");
        assertThat(buscar(marca).filas()).extracting(Fila::id).containsExactly(ana);
        assertThat(buscar(marca).total()).isOne();
        assertThat(busqueda.buscar(new Filtro(marca, "TODOS", null, null, null, datos.region("13"), null, 1)).total())
                .as("pedir otra región no la abre").isZero();
        assertThat(busqueda.buscar(new Filtro(marca, null, null, null, santiago, null, null, 1)).total()).isZero();

        comoCoordinacion("13");
        assertThat(buscar(marca).filas()).extracting(Fila::id).containsExactly(jose);
    }

    @Test
    @DisplayName("RN-028: sin sesión, o con alcance regional y sin región, no hay resultados")
    void sinAlcance() {
        UsuariosDePrueba.comenzarSesion(contexto, null, "Coordinación regional");
        assertThat(buscar(marca).total()).isZero();

        SecurityContextHolder.clearContext();
        assertThat(buscar(marca).total()).isZero();
    }

    @Test
    @DisplayName("RF-AFI-005: un cambio de nombre hecho desde persona, como el de la pantalla de usuarios, se encuentra")
    void cambioDeNombre() {
        personas.actualizar(servicio.ficha(ana).personaId(),
                new DatosPersona(rutAna, "Ana María", "Ibáñez", marca, null));

        assertThat(buscar("ibanez " + marca).filas()).extracting(Fila::id).containsExactly(ana);
        assertThat(buscar("nunez " + marca).total()).isZero();
    }

    @Test
    @DisplayName("RN-030, S-4: la Jefatura exporta lo filtrado, solo con las columnas de la grilla, y queda auditado")
    void exportar() {
        String csv = new String(busqueda.exportar(new Filtro(marca, null, "ACTIVO", null, null, null, null, 1), "csv")
                .contenido(), StandardCharsets.UTF_8);

        assertThat(csv).contains("\"RUT\";\"Nombre\";\"Situación\";\"Unidad\";\"Región\";\"Estado\"",
                        rutAna.formateado(), "Núñez", "Álvarez")
                .doesNotContain("Soto", "1980", "Nacimiento");
        assertThat(jdbc.queryForObject("select despues ->> 'filas' from auditoria.evento where modulo = 'afiliado' "
                + "and accion = 'EXPORTAR' and despues -> 'filtros' ->> 'texto' = ?", String.class, marca))
                .isEqualTo("2");
    }

    @Test
    @DisplayName("P-04: quien no tiene E no exporta")
    void sinPermisoDeExportar() {
        for (String perfil : new String[] {"Beneficios", "Finanzas", "Administrador"}) {
            como(perfil);
            assertThatThrownBy(() -> busqueda.exportar(Filtro.inicial(), "csv")).as(perfil)
                    .isInstanceOf(AccessDeniedException.class);
        }
        comoCoordinacion("05");
        assertThatThrownBy(() -> busqueda.exportar(Filtro.inicial(), "csv")).isInstanceOf(AccessDeniedException.class);
    }
}
