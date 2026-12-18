package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.internal.CambiosDeCatalogoDePrueba;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * La región del afiliado sigue a la comuna de su unidad, también cuando el cambio se hace en los catálogos (D-E2-3,
 * E2-P1.3). Cada prueba crea sus propias regiones, provincias y comuna: otras pruebas cuentan las oficiales.
 */
@PruebaIntegracion
class RegionAfiliadoIT {

    private static final AtomicInteger SECUENCIA = new AtomicInteger(100);

    @Autowired
    AfiliadosServicio servicio;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private long origen;
    private long destino;
    private long provincia;
    private long otraProvincia;
    private long comuna;
    private long unidad;
    private long afiliado;

    @BeforeEach
    void preparar() {
        UsuariosDePrueba.comenzarSesion(contexto, null, "Jefatura de Bienestar");
        datos = new FichasDePrueba(jdbc);
        int n = SECUENCIA.getAndIncrement();
        origen = region("Y" + n % 100, "Región inventada de origen " + n);
        destino = region("W" + n % 100, "Región inventada de destino " + n);
        provincia = provincia(origen, "YO", "Provincia inventada de origen " + n);
        otraProvincia = provincia(destino, "YD", "Provincia inventada de destino " + n);
        comuna = jdbc.queryForObject("insert into catalogo.comuna (provincia_id, codigo, nombre, creado_en) "
                + "values (?, ?, ?, now()) returning id", Long.class, provincia, "ZR" + n, "Comuna inventada " + n);
        unidad = jdbc.queryForObject("insert into catalogo.unidad (codigo, nombre, comuna_id, creado_en) "
                + "values (?, ?, ?, now()) returning id", Long.class, "TR" + n, "Unidad inventada " + n, comuna);
        afiliado = servicio.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(unidad));
    }

    private long region(String codigo, String nombre) {
        return jdbc.queryForObject("insert into catalogo.region (codigo, nombre, creado_en) values (?, ?, now()) "
                + "returning id", Long.class, codigo, nombre);
    }

    private long provincia(long region, String codigo, String nombre) {
        return jdbc.queryForObject("insert into catalogo.provincia (region_id, codigo, nombre, creado_en) "
                + "values (?, ?, ?, now()) returning id", Long.class, region, codigo, nombre);
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    private Long region() {
        return servicio.ficha(afiliado).regionId();
    }

    private void cambiar(Catalogo catalogo, long id, String columna, Long valor) {
        CambiosDeCatalogoDePrueba.cambiar(contexto, catalogo, id, columna, valor);
    }

    @Test
    @DisplayName("D-E2-3: al registrar, la región es la de la comuna de la unidad")
    void alRegistrar() {
        assertThat(region()).isEqualTo(origen);
    }

    @Test
    @DisplayName("D-E2-3: si la unidad cambia de comuna, sus afiliados cambian de región; sin comuna, quedan sin región")
    void cambiaLaComunaDeLaUnidad() {
        cambiar(Catalogo.UNIDAD, unidad, "comuna_id", datos.comuna("13101"));
        assertThat(region()).isEqualTo(datos.region("13"));

        cambiar(Catalogo.UNIDAD, unidad, "comuna_id", null);
        assertThat(region()).isNull();
    }

    @Test
    @DisplayName("D-E2-3: si la comuna pasa a una provincia de otra región, sus afiliados cambian de región")
    void cambiaLaProvinciaDeLaComuna() {
        cambiar(Catalogo.COMUNA, comuna, "provincia_id", otraProvincia);

        assertThat(region()).isEqualTo(destino);
    }

    @Test
    @DisplayName("D-E2-3: si la provincia pasa a otra región, sus afiliados cambian de región")
    void cambiaLaRegionDeLaProvincia() {
        cambiar(Catalogo.PROVINCIA, provincia, "region_id", destino);

        assertThat(region()).isEqualTo(destino);
    }

    @Test
    @DisplayName("RF-ACC-005: el recálculo queda auditado; un cambio que no mueve la región no toca a los afiliados")
    void auditoria() {
        long antes = recalculos();

        CambiosDeCatalogoDePrueba.cambiar(contexto, Catalogo.UNIDAD, unidad, Map.of("direccion", "Calle nueva 1"));
        assertThat(recalculos()).isEqualTo(antes);

        cambiar(Catalogo.UNIDAD, unidad, "comuna_id", datos.comuna("13101"));
        assertThat(recalculos()).isEqualTo(antes + 1);
    }

    private long recalculos() {
        return jdbc.queryForObject("select count(*) from auditoria.evento where accion = 'RECALCULAR_REGION' "
                + "and despues ->> 'unidadId' = ?", Long.class, String.valueOf(unidad));
    }
}
