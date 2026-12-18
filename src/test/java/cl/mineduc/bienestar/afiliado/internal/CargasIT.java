package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.afiliado.internal.CargasServicio.Carga;
import cl.mineduc.bienestar.afiliado.internal.CargasServicio.DatosCarga;
import cl.mineduc.bienestar.afiliado.internal.CargasServicio.Prorroga;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.persona.Rut;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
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

/** Registro y corrección de cargas, con su respaldo (RF-CAR-001; RN-012, RN-032; E2-P5.1). Datos inventados. */
@PruebaIntegracion
class CargasIT {

    private static final byte[] PDF = "%PDF-1.7\n% inventado\n%%EOF".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    CargasServicio cargas;

    @Autowired
    AfiliadosServicio afiliados;

    @Autowired
    Auditoria auditoria;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private long afiliado;
    private long parentesco;

    @BeforeEach
    void preparar() {
        datos = new FichasDePrueba(jdbc);
        como(null, "Jefatura de Bienestar");
        afiliado = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        parentesco = jdbc.queryForObject("insert into catalogo.parentesco (nombre, creado_en) values (?, now()) "
                + "returning id", Long.class, "Hijo(a) " + UUID.randomUUID().toString().substring(0, 8));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    private void como(Long region, String... perfiles) {
        UsuariosDePrueba.comenzarSesion(contexto, region, perfiles);
    }

    private static LocalDate hoy() {
        return LocalDate.now(ValidadorFicha.ZONA);
    }

    private DatosCarga datos(String rut) {
        return new DatosCarga(rut, "Niña", "Inventada", "Prueba", "F", hoy().minusYears(8), parentesco,
                "REX 123/2026", hoy().minusMonths(1), hoy().plusYears(1));
    }

    private long registrar() {
        como(null, "Beneficios");
        return cargas.registrar(afiliado, datos(RutsDePrueba.nuevo().valor()), "rex.pdf", PDF);
    }

    @Test
    @DisplayName("RF-CAR-001: Beneficios registra una carga con su respaldo; queda pendiente y auditada")
    void registra() {
        long id = registrar();

        Carga carga = cargas.leer(id);
        assertThat(carga.estado()).isEqualTo("PENDIENTE");
        assertThat(carga.nombres()).isEqualTo("Niña");
        assertThat(carga.sexo()).isEqualTo("F");
        assertThat(carga.nacimiento()).isEqualTo(hoy().minusYears(8));
        assertThat(carga.rex()).isEqualTo("REX 123/2026");
        assertThat(carga.parentesco()).startsWith("Hijo(a)");
        assertThat(cargas.listar(afiliado)).extracting(Carga::id).containsExactly(id);
        assertThat(cargas.respaldo(id).contenido()).isEqualTo(PDF);
        assertThat(auditoria.buscarPorEntidad(CargasServicio.ENTIDAD, id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR");
    }

    @Test
    @DisplayName("Quién registra: Beneficios y la Jefatura; no Finanzas ni el Jefe de Finanzas")
    void quienRegistra() {
        como(null, "Jefatura de Bienestar");
        assertThat(cargas.registrar(afiliado, datos(RutsDePrueba.nuevo().valor()), "rex.pdf", PDF)).isPositive();
        for (String perfil : new String[] {"Finanzas", "Jefe de Finanzas"}) {
            como(null, perfil);
            assertThatThrownBy(() -> cargas.registrar(afiliado, datos(RutsDePrueba.nuevo().valor()), "rex.pdf", PDF))
                    .as(perfil).isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    @DisplayName("D-E2-P5-2 y 4, S-4: RUT, parentesco, REX, fechas y respaldo obligatorios, con sus mensajes")
    void validaciones() {
        como(null, "Beneficios");
        String rut = RutsDePrueba.nuevo().valor();
        DatosCarga base = datos(rut);

        assertThatThrownBy(() -> cargas.registrar(afiliado, datos("123"), "rex.pdf", PDF))
                .hasMessage("El RUT no es válido");
        assertThatThrownBy(() -> cargas.registrar(afiliado, datos(null), "rex.pdf", PDF))
                .hasMessage("El RUT no es válido");
        assertThatThrownBy(() -> cargas.registrar(afiliado, new DatosCarga(rut, " ", "I", null, "F",
                base.nacimiento(), parentesco, "R", base.inicio(), base.termino()), "rex.pdf", PDF))
                .hasMessage("Debe ingresar los nombres");
        assertThatThrownBy(() -> cargas.registrar(afiliado, new DatosCarga(rut, "N", "I", null, "X",
                base.nacimiento(), parentesco, "R", base.inicio(), base.termino()), "rex.pdf", PDF))
                .hasMessage("Debe elegir el sexo");
        assertThatThrownBy(() -> cargas.registrar(afiliado, new DatosCarga(rut, "N", "I", null, "F", null, parentesco,
                "R", base.inicio(), base.termino()), "rex.pdf", PDF)).hasMessage("Debe ingresar la fecha de nacimiento");
        assertThatThrownBy(() -> cargas.registrar(afiliado, new DatosCarga(rut, "N", "I", null, "F",
                hoy().plusDays(1), parentesco, "R", base.inicio(), base.termino()), "rex.pdf", PDF))
                .hasMessage("La fecha de nacimiento no puede ser futura");
        assertThatThrownBy(() -> cargas.registrar(afiliado, new DatosCarga(rut, "N", "I", null, "F",
                base.nacimiento(), null, "R", base.inicio(), base.termino()), "rex.pdf", PDF))
                .hasMessage("Debe elegir el parentesco");
        assertThatThrownBy(() -> cargas.registrar(afiliado, new DatosCarga(rut, "N", "I", null, "F",
                base.nacimiento(), parentesco, " ", base.inicio(), base.termino()), "rex.pdf", PDF))
                .hasMessage("Debe ingresar el número de la resolución (REX)");
        assertThatThrownBy(() -> cargas.registrar(afiliado, new DatosCarga(rut, "N", "I", null, "F",
                base.nacimiento(), parentesco, "R", base.inicio(), null), "rex.pdf", PDF))
                .hasMessage("Debe ingresar la fecha de término");
        assertThatThrownBy(() -> cargas.registrar(afiliado, new DatosCarga(rut, "N", "I", null, "F",
                base.nacimiento(), parentesco, "R", base.inicio(), base.inicio().minusDays(1)), "rex.pdf", PDF))
                .hasMessage("La fecha de término es anterior al inicio");
        assertThatThrownBy(() -> cargas.registrar(afiliado, base, "rex.pdf", null))
                .hasMessage("Debe adjuntar la resolución (REX)");
        assertThatThrownBy(() -> cargas.registrar(afiliado, base, "rex.pdf", "no es un archivo".getBytes()))
                .isInstanceOf(AfiliadoInvalidoException.class);
        jdbc.update("update catalogo.parentesco set activo = false where id = ?", parentesco);
        assertThatThrownBy(() -> cargas.registrar(afiliado, base, "rex.pdf", PDF)).hasMessage("Debe elegir el parentesco");
        assertThat(cargas.listar(afiliado)).isEmpty();
    }

    @Test
    @DisplayName("Una persona es carga de un solo afiliado a la vez y el afiliado no es carga de sí mismo (S-6)")
    void unica() {
        como(null, "Beneficios");
        Rut rut = RutsDePrueba.nuevo();
        cargas.registrar(afiliado, datos(rut.valor()), "rex.pdf", PDF);

        assertThatThrownBy(() -> cargas.registrar(afiliado, datos(rut.valor()), "rex.pdf", PDF))
                .hasMessage("Esa persona ya es carga de un afiliado");
        como(null, "Jefatura de Bienestar");
        long otro = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        como(null, "Beneficios");
        assertThatThrownBy(() -> cargas.registrar(otro, datos(rut.valor()), "rex.pdf", PDF))
                .hasMessage("Esa persona ya es carga de un afiliado");
        assertThatThrownBy(() -> cargas.registrar(afiliado, datos(afiliados.ficha(afiliado).rut().valor()), "rex.pdf", PDF))
                .hasMessage("El afiliado no puede ser carga de sí mismo");
    }

    @Test
    @DisplayName("Una carga pendiente se corrige, con control de versión; el RUT no cambia")
    void corrige() {
        long id = registrar();
        Carga antes = cargas.leer(id);
        DatosCarga nuevos = new DatosCarga(antes.rut().valor(), "Niña", "Inventada", "Prueba", "F", antes.nacimiento(),
                parentesco, "REX 999/2026", antes.inicio(), antes.termino().plusMonths(2));

        assertThatThrownBy(() -> cargas.corregir(id, antes.version() + 1, nuevos, null, null))
                .hasMessage(CargasServicio.CAMBIADA);
        cargas.corregir(id, antes.version(), nuevos, null, null);

        Carga despues = cargas.leer(id);
        assertThat(despues.rex()).isEqualTo("REX 999/2026");
        assertThat(despues.termino()).isEqualTo(antes.termino().plusMonths(2));
        assertThat(despues.estado()).isEqualTo("PENDIENTE");
        assertThat(despues.version()).isEqualTo(antes.version() + 1);
        assertThat(cargas.respaldo(id).contenido()).isEqualTo(PDF);
        assertThat(auditoria.buscarPorEntidad(CargasServicio.ENTIDAD, id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "MODIFICAR");
    }

    @Test
    @DisplayName("Una carga rechazada vuelve a pendiente al corregirla; una aprobada no cambia su vigencia (S-8)")
    void estados() {
        long rechazada = registrar();
        jdbc.update("update afiliado.beneficiario set estado = 'RECHAZADA', motivo = 'REX ilegible', "
                + "resuelta_por = 1, resuelta_en = now() where id = ?", rechazada);
        Carga carga = cargas.leer(rechazada);
        DatosCarga igual = new DatosCarga(carga.rut().valor(), "Niña", "Inventada", "Prueba", "F", carga.nacimiento(),
                parentesco, "REX nueva", carga.inicio(), carga.termino());
        cargas.corregir(rechazada, carga.version(), igual, "nueva.pdf", PDF);
        assertThat(cargas.leer(rechazada).estado()).isEqualTo("PENDIENTE");
        assertThat(cargas.leer(rechazada).motivo()).isNull();

        jdbc.update("update afiliado.beneficiario set estado = 'APROBADA', resuelta_por = 1, resuelta_en = now() "
                + "where id = ?", rechazada);
        Carga aprobada = cargas.leer(rechazada);
        assertThatThrownBy(() -> cargas.corregir(rechazada, aprobada.version(), igual, null, null))
                .hasMessageContaining("amplíela con una prórroga");
    }

    @Test
    @DisplayName("Solo se registra una carga a un afiliado vigente, y fuera de la región es como si no existiera")
    void afiliadoYAlcance() {
        como(null, "Jefatura de Bienestar");
        jdbc.update("update afiliado.afiliado set estado_afiliacion = 'DESAFILIADO' where id = ?", afiliado);
        assertThatThrownBy(() -> cargas.registrar(afiliado, datos(RutsDePrueba.nuevo().valor()), "rex.pdf", PDF))
                .hasMessage("El afiliado ya no tiene una afiliación vigente");
        jdbc.update("update afiliado.afiliado set estado_afiliacion = 'VIGENTE' where id = ?", afiliado);
        long id = registrar();

        long otraRegion = jdbc.queryForObject("select id from catalogo.region where codigo <> "
                + "(select r.codigo from catalogo.region r join catalogo.provincia p on p.region_id = r.id "
                + "join catalogo.comuna c on c.provincia_id = p.id where c.codigo = '05101') limit 1", Long.class);
        como(otraRegion, "Coordinación regional");
        assertThatThrownBy(() -> cargas.leer(id)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> cargas.listar(afiliado)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> cargas.respaldo(id)).isInstanceOf(NoSuchElementException.class);
        assertThat(List.of(id)).isNotEmpty();
    }

    private long aprobada() {
        long id = registrar();
        como(null, "Jefatura de Bienestar");
        cargas.aprobar(id, cargas.leer(id).version());
        return id;
    }

    private long prorroga(long carga, LocalDate termino) {
        como(null, "Beneficios");
        return cargas.registrarProrroga(carga, "REX 77/2026", termino, "prorroga.pdf", PDF);
    }

    @Test
    @DisplayName("RN-033: la Jefatura aprueba; quien registró, Beneficios y Finanzas no; queda auditado")
    void aprueba() {
        long id = registrar();
        int version = cargas.leer(id).version();

        for (String perfil : new String[] {"Beneficios", "Finanzas"}) {
            como(null, perfil);
            assertThatThrownBy(() -> cargas.aprobar(id, version)).as(perfil).isInstanceOf(AccessDeniedException.class);
        }
        como(null, "Jefatura de Bienestar");
        assertThatThrownBy(() -> cargas.aprobar(id, version + 5)).hasMessage(CargasServicio.CAMBIADA);
        cargas.aprobar(id, version);

        Carga carga = cargas.leer(id);
        assertThat(carga.estado()).isEqualTo("APROBADA");
        assertThat(carga.resueltaEn()).isNotNull();
        assertThatThrownBy(() -> cargas.aprobar(id, carga.version())).hasMessage("La carga ya fue resuelta");
        assertThat(auditoria.buscarPorEntidad(CargasServicio.ENTIDAD, id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "APROBAR");
    }

    @Test
    @DisplayName("RN-033: quien registró la carga no la aprueba, aunque sea la Jefatura")
    void noAprobaLaPropia() {
        como(null, "Jefatura de Bienestar");
        long id = cargas.registrar(afiliado, datos(RutsDePrueba.nuevo().valor()), "rex.pdf", PDF);
        int version = cargas.leer(id).version();
        assertThatThrownBy(() -> cargas.aprobar(id, version)).hasMessage("Quien registró la carga no puede aprobarla");
        assertThat(cargas.leer(id).estado()).isEqualTo("PENDIENTE");
    }

    @Test
    @DisplayName("Rechazar exige motivo de hasta 300 caracteres; la carga se corrige y vuelve a pendiente")
    void rechaza() {
        long id = registrar();
        int version = cargas.leer(id).version();
        como(null, "Jefatura de Bienestar");

        assertThatThrownBy(() -> cargas.rechazar(id, version, " ")).hasMessage("Debe ingresar el motivo");
        assertThatThrownBy(() -> cargas.rechazar(id, version, "x".repeat(301)))
                .hasMessage("El motivo admite hasta 300 caracteres");
        cargas.rechazar(id, version, "REX ilegible");

        Carga rechazada = cargas.leer(id);
        assertThat(rechazada.estado()).isEqualTo("RECHAZADA");
        assertThat(rechazada.motivo()).isEqualTo("REX ilegible");
        assertThat(auditoria.buscarPorEntidad(CargasServicio.ENTIDAD, id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "RECHAZAR");
        DatosCarga nuevos = new DatosCarga(rechazada.rut().valor(), "Niña", "Inventada", "Prueba", "F",
                rechazada.nacimiento(), parentesco, "REX nueva", rechazada.inicio(), rechazada.termino());
        cargas.corregir(id, rechazada.version(), nuevos, "nueva.pdf", PDF);
        assertThat(cargas.leer(id).estado()).isEqualTo("PENDIENTE");
    }

    @Test
    @DisplayName("RF-CAR-002: prórroga con REX y respaldo; vale al aprobarla y el término vigente pasa a ser el suyo")
    void prorroga() {
        long carga = aprobada();
        LocalDate original = cargas.leer(carga).termino();
        LocalDate nuevo = original.plusMonths(6);
        long id = prorroga(carga, nuevo);

        assertThat(cargas.terminoVigente(carga)).isEqualTo(original);
        Prorroga pendiente = cargas.prorrogas(carga).getFirst();
        assertThat(pendiente.estado()).isEqualTo("PENDIENTE");
        assertThat(cargas.respaldoProrroga(id).contenido()).isEqualTo(PDF);
        como(null, "Beneficios");
        assertThatThrownBy(() -> cargas.aprobarProrroga(id, pendiente.version()))
                .isInstanceOf(AccessDeniedException.class);
        como(null, "Jefatura de Bienestar");
        cargas.aprobarProrroga(id, pendiente.version());

        assertThat(cargas.terminoVigente(carga)).isEqualTo(nuevo);
        assertThat(cargas.leer(carga).termino()).isEqualTo(original);
        assertThat(auditoria.buscarPorEntidad(CargasServicio.ENTIDAD_PRORROGA, id))
                .extracting(EventoAuditoria::accion).containsExactly("CREAR", "APROBAR");
        assertThatThrownBy(() -> cargas.registrarProrroga(carga, "R", nuevo, "p.pdf", PDF))
                .hasMessage("La nueva fecha de término debe ser posterior al término vigente");
    }

    @Test
    @DisplayName("Prórroga: reglas de registro, una sola pendiente y rechazo con motivo")
    void prorrogaReglas() {
        long pendiente = registrar();
        como(null, "Beneficios");
        assertThatThrownBy(() -> cargas.registrarProrroga(pendiente, "R", hoy().plusYears(3), "p.pdf", PDF))
                .hasMessage("Solo se prorroga una carga aprobada");

        long carga = aprobada();
        LocalDate fin = cargas.leer(carga).termino();
        como(null, "Finanzas");
        assertThatThrownBy(() -> cargas.registrarProrroga(carga, "R", fin.plusDays(1), "p.pdf", PDF))
                .isInstanceOf(AccessDeniedException.class);
        como(null, "Beneficios");
        assertThatThrownBy(() -> cargas.registrarProrroga(carga, " ", fin.plusDays(1), "p.pdf", PDF))
                .hasMessage("Debe ingresar el número de la resolución (REX)");
        assertThatThrownBy(() -> cargas.registrarProrroga(carga, "R", null, "p.pdf", PDF))
                .hasMessage("Debe ingresar la nueva fecha de término");
        assertThatThrownBy(() -> cargas.registrarProrroga(carga, "R", fin, "p.pdf", PDF))
                .hasMessage("La nueva fecha de término debe ser posterior al término vigente");
        assertThatThrownBy(() -> cargas.registrarProrroga(carga, "R", fin.plusDays(1), "p.pdf", null))
                .hasMessage("Debe adjuntar la resolución (REX)");

        long id = prorroga(carga, fin.plusDays(10));
        assertThatThrownBy(() -> cargas.registrarProrroga(carga, "R2", fin.plusDays(20), "p.pdf", PDF))
                .hasMessage("La carga ya tiene una prórroga pendiente");
        int version = cargas.prorrogas(carga).getFirst().version();
        como(null, "Jefatura de Bienestar");
        assertThatThrownBy(() -> cargas.rechazarProrroga(id, version, " ")).hasMessage("Debe ingresar el motivo");
        cargas.rechazarProrroga(id, version, "REX no corresponde");
        assertThat(cargas.prorrogas(carga).getFirst().estado()).isEqualTo("RECHAZADA");
        assertThat(cargas.terminoVigente(carga)).isEqualTo(fin);
        assertThat(prorroga(carga, fin.plusDays(30))).isGreaterThan(id);
    }

    @Test
    @DisplayName("S-3: vigente solo si está aprobada y hoy cae entre inicio y término vigente")
    void vigencia() {
        long pendiente = registrar();
        assertThat(cargas.disponible(pendiente)).isFalse();

        long carga = aprobada();
        Carga c = cargas.leer(carga);
        assertThat(cargas.disponible(carga)).isTrue();
        assertThat(cargas.disponible(carga, c.inicio().minusDays(1))).isFalse();
        assertThat(cargas.disponible(carga, c.termino())).isTrue();
        assertThat(cargas.disponible(carga, c.termino().plusDays(1))).isFalse();

        long id = prorroga(carga, c.termino().plusMonths(1));
        assertThat(cargas.disponible(carga, c.termino().plusDays(1))).isFalse();
        como(null, "Jefatura de Bienestar");
        cargas.aprobarProrroga(id, cargas.prorrogas(carga).getFirst().version());
        assertThat(cargas.disponible(carga, c.termino().plusDays(1))).isTrue();
        assertThat(cargas.disponible(carga, c.termino().plusMonths(1).plusDays(1))).isFalse();

        long rechazada = registrar();
        como(null, "Jefatura de Bienestar");
        cargas.rechazar(rechazada, cargas.leer(rechazada).version(), "no");
        assertThat(cargas.disponible(rechazada)).isFalse();
        assertThat(cargas.disponible(-1)).isFalse();
    }

    @Test
    @DisplayName("S-8: los datos personales de una carga aprobada se corrigen con auditoría")
    void corrigePersona() {
        long id = aprobada();
        Carga antes = cargas.leer(id);
        como(null, "Beneficios");
        assertThatThrownBy(() -> cargas.corregirPersona(id, antes.version() + 3, "Ana", "Prueba", null, "F",
                antes.nacimiento())).hasMessage(CargasServicio.CAMBIADA);
        assertThatThrownBy(() -> cargas.corregirPersona(id, antes.version(), "Ana", "Prueba", null, "Z",
                antes.nacimiento())).hasMessage("Debe elegir el sexo");
        cargas.corregirPersona(id, antes.version(), "Ana María", "Prueba", null, "F", antes.nacimiento().minusDays(1));

        Carga despues = cargas.leer(id);
        assertThat(despues.nombres()).isEqualTo("Ana María");
        assertThat(despues.nacimiento()).isEqualTo(antes.nacimiento().minusDays(1));
        assertThat(despues.estado()).isEqualTo("APROBADA");
        assertThat(despues.rex()).isEqualTo(antes.rex());
        assertThat(despues.termino()).isEqualTo(antes.termino());
        assertThat(despues.version()).isEqualTo(antes.version() + 1);
        assertThat(auditoria.buscarPorEntidad(CargasServicio.ENTIDAD, id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "APROBAR", "MODIFICAR_PERSONA");
    }
}
