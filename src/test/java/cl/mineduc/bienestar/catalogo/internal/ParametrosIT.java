package cl.mineduc.bienestar.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.catalogo.Parametros;
import cl.mineduc.bienestar.catalogo.Parametros.ParametroVigente;
import cl.mineduc.bienestar.catalogo.internal.ParametrosServicio.DatosParametro;
import cl.mineduc.bienestar.catalogo.internal.ParametrosServicio.Filtro;
import cl.mineduc.bienestar.catalogo.internal.ParametrosServicio.Parametro;
import cl.mineduc.bienestar.consejo.EnlaceAcuerdo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Parámetros con vigencia (RF-CAT-004, RN-056, P6B.3). Cada prueba usa códigos propios. */
@PruebaIntegracion
@ComoUsuarioDePrueba
class ParametrosIT {

    private static final int FUTURO = Formatos.hoy().getYear() + 1;

    @Autowired
    ParametrosServicio servicio;

    @Autowired
    Parametros parametros;

    @Autowired
    CatalogosServicio catalogos;

    @Autowired
    EnlacesCatalogo enlaces;

    @Autowired
    Auditoria auditoria;

    @Autowired
    JdbcTemplate jdbc;

    private ReglasDePrueba datos;
    private long acuerdo;

    @BeforeEach
    void preparar() {
        datos = new ReglasDePrueba(jdbc, catalogos);
        acuerdo = datos.acuerdo("Parámetros inventados");
    }

    private static String codigo() {
        return "PRUEBA_" + ReglasDePrueba.siguiente();
    }

    private static DatosParametro parametro(String codigo, String valor, LocalDate desde, LocalDate hasta,
            Long acuerdo) {
        return new DatosParametro(codigo, valor == null ? null : new BigDecimal(valor), desde, hasta, "Consejo",
                acuerdo);
    }

    private static LocalDate fecha(int anio, int mes, int dia) {
        return LocalDate.of(anio, mes, dia);
    }

    @Test
    @DisplayName("RN-056, S-5: valor vigente por fecha; el código se guarda en mayúsculas")
    void valorVigente() {
        String codigo = codigo();
        long id = servicio.crear(parametro(codigo.toLowerCase(), "15", fecha(FUTURO, 1, 1), fecha(FUTURO, 6, 30),
                acuerdo));
        servicio.crear(parametro(codigo, "20.5", fecha(FUTURO, 7, 1), null, acuerdo));

        Parametro guardado = servicio.leer(id);
        assertThat(guardado.codigo()).isEqualTo(codigo);
        assertThat(guardado.definidoPor()).isEqualTo("Consejo");
        assertThat(parametros.vigente(codigo, fecha(FUTURO, 3, 1))).get().extracting(ParametroVigente::valor)
                .isEqualTo(new BigDecimal("15.0000"));
        assertThat(parametros.vigente(codigo.toLowerCase(), fecha(FUTURO + 5, 3, 1))).get()
                .extracting(ParametroVigente::valor).isEqualTo(new BigDecimal("20.5000"));
        assertThat(parametros.vigente(codigo, fecha(FUTURO - 1, 12, 31))).isEmpty();
        assertThat(parametros.vigente(null, fecha(FUTURO, 3, 1))).isEmpty();
        assertThat(auditoria.buscarPorEntidad("parametro", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR");
        assertThatThrownBy(() -> servicio.leer(-1)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("RN-037, S-5, S-6: código, valor, vigencia, acuerdo y superposición se validan")
    void validaciones() {
        String codigo = codigo();
        servicio.crear(parametro(codigo, "10", fecha(FUTURO, 1, 1), null, acuerdo));

        assertMensaje(parametro(codigo, "11", fecha(FUTURO, 6, 1), null, acuerdo),
                "La vigencia se superpone con otro valor del parámetro");
        assertMensaje(parametro(" ", "1", fecha(FUTURO, 1, 1), null, acuerdo), "Debe ingresar el código");
        assertMensaje(parametro("1CODIGO", "1", fecha(FUTURO, 1, 1), null, acuerdo),
                "El código empieza con una letra y admite solo letras, números y guion bajo");
        assertMensaje(parametro("CON-GUION", "1", fecha(FUTURO, 1, 1), null, acuerdo),
                "El código empieza con una letra y admite solo letras, números y guion bajo");
        assertMensaje(parametro("A".repeat(41), "1", fecha(FUTURO, 1, 1), null, acuerdo),
                "El código admite hasta 40 caracteres");
        assertMensaje(parametro(codigo(), null, fecha(FUTURO, 1, 1), null, acuerdo), "Debe ingresar el valor");
        assertMensaje(parametro(codigo(), "1.12345", fecha(FUTURO, 1, 1), null, acuerdo),
                "El valor admite hasta 10 dígitos enteros y 4 decimales");
        assertMensaje(parametro(codigo(), "10000000000", fecha(FUTURO, 1, 1), null, acuerdo),
                "El valor admite hasta 10 dígitos enteros y 4 decimales");
        assertMensaje(parametro(codigo(), "1", null, null, acuerdo), "Debe ingresar la fecha de inicio de la vigencia");
        assertMensaje(parametro(codigo(), "1", fecha(FUTURO, 5, 1), fecha(FUTURO, 4, 1), acuerdo),
                "La vigencia termina antes de empezar");
        assertMensaje(parametro(codigo(), "1", fecha(FUTURO, 1, 1), null, null), "Debe indicar el acuerdo del Consejo");
        assertMensaje(new DatosParametro(codigo(), BigDecimal.ONE, fecha(FUTURO, 1, 1), null, "x".repeat(81),
                acuerdo), "«Definido por» admite hasta 80 caracteres");
        assertThat(servicio.crear(parametro(codigo(), "-2.5", fecha(FUTURO, 1, 1), null, acuerdo))).isPositive();
    }

    private void assertMensaje(DatosParametro datosParametro, String mensaje) {
        assertThatThrownBy(() -> servicio.crear(datosParametro)).as(mensaje)
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage(mensaje);
    }

    @Test
    @DisplayName("S-2, RN-008: un parámetro futuro se modifica; uno vigente cambia con nueva versión")
    void modificarYVersionar() {
        String futuro = codigo();
        long id = servicio.crear(parametro(futuro, "5", fecha(FUTURO, 1, 1), null, acuerdo));
        servicio.modificar(id, parametro("OTRO_CODIGO", "6", fecha(FUTURO, 2, 1), null, acuerdo));
        assertThat(servicio.leer(id).codigo()).as("el código no cambia").isEqualTo(futuro);
        assertThat(servicio.leer(id).valor()).isEqualByComparingTo("6");
        servicio.modificar(id, parametro(futuro, "6", fecha(FUTURO, 2, 1), null, acuerdo));
        assertThat(auditoria.buscarPorEntidad("parametro", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "MODIFICAR");

        int pasado = Formatos.hoy().getYear() - 1;
        String vigente = codigo();
        long antiguo = servicio.crear(parametro(vigente, "30", fecha(pasado, 1, 1), null, acuerdo));
        assertThatThrownBy(() -> servicio.modificar(antiguo, parametro(vigente, "31", fecha(pasado, 1, 1), null,
                acuerdo))).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("Este parámetro ya está vigente: use Nueva versión");
        assertThatThrownBy(() -> servicio.nuevaVersion(antiguo, parametro(vigente, "31", fecha(pasado, 1, 1), null,
                acuerdo))).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("La nueva versión debe empezar después del 01-01-" + pasado);
        assertThatThrownBy(() -> servicio.nuevaVersion(antiguo, parametro(vigente, "31", null, null, acuerdo)))
                .isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("Debe ingresar la fecha de inicio de la nueva versión");
        assertThatThrownBy(() -> servicio.nuevaVersion(antiguo, parametro(vigente, "31", fecha(pasado, 7, 1), null,
                null))).isInstanceOf(CatalogoInvalidoException.class).hasMessage("Debe indicar el acuerdo del Consejo");
        assertThat(servicio.leer(antiguo).vigenteHasta()).as("el error no deja el parámetro cerrado").isNull();

        long nuevo = servicio.nuevaVersion(antiguo, parametro(vigente, "31", fecha(pasado, 7, 1), null, acuerdo));

        assertThat(servicio.leer(antiguo).vigenteHasta()).isEqualTo(fecha(pasado, 6, 30));
        assertThat(parametros.vigente(vigente, fecha(pasado, 3, 1))).get().extracting(ParametroVigente::valor)
                .isEqualTo(new BigDecimal("30.0000"));
        assertThat(parametros.vigente(vigente, Formatos.hoy())).get().extracting(ParametroVigente::id)
                .isEqualTo(nuevo);
        assertThat(auditoria.buscarPorEntidad("parametro", nuevo)).extracting(EventoAuditoria::accion)
                .containsExactly("NUEVA_VERSION");
        assertThatThrownBy(() -> servicio.nuevaVersion(antiguo, parametro(vigente, "32", fecha(pasado, 8, 1), null,
                acuerdo))).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("La nueva versión debe empezar después del 01-01-" + pasado + " y a más tardar el 30-06-"
                        + pasado);
    }

    @Test
    @DisplayName("RF-CSJ-002: el acuerdo muestra los parámetros que lo citan; la grilla filtra por código y fecha")
    void enlacesYGrilla() {
        long propio = datos.acuerdo("Parámetros enlace");
        String codigo = codigo();
        long id = servicio.crear(parametro(codigo, "0.25", fecha(FUTURO, 1, 1), null, propio));

        assertThat(enlaces.enlaces(propio)).singleElement().satisfies(e -> {
            assertThat(e.tipo()).isEqualTo("Parámetro");
            assertThat(e.descripcion()).isEqualTo(codigo + " = 0,25, desde 01-01-" + FUTURO);
            assertThat(e.ruta()).isEqualTo("/catalogos/parametros/" + id);
        });
        assertThat(servicio.buscar(new Filtro(codigo.toLowerCase(), null, 0)).filas()).extracting(Parametro::id)
                .containsExactly(id);
        assertThat(servicio.buscar(new Filtro(codigo, fecha(FUTURO - 1, 1, 1), 1)).total()).isZero();
        assertThat(servicio.buscar(new Filtro(codigo, fecha(FUTURO, 1, 1), 1)).total()).isOne();
        assertThat(servicio.buscar(new Filtro("PRUEBA%", null, 1)).total()).isPositive();
        assertThat(servicio.exportar(new Filtro(codigo, null, 1), "xlsx").nombre()).endsWith(".xlsx");
        assertThat(enlaces.enlaces(-1)).extracting(EnlaceAcuerdo::tipo).isEmpty();
    }
}
