package cl.mineduc.bienestar.catalogo.internal;

import static cl.mineduc.bienestar.catalogo.internal.ReglasDePrueba.datos;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.ReglaVigente;
import cl.mineduc.bienestar.catalogo.ReglasDeBeneficio;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Copia;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Cuenta;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.DatosRegla;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Filtro;
import cl.mineduc.bienestar.catalogo.internal.ReglasServicio.Regla;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.Acuerdos;
import cl.mineduc.bienestar.consejo.EnlaceAcuerdo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Reglas y topes anuales (RF-CAT-002, RF-CAT-004, P6B.2). Cada prueba crea su propio beneficio, así sus vigencias no
 * chocan con las de otras pruebas. Las reglas «futuras» son del año siguiente al actual.
 */
@PruebaIntegracion
@ComoUsuarioDePrueba
class ReglasIT {

    private static final int FUTURO = Formatos.hoy().getYear() + 1;

    @Autowired
    ReglasServicio servicio;

    @Autowired
    ReglasDeBeneficio reglas;

    @Autowired
    CatalogosServicio catalogos;

    @Autowired
    EnlacesCatalogo enlaces;

    @Autowired
    Acuerdos acuerdos;

    @Autowired
    Auditoria auditoria;

    @Autowired
    JdbcTemplate jdbc;

    private ReglasDePrueba datos;
    private long acuerdo;
    private long nemonico;

    @BeforeEach
    void preparar() {
        datos = new ReglasDePrueba(jdbc, catalogos);
        acuerdo = datos.acuerdo("Topes inventados");
        nemonico = datos.nemonico();
    }

    private static LocalDate fecha(int anio, int mes, int dia) {
        return LocalDate.of(anio, mes, dia);
    }

    private DatosRegla conCambios(DatosRegla d, BigDecimal porcentaje, BigDecimal tope, LocalDate desde,
            LocalDate hasta, Long acuerdoId, List<Cuenta> cuentas) {
        return new DatosRegla(d.beneficioId(), d.sistemaSalud(), porcentaje, tope, d.topeAnual(),
                d.topePorValorPagado(), desde, hasta, acuerdoId, cuentas);
    }

    @Test
    @DisplayName("RF-CAT-004, RF-CAT-002: crea una regla con su cuenta; la regla vigente y el beneficio solicitable")
    void crearYConsultar() {
        long beneficio = datos.beneficio(nemonico, "MEDICO");
        long cuenta = datos.codigo();
        long otra = datos.codigo();
        long id = servicio.crear(datos(beneficio, "FONASA", fecha(FUTURO, 1, 1), acuerdo,
                List.of(new Cuenta(otra, false), new Cuenta(cuenta, true))));

        Regla regla = servicio.leer(id);
        assertThat(regla.anio()).isEqualTo(FUTURO);
        assertThat(regla.porcentaje()).isEqualByComparingTo("50");
        assertThat(regla.topeBeneficio()).isEqualByComparingTo("5000");
        assertThat(regla.acuerdoId()).isEqualTo(acuerdo);
        assertThat(regla.cuentas()).containsExactly(new Cuenta(cuenta, true), new Cuenta(otra, false));

        ReglaVigente vigente = reglas.vigente(beneficio, "FONASA", fecha(FUTURO, 6, 30)).orElseThrow();
        assertThat(vigente.id()).isEqualTo(id);
        assertThat(vigente.topeAnual()).isEqualByComparingTo("340000");
        assertThat(vigente.codigoContable()).isEqualTo(catalogos.leer(Catalogo.CODIGO_CONTABLE, cuenta).valores()
                .get("codigo"));
        assertThat(vigente.vigenteHasta()).isNull();
        assertThat(reglas.solicitable(beneficio, "FONASA", fecha(FUTURO, 12, 31))).isTrue();
        assertThat(reglas.solicitable(beneficio, "ISAPRE", fecha(FUTURO, 6, 30))).isFalse();
        assertThat(reglas.solicitable(beneficio, "FONASA", fecha(FUTURO + 1, 1, 1))).isFalse();
        assertThat(reglas.solicitable(-1, "FONASA", fecha(FUTURO, 6, 30))).isFalse();
        assertThat(auditoria.buscarPorEntidad("beneficio_regla", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR");
        assertThatThrownBy(() -> servicio.leer(-1)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("RF-CAT-002: aceptación, sin código contable predeterminado el beneficio no es solicitable")
    void sinCuentaNoSolicitable() {
        long beneficio = datos.beneficio(nemonico, "SUBSIDIO");
        servicio.crear(datos(beneficio, null, fecha(FUTURO, 1, 1), acuerdo, List.of()));

        assertThat(reglas.vigente(beneficio, null, fecha(FUTURO, 3, 1))).get()
                .extracting(ReglaVigente::codigoContable).isNull();
        assertThat(reglas.solicitable(beneficio, null, fecha(FUTURO, 3, 1))).isFalse();

        long conCuenta = datos.beneficio(nemonico, "SUBSIDIO");
        servicio.crear(datos(conCuenta, null, fecha(FUTURO, 1, 1), acuerdo,
                List.of(new Cuenta(datos.codigo(), true))));
        assertThat(reglas.solicitable(conCuenta, null, fecha(FUTURO, 3, 1))).isTrue();
        catalogos.desactivar(Catalogo.BENEFICIO, conCuenta);
        assertThat(reglas.solicitable(conCuenta, null, fecha(FUTURO, 3, 1))).isFalse();
    }

    @Test
    @DisplayName("RF-CAT-004, RN-037: porcentaje, montos, vigencia, acuerdo, sistema y cuentas se validan")
    void validaciones() {
        long medico = datos.beneficio(nemonico, "MEDICO");
        long cuenta = datos.codigo();
        DatosRegla base = datos(medico, "ISAPRE", fecha(FUTURO, 1, 1), acuerdo, List.of());

        assertMensaje(conCambios(base, new BigDecimal("100.01"), base.topeBeneficio(), base.vigenteDesde(), null,
                acuerdo, List.of()), "El porcentaje debe estar entre 0 y 100");
        assertMensaje(conCambios(base, new BigDecimal("-1"), base.topeBeneficio(), base.vigenteDesde(), null,
                acuerdo, List.of()), "El porcentaje debe estar entre 0 y 100");
        assertMensaje(conCambios(base, new BigDecimal("12.345"), base.topeBeneficio(), base.vigenteDesde(), null,
                acuerdo, List.of()), "El porcentaje admite hasta dos decimales");
        assertMensaje(conCambios(base, base.porcentaje(), new BigDecimal("-5"), base.vigenteDesde(), null, acuerdo,
                List.of()), "Los montos no pueden ser negativos");
        assertMensaje(conCambios(base, base.porcentaje(), base.topeBeneficio(), null, null, acuerdo, List.of()),
                "Debe ingresar la fecha de inicio de la vigencia");
        assertMensaje(conCambios(base, base.porcentaje(), base.topeBeneficio(), fecha(FUTURO, 5, 1),
                fecha(FUTURO, 4, 30), acuerdo, List.of()), "La vigencia termina antes de empezar");
        assertMensaje(conCambios(base, base.porcentaje(), base.topeBeneficio(), fecha(FUTURO, 5, 1),
                fecha(FUTURO + 1, 1, 31), acuerdo, List.of()), "La vigencia debe estar dentro del año de la regla");
        assertMensaje(conCambios(base, base.porcentaje(), base.topeBeneficio(), base.vigenteDesde(), null, null,
                List.of()), "Debe indicar el acuerdo del Consejo");
        assertMensaje(conCambios(base, base.porcentaje(), base.topeBeneficio(), base.vigenteDesde(), null, -1L,
                List.of()), "El acuerdo indicado no existe");
        assertMensaje(datos(medico, null, fecha(FUTURO, 1, 1), acuerdo, List.of()),
                "Los beneficios médicos exigen el sistema de salud");
        assertMensaje(datos(medico, "OTRO", fecha(FUTURO, 1, 1), acuerdo, List.of()),
                "Debe elegir el sistema de salud");
        assertMensaje(datos(null, "FONASA", fecha(FUTURO, 1, 1), acuerdo, List.of()), "Debe elegir el beneficio");
        assertMensaje(datos(-1L, "FONASA", fecha(FUTURO, 1, 1), acuerdo, List.of()), "Debe elegir el beneficio");
        assertMensaje(conCambios(base, base.porcentaje(), base.topeBeneficio(), base.vigenteDesde(), null, acuerdo,
                List.of(new Cuenta(cuenta, true), new Cuenta(cuenta, false))), "El código contable está repetido");
        assertMensaje(conCambios(base, base.porcentaje(), base.topeBeneficio(), base.vigenteDesde(), null, acuerdo,
                List.of(new Cuenta(cuenta, false))), "Debe marcar un código contable predeterminado");
        assertMensaje(conCambios(base, base.porcentaje(), base.topeBeneficio(), base.vigenteDesde(), null, acuerdo,
                List.of(new Cuenta(-1, true))), "Debe elegir el código contable");
        long inactiva = datos.codigo();
        catalogos.desactivar(Catalogo.CODIGO_CONTABLE, inactiva);
        assertMensaje(conCambios(base, base.porcentaje(), base.topeBeneficio(), base.vigenteDesde(), null, acuerdo,
                List.of(new Cuenta(inactiva, true))), "El código contable elegido está inactivo");

        servicio.crear(datos(medico, "ISAPRE", fecha(FUTURO, 3, 1), acuerdo, List.of()));
        assertMensaje(base, "La vigencia se superpone con otra regla");
        assertThat(servicio.crear(conCambios(base, base.porcentaje(), base.topeBeneficio(), fecha(FUTURO, 1, 1),
                fecha(FUTURO, 2, 28), acuerdo, List.of()))).isPositive();
        assertThat(servicio.crear(datos(medico, "FONASA", fecha(FUTURO, 1, 1), acuerdo, List.of()))).isPositive();

        long inactivo = datos.beneficio(nemonico, "MEDICO");
        catalogos.desactivar(Catalogo.BENEFICIO, inactivo);
        assertMensaje(datos(inactivo, "FONASA", fecha(FUTURO, 1, 1), acuerdo, List.of()),
                "El beneficio elegido está inactivo");
    }

    private void assertMensaje(DatosRegla regla, String mensaje) {
        assertThatThrownBy(() -> servicio.crear(regla)).as(mensaje).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage(mensaje);
    }

    @Test
    @DisplayName("S-2: una regla futura se modifica, con auditoría; una vigente no")
    void modificar() {
        long beneficio = datos.beneficio(nemonico, "MEDICO");
        long cuenta = datos.codigo();
        long futura = servicio.crear(datos(beneficio, "FONASA", fecha(FUTURO, 1, 1), acuerdo, List.of()));
        DatosRegla cambio = conCambios(datos(beneficio, "FONASA", fecha(FUTURO, 2, 1), acuerdo, List.of()),
                new BigDecimal("60"), new BigDecimal("7000"), fecha(FUTURO, 2, 1), null, acuerdo,
                List.of(new Cuenta(cuenta, false)));

        assertThatThrownBy(() -> servicio.modificar(futura, cambio)).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("Debe marcar un código contable predeterminado");
        servicio.modificar(futura, conCambios(cambio, cambio.porcentaje(), cambio.topeBeneficio(),
                cambio.vigenteDesde(), null, acuerdo, List.of(new Cuenta(cuenta, true))));
        Regla modificada = servicio.leer(futura);
        assertThat(modificada.porcentaje()).isEqualByComparingTo("60");
        assertThat(modificada.vigenteDesde()).isEqualTo(fecha(FUTURO, 2, 1));
        assertThat(modificada.cuentas()).containsExactly(new Cuenta(cuenta, true));
        servicio.modificar(futura, conCambios(cambio, cambio.porcentaje(), cambio.topeBeneficio(),
                cambio.vigenteDesde(), null, acuerdo, List.of(new Cuenta(cuenta, true))));
        assertThat(auditoria.buscarPorEntidad("beneficio_regla", futura)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "MODIFICAR");

        int actual = Formatos.hoy().getYear();
        long vigente = servicio.crear(datos(beneficio, "ISAPRE", fecha(actual, 1, 1), acuerdo, List.of()));
        assertThatThrownBy(() -> servicio.modificar(vigente, datos(beneficio, "ISAPRE", fecha(actual, 1, 1),
                acuerdo, List.of()))).isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("Esta regla ya está vigente: use Nueva versión");
    }

    @Test
    @DisplayName("RF-CAT-004, CP-07, RN-008: la nueva versión cierra la anterior y no altera lo que esta fijaba")
    void nuevaVersion() {
        long beneficio = datos.beneficio(nemonico, "MEDICO");
        long cuenta = datos.codigo();
        long otroAcuerdo = datos.acuerdo("Nuevo tope");
        long id = servicio.crear(datos(beneficio, "FONASA", fecha(FUTURO, 1, 1), acuerdo,
                List.of(new Cuenta(cuenta, true))));
        DatosRegla cambio = conCambios(datos(beneficio, "FONASA", fecha(FUTURO, 7, 1), otroAcuerdo, List.of()),
                new BigDecimal("50"), new BigDecimal("6000"), fecha(FUTURO, 7, 1), null, otroAcuerdo,
                List.of(new Cuenta(cuenta, true)));

        assertThatThrownBy(() -> servicio.nuevaVersion(id, conCambios(cambio, cambio.porcentaje(),
                cambio.topeBeneficio(), fecha(FUTURO, 1, 1), null, otroAcuerdo, cambio.cuentas())))
                .isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("La nueva versión debe empezar después del 01-01-" + FUTURO + " y a más tardar el 31-12-"
                        + FUTURO);
        assertThatThrownBy(() -> servicio.nuevaVersion(id, conCambios(cambio, cambio.porcentaje(),
                cambio.topeBeneficio(), fecha(FUTURO, 7, 1), null, null, cambio.cuentas())))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("Debe indicar el acuerdo del Consejo");
        assertThat(servicio.leer(id).vigenteHasta()).as("el error no deja la regla cerrada").isNull();

        long nueva = servicio.nuevaVersion(id, cambio);

        assertThat(servicio.leer(id).vigenteHasta()).isEqualTo(fecha(FUTURO, 6, 30));
        assertThat(servicio.leer(id).topeBeneficio()).isEqualByComparingTo("5000");
        assertThat(reglas.vigente(beneficio, "FONASA", fecha(FUTURO, 3, 1))).get()
                .extracting(ReglaVigente::topeBeneficio).isEqualTo(new BigDecimal("5000"));
        ReglaVigente despues = reglas.vigente(beneficio, "FONASA", fecha(FUTURO, 8, 1)).orElseThrow();
        assertThat(despues.id()).isEqualTo(nueva);
        assertThat(despues.topeBeneficio()).isEqualByComparingTo("6000");
        assertThat(despues.acuerdoId()).isEqualTo(otroAcuerdo);
        assertThat(auditoria.buscarPorEntidad("beneficio_regla", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "MODIFICAR");
        assertThat(auditoria.buscarPorEntidad("beneficio_regla", nueva)).extracting(EventoAuditoria::accion)
                .containsExactly("NUEVA_VERSION");
        assertThatThrownBy(() -> servicio.nuevaVersion(id, conCambios(cambio, cambio.porcentaje(),
                cambio.topeBeneficio(), null, null, otroAcuerdo, cambio.cuentas())))
                .isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("Debe ingresar la fecha de inicio de la nueva versión");
    }

    @Test
    @DisplayName("S-3: copia las reglas vigentes al 31-12, con sus cuentas, y omite las que ya existen")
    void copiarAnio() {
        int origen = 2090;
        int destino = 2091;
        long acuerdoCopia = datos.acuerdo("Reglas 2091");
        long cuenta = datos.codigo();
        long medico = datos.beneficio(nemonico, "MEDICO");
        long subsidio = datos.beneficio(nemonico, "SUBSIDIO");
        long inactivo = datos.beneficio(nemonico, "SUBSIDIO");
        long fonasa = servicio.crear(datos(medico, "FONASA", fecha(origen, 1, 1), acuerdo,
                List.of(new Cuenta(cuenta, true))));
        servicio.crear(datos(medico, "ISAPRE", fecha(origen, 1, 1), acuerdo, List.of()));
        servicio.crear(datos(medico, "ISAPRE", fecha(destino, 3, 1), acuerdo, List.of()));
        DatosRegla hastaJunio = datos(subsidio, null, fecha(origen, 1, 1), acuerdo, List.of());
        servicio.crear(new DatosRegla(subsidio, null, hastaJunio.porcentaje(), hastaJunio.topeBeneficio(),
                hastaJunio.topeAnual(), false, fecha(origen, 1, 1), fecha(origen, 6, 30), acuerdo, List.of()));
        servicio.crear(datos(inactivo, null, fecha(origen, 1, 1), acuerdo, List.of()));
        catalogos.desactivar(Catalogo.BENEFICIO, inactivo);

        assertThatThrownBy(() -> servicio.copiarAnio(origen, origen, acuerdoCopia))
                .isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("El año de destino debe ser posterior al de origen");
        assertThatThrownBy(() -> servicio.copiarAnio(origen, destino, null))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("Debe indicar el acuerdo del Consejo");
        assertThatThrownBy(() -> servicio.copiarAnio(null, destino, acuerdoCopia))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("Debe ingresar el año de origen");

        Copia copia = servicio.copiarAnio(origen, destino, acuerdoCopia);

        assertThat(copia).isEqualTo(new Copia(1, 1));
        ReglaVigente copiada = reglas.vigente(medico, "FONASA", fecha(destino, 1, 1)).orElseThrow();
        assertThat(copiada.id()).isNotEqualTo(fonasa);
        assertThat(copiada.anio()).isEqualTo(destino);
        assertThat(copiada.acuerdoId()).isEqualTo(acuerdoCopia);
        assertThat(copiada.topeBeneficio()).isEqualByComparingTo("5000");
        assertThat(servicio.leer(copiada.id()).cuentas()).containsExactly(new Cuenta(cuenta, true));
        assertThat(reglas.vigente(subsidio, null, fecha(destino, 1, 1))).isEmpty();
        assertThat(reglas.vigente(inactivo, null, fecha(destino, 1, 1))).isEmpty();
        assertThat(servicio.copiarAnio(origen, destino, acuerdoCopia)).isEqualTo(new Copia(0, 2));
    }

    @Test
    @DisplayName("RF-CSJ-002: el acuerdo muestra las reglas que lo citan; la grilla filtra por año, nemónico y sistema")
    void enlacesYGrilla() {
        long propio = datos.acuerdo("Topes enlace");
        long beneficio = datos.beneficio(nemonico, "MEDICO");
        long id = servicio.crear(datos(beneficio, "ISAPRE", fecha(2095, 1, 1), propio, List.of()));

        List<EnlaceAcuerdo> enlacesDelAcuerdo = enlaces.enlaces(propio);
        assertThat(enlacesDelAcuerdo).singleElement().satisfies(e -> {
            assertThat(e.tipo()).isEqualTo("Regla de beneficio");
            assertThat(e.descripcion()).contains("Isapre · 2095: 50 %, tope $ 5.000, tope anual $ 340.000, "
                    + "desde 01-01-2095");
            assertThat(e.ruta()).isEqualTo("/catalogos/reglas/" + id);
        });
        assertThat(acuerdos.recientes(LocalDate.of(2200, 1, 1))).extracting(Acuerdo::id).contains(propio, acuerdo);

        ReglasServicio.Pagina pagina = servicio.buscar(new Filtro(2095, nemonico, "ISAPRE", null, 1));
        assertThat(pagina.filas()).extracting(ReglasServicio.Fila::id).containsExactly(id);
        assertThat(pagina.filas().get(0).codigoContable()).isNull();
        assertThat(servicio.buscar(new Filtro(2095, nemonico, "FONASA", null, 1)).total()).isZero();
        assertThat(servicio.buscar(new Filtro(2095, nemonico, "NINGUNO", null, 1)).total()).isZero();
        assertThat(servicio.buscar(new Filtro(2095, nemonico, null, fecha(2095, 6, 1), 1)).total()).isOne();
        assertThat(servicio.buscar(new Filtro(2095, nemonico, "cualquiera", null, 0)).total()).isOne();
        assertThat(servicio.vigentesDelNemonico(nemonico, fecha(2095, 6, 1))).extracting(ReglaVigente::id)
                .containsExactly(id);
        assertThat(servicio.exportar(new Filtro(2095, nemonico, null, null, 1), "csv").nombre()).endsWith(".csv");
    }
}
