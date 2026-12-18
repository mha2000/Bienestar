package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.afiliado.internal.DesafiliacionesServicio.Desafiliacion;
import cl.mineduc.bienestar.afiliado.internal.EstadosServicio.Cambio;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.catalogo.ProcesoFolio;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

/** Desafiliación: renuncia con el Consejo y bajas por los otros motivos (RF-AFI-004; E2-P3.2). Datos inventados. */
@PruebaIntegracion
class DesafiliacionesIT {

    private static final AtomicInteger SESIONES = new AtomicInteger(100);
    private static final byte[] PDF = "%PDF-1.7\n% inventado\n%%EOF".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    DesafiliacionesServicio desafiliaciones;

    @Autowired
    AfiliadosServicio afiliados;

    @Autowired
    EstadosServicio estados;

    @Autowired
    Auditoria auditoria;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private long id;
    private int anio;

    @BeforeEach
    void preparar() {
        datos = new FichasDePrueba(jdbc);
        anio = LocalDate.now(ValidadorFicha.ZONA).getYear();
        jdbc.update("insert into catalogo.proceso_anual (anio, abierto_en, creado_en) values (?, current_date, now()) "
                + "on conflict (anio) do nothing", anio);
        jdbc.update("insert into catalogo.folio_secuencia (proceso, anio) values (?, ?) on conflict do nothing",
                ProcesoFolio.DESAFILIACION.name(), anio);
        como("Jefatura de Bienestar");
        id = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
    }

    @AfterEach
    void salir() {
        jdbc.update("update catalogo.proceso_anual set cerrado_en = null where anio = ?", anio);
        SecurityContextHolder.clearContext();
    }

    private void como(String... perfiles) {
        UsuariosDePrueba.comenzarSesion(contexto, null, perfiles);
    }

    private static LocalDate hoy() {
        return LocalDate.now(ValidadorFicha.ZONA);
    }

    private int version() {
        return afiliados.ficha(id).version();
    }

    /** Un acuerdo de una sesión de la fecha indicada. */
    private long acuerdo(LocalDate fecha) {
        int numero = SESIONES.getAndIncrement();
        Long sesion = jdbc.queryForObject("insert into consejo.sesion (anio, numero, fecha, tipo, integrantes, "
                + "asistentes, creado_en) values (?, ?, ?, 'ORDINARIA', 3, 2, now()) returning id", Long.class,
                fecha.getYear(), numero, fecha);
        return jdbc.queryForObject("insert into consejo.acuerdo (sesion_id, numero, materia, texto, creado_en) "
                + "values (?, 1, 'Renuncia', 'Texto inventado del acuerdo.', now()) returning id", Long.class, sesion);
    }

    private long solicitar() {
        return desafiliaciones.solicitarRenuncia(id, hoy().minusDays(5), "renuncia.pdf", PDF);
    }

    private Desafiliacion unica() {
        List<Desafiliacion> lista = desafiliaciones.listar(id);
        assertThat(lista).hasSize(1);
        return lista.get(0);
    }

    @Test
    @DisplayName("RF-AFI-004, RN-034: la solicitud de renuncia queda con folio, fecha y respaldo, y el afiliado sigue vigente")
    void solicitud() {
        long desafiliacion = solicitar();

        Desafiliacion d = unica();
        assertThat(d.id()).isEqualTo(desafiliacion);
        assertThat(d.pendiente()).isTrue();
        assertThat(d.folio()).startsWith(anio + "-");
        assertThat(d.fechaSolicitud()).isEqualTo(hoy().minusDays(5));
        assertThat(d.documentoId()).isNotNull();
        Ficha ficha = afiliados.ficha(id);
        assertThat(ficha.estado()).isEqualTo("VIGENTE");
        assertThat(ficha.habilitado()).isTrue();
        assertThat(auditoria.buscarPorEntidad("desafiliacion", desafiliacion)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR");
    }

    @Test
    @DisplayName("La solicitud exige respaldo, fecha válida, y año abierto; solo una pendiente por afiliado")
    void solicitudInvalida() {
        assertThatThrownBy(() -> desafiliaciones.solicitarRenuncia(id, hoy(), "x.pdf", null))
                .hasMessage("Debe adjuntar la solicitud escrita");
        assertThatThrownBy(() -> desafiliaciones.solicitarRenuncia(id, hoy(), "x.pdf", new byte[0]))
                .hasMessage("Debe adjuntar la solicitud escrita");
        assertThatThrownBy(() -> desafiliaciones.solicitarRenuncia(id, hoy(), "x.pdf", "no es un pdf".getBytes()))
                .isInstanceOf(AfiliadoInvalidoException.class);
        assertThatThrownBy(() -> desafiliaciones.solicitarRenuncia(id, null, "x.pdf", PDF))
                .hasMessage("Debe ingresar la fecha de la solicitud");
        assertThatThrownBy(() -> desafiliaciones.solicitarRenuncia(id, hoy().plusDays(1), "x.pdf", PDF))
                .hasMessage("La fecha de la solicitud no puede ser futura");
        assertThatThrownBy(() -> desafiliaciones.solicitarRenuncia(id, LocalDate.of(2000, 1, 1), "x.pdf", PDF))
                .hasMessage("La fecha de la solicitud no puede ser anterior a la afiliación");
        assertThat(desafiliaciones.listar(id)).isEmpty();

        solicitar();
        assertThatThrownBy(this::solicitar)
                .hasMessage("Este afiliado ya tiene una renuncia pendiente de resolución");
        assertThat(desafiliaciones.listar(id)).hasSize(1);

        jdbc.update("update catalogo.proceso_anual set cerrado_en = current_date where anio = ?", anio);
        long otro = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        assertThatThrownBy(() -> desafiliaciones.solicitarRenuncia(otro, hoy(), "x.pdf", PDF))
                .hasMessage("El proceso anual " + anio + " no está abierto");
    }

    @Test
    @DisplayName("Aceptación: sin la resolución del Consejo no hay baja de una renuncia")
    void sinResolucion() {
        solicitar();

        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(unica().id(), unica().version(), null, true, hoy()))
                .hasMessage("La renuncia requiere la resolución del Consejo");
        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(unica().id(), unica().version(), 999999999L, true,
                hoy())).hasMessage("La renuncia requiere la resolución del Consejo");
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), "RENUNCIA", null, hoy()))
                .hasMessage("La renuncia requiere la resolución del Consejo");
        assertThat(afiliados.ficha(id).estado()).isEqualTo("VIGENTE");
    }

    @Test
    @DisplayName("RF-AFI-004: con el acuerdo y «acepta», queda Renunciado en la fecha de baja, con su historial")
    void aceptada() {
        solicitar();
        Desafiliacion d = unica();
        long acuerdo = acuerdo(hoy().minusDays(2));

        desafiliaciones.resolverRenuncia(d.id(), d.version(), acuerdo, true, hoy().minusDays(1));

        Ficha ficha = afiliados.ficha(id);
        assertThat(ficha.estado()).isEqualTo("RENUNCIADO");
        assertThat(ficha.habilitado()).isFalse();
        assertThat(jdbc.queryForObject("select fecha_renuncia from afiliado.afiliado where id = ?", LocalDate.class, id))
                .isEqualTo(hoy().minusDays(1));
        Desafiliacion resuelta = unica();
        assertThat(resuelta.pendiente()).isFalse();
        assertThat(resuelta.resolucion()).isEqualTo("ACEPTA");
        assertThat(resuelta.acuerdoId()).isEqualTo(acuerdo);
        assertThat(resuelta.fecha()).isEqualTo(hoy().minusDays(1));
        List<Cambio> historial = estados.historial(id);
        assertThat(historial).extracting(Cambio::atributo).containsExactly("HABILITACION", "ESTADO");
        assertThat(historial.get(1).anterior()).isEqualTo("VIGENTE");
        assertThat(historial.get(1).nuevo()).isEqualTo("RENUNCIADO");
        assertThat(auditoria.buscarPorEntidad("desafiliacion", d.id())).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "RESOLVER");
    }

    @Test
    @DisplayName("Con «rechaza», el afiliado sigue vigente y puede presentar otra solicitud")
    void rechazada() {
        solicitar();
        Desafiliacion d = unica();

        desafiliaciones.resolverRenuncia(d.id(), d.version(), acuerdo(hoy().minusDays(2)), false, null);

        assertThat(afiliados.ficha(id).estado()).isEqualTo("VIGENTE");
        assertThat(afiliados.ficha(id).habilitado()).isTrue();
        assertThat(unica().resolucion()).isEqualTo("RECHAZA");
        assertThat(unica().fecha()).isNull();
        assertThat(estados.historial(id)).isEmpty();
        solicitar();
        assertThat(desafiliaciones.listar(id)).hasSize(2);
    }

    @Test
    @DisplayName("El acuerdo debe ser de una sesión posterior a la solicitud; la fecha de baja cumple S-5")
    void validacionesDeLaResolucion() {
        solicitar();
        Desafiliacion d = unica();
        long antiguo = acuerdo(hoy().minusDays(30));
        long bueno = acuerdo(hoy().minusDays(2));

        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(d.id(), d.version(), antiguo, true, hoy()))
                .hasMessage("El acuerdo debe ser de una sesión posterior a la solicitud");
        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(d.id(), d.version(), bueno, true, null))
                .hasMessage("Debe ingresar la fecha de baja");
        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(d.id(), d.version(), bueno, true, hoy().plusDays(1)))
                .hasMessage("La fecha de baja no puede ser futura");
        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(d.id(), d.version(), bueno, true,
                LocalDate.of(2000, 1, 1))).hasMessage("La fecha de baja no puede ser anterior a la afiliación");
        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(d.id(), d.version() + 5, bueno, true, hoy()))
                .hasMessage(DesafiliacionesServicio.CAMBIADA);
        assertThat(unica().pendiente()).isTrue();
        assertThat(afiliados.ficha(id).estado()).isEqualTo("VIGENTE");
    }

    @Test
    @DisplayName("Una renuncia ya resuelta no se resuelve de nuevo")
    void yaResuelta() {
        solicitar();
        Desafiliacion d = unica();
        long acuerdo = acuerdo(hoy().minusDays(2));
        desafiliaciones.resolverRenuncia(d.id(), d.version(), acuerdo, true, hoy());

        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(d.id(), unica().version(), acuerdo, true, hoy()))
                .hasMessage("La renuncia ya está resuelta");
    }

    @Test
    @DisplayName("Si el afiliado dejó de estar vigente mientras esperaba al Consejo, no se acepta la baja")
    void yaNoVigente() {
        solicitar();
        Desafiliacion d = unica();
        desafiliaciones.darDeBaja(id, version(), "FALLECIMIENTO", null, hoy());

        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(d.id(), d.version(), acuerdo(hoy().minusDays(2)),
                true, hoy())).hasMessage("El afiliado ya no tiene una afiliación vigente");
    }

    @Test
    @DisplayName("S-1: fallecimiento deja Fallecido y los otros motivos, Desafiliado, sin pasar por el Consejo")
    void otrosMotivos() {
        desafiliaciones.darDeBaja(id, version(), "FALLECIMIENTO", null, hoy());
        assertThat(afiliados.ficha(id).estado()).isEqualTo("FALLECIDO");
        assertThat(afiliados.ficha(id).habilitado()).isFalse();
        assertThat(unica().motivo()).isEqualTo("FALLECIMIENTO");
        assertThat(unica().fecha()).isEqualTo(hoy());

        for (String motivo : new String[] {"DESVINCULACION", "NO_PAGO_APORTE", "PERMISO_SIN_GOCE", "OTRO"}) {
            como("Jefatura de Bienestar");
            long otro = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
            desafiliaciones.darDeBaja(otro, afiliados.ficha(otro).version(), motivo, "Detalle inventado", hoy());
            assertThat(afiliados.ficha(otro).estado()).as(motivo).isEqualTo("DESAFILIADO");
            assertThat(afiliados.ficha(otro).habilitado()).as(motivo).isFalse();
        }
    }

    @Test
    @DisplayName("Una baja confirmada conserva su historial y no se repite")
    void noSeRepite() {
        desafiliaciones.darDeBaja(id, version(), "DESVINCULACION", null, hoy());

        assertThat(estados.historial(id)).extracting(Cambio::atributo).containsExactly("HABILITACION", "ESTADO");
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), "DESVINCULACION", null, hoy()))
                .hasMessage("El afiliado ya no tiene una afiliación vigente");
        assertThat(desafiliaciones.listar(id)).hasSize(1);
        assertThat(afiliados.ficha(id)).isNotNull();
    }

    @Test
    @DisplayName("Validaciones de la baja: motivo, detalle de «otro», fechas y versión")
    void validacionesDeLaBaja() {
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), null, null, hoy()))
                .hasMessage("Debe elegir el motivo");
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), "INVENTADO", null, hoy()))
                .hasMessage("Debe elegir el motivo");
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), "OTRO", "  ", hoy()))
                .hasMessage("Debe detallar el motivo");
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), "OTRO", "x".repeat(301), hoy()))
                .hasMessage("El detalle admite hasta 300 caracteres");
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), "FALLECIMIENTO", null, null))
                .hasMessage("Debe ingresar la fecha de baja");
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), "FALLECIMIENTO", null, hoy().plusDays(1)))
                .hasMessage("La fecha de baja no puede ser futura");
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), "FALLECIMIENTO", null,
                LocalDate.of(2000, 1, 1))).hasMessage("La fecha de baja no puede ser anterior a la afiliación");
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version() + 5, "FALLECIMIENTO", null, hoy()))
                .hasMessage(AfiliadosServicio.FICHA_CAMBIADA);
        assertThat(afiliados.ficha(id).estado()).isEqualTo("VIGENTE");
        assertThat(desafiliaciones.listar(id)).isEmpty();
    }

    @Test
    @DisplayName("Quién puede qué: Beneficios solicita pero no resuelve ni da de baja; Finanzas no hace nada")
    void permisos() {
        solicitar();
        Desafiliacion d = unica();
        long acuerdo = acuerdo(hoy().minusDays(2));
        int version = version();

        long otro = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        como("Beneficios");
        assertThat(desafiliaciones.solicitarRenuncia(otro, hoy(), "x.pdf", PDF)).isPositive();
        for (String[] perfiles : new String[][] {{"Beneficios"}, {"Finanzas"}, {"Jefe de Finanzas"}, {"Administrador"},
                {"Beneficios", "Jefe de Finanzas"}}) {
            como(perfiles);
            String quien = String.join(" + ", perfiles);
            assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(d.id(), d.version(), acuerdo, true, hoy()))
                    .as(quien).isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version, "FALLECIMIENTO", null, hoy()))
                    .as(quien).isInstanceOf(AccessDeniedException.class);
        }
        for (String perfil : new String[] {"Finanzas", "Jefe de Finanzas"}) {
            como(perfil);
            assertThatThrownBy(this::solicitar).as(perfil).isInstanceOf(AccessDeniedException.class);
        }
        como("Jefatura de Bienestar");
        assertThat(afiliados.ficha(id).estado()).isEqualTo("VIGENTE");
    }

    @Test
    @DisplayName("S-2: la Jefatura también puede registrar la solicitud de renuncia")
    void jefaturaSolicita() {
        como("Jefatura de Bienestar");

        assertThat(solicitar()).isPositive();
    }

    @Test
    @DisplayName("La Coordinación regional ve las desafiliaciones de su región, sin cambiarlas; las de otra no existen")
    void coordinacion() {
        solicitar();
        Desafiliacion d = unica();

        UsuariosDePrueba.comenzarSesion(contexto, datos.region("05"), "Coordinación regional");
        assertThat(desafiliaciones.listar(id)).hasSize(1);
        assertThatThrownBy(this::solicitar).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> desafiliaciones.darDeBaja(id, version(), "FALLECIMIENTO", null, hoy()))
                .isInstanceOf(AccessDeniedException.class);

        UsuariosDePrueba.comenzarSesion(contexto, datos.region("13"), "Coordinación regional");
        assertThatThrownBy(() -> desafiliaciones.listar(id)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> desafiliaciones.resolverRenuncia(d.id(), d.version(), null, false, null))
                .isInstanceOf(NoSuchElementException.class);
    }
}
