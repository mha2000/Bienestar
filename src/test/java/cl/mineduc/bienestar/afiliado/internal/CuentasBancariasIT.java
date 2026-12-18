package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.afiliado.internal.CuentasBancariasServicio.Cuenta;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

/** Cuenta bancaria del afiliado (RF-AFI-006; RN-040, RN-046, RN-055; E2-P4.2). Datos inventados. */
@PruebaIntegracion
class CuentasBancariasIT {

    private static final String NUMERO = "123456789012";

    @Autowired
    CuentasBancariasServicio cuentas;

    @Autowired
    AfiliadosServicio afiliados;

    @Autowired
    Auditoria auditoria;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private long afiliado;
    private long banco;

    @BeforeEach
    void preparar() {
        FichasDePrueba datos = new FichasDePrueba(jdbc);
        como(null, "Jefatura de Bienestar");
        afiliado = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
        banco = jdbc.queryForObject("select id from catalogo.banco where codigo = '001'", Long.class);
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
        jdbc.update("update catalogo.banco set activo = true");
    }

    private void como(Long region, String... perfiles) {
        UsuariosDePrueba.comenzarSesion(contexto, region, perfiles);
    }

    private long registrar() {
        como(null, "Finanzas");
        return cuentas.registrar(afiliado, banco, "CORRIENTE", NUMERO);
    }

    private int version(long id) {
        return cuentas.listar(afiliado).stream().filter(c -> c.id() == id).findFirst().orElseThrow().version();
    }

    @Test
    @DisplayName("RN-055, S-2: Finanzas registra una cuenta; queda pendiente y no está en uso")
    void registra() {
        long id = registrar();

        List<Cuenta> lista = cuentas.listar(afiliado);
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).estado()).isEqualTo("PENDIENTE");
        assertThat(lista.get(0).banco()).isEqualTo("Banco de Chile");
        assertThat(lista.get(0).numero()).isEqualTo(NUMERO);
        assertThat(cuentas.enUso(afiliado)).isEmpty();
        assertThat(auditoria.buscarPorEntidad("afiliado", afiliado)).isNotEmpty();
        assertThat(auditoria.buscarPorEntidad(CuentasBancariasServicio.ENTIDAD, id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR");
    }

    @Test
    @DisplayName("S-5: el número va completo para Finanzas y enmascarado para los demás, y la auditoría no lo guarda")
    void mascara() {
        long id = registrar();

        como(null, "Jefatura de Bienestar");
        assertThat(cuentas.listar(afiliado).get(0).numero()).isEqualTo("••••••••9012");
        como(null, "Jefe de Finanzas");
        assertThat(cuentas.listar(afiliado).get(0).numero()).isEqualTo(NUMERO);
        assertThat(auditoria.buscarPorEntidad(CuentasBancariasServicio.ENTIDAD, id).toString())
                .doesNotContain(NUMERO).contains("9012");
    }

    @Test
    @DisplayName("S-2: registran Finanzas y la Jefatura; no Beneficios ni la Coordinación regional")
    void quienRegistra() {
        como(null, "Jefatura de Bienestar");
        assertThat(cuentas.registrar(afiliado, banco, "VISTA", NUMERO)).isPositive();

        como(null, "Beneficios");
        assertThatThrownBy(() -> cuentas.registrar(afiliado, banco, "VISTA", "987654321"))
                .isInstanceOf(AccessDeniedException.class);
        como(null, "Jefe de Finanzas");
        assertThatThrownBy(() -> cuentas.registrar(afiliado, banco, "VISTA", "987654321"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("RN-046, S-3: el Jefe de Finanzas la aprueba y queda en uso; la anterior queda reemplazada")
    void aprueba() {
        long primera = registrar();
        como(null, "Jefe de Finanzas");
        cuentas.aprobar(primera, version(primera));
        assertThat(cuentas.enUso(afiliado)).get().extracting(Cuenta::id).isEqualTo(primera);

        como(null, "Finanzas");
        long segunda = cuentas.registrar(afiliado, banco, "AHORRO", "555555555");
        assertThat(cuentas.enUso(afiliado)).get().extracting(Cuenta::id).isEqualTo(primera);
        como(null, "Jefe de Finanzas");
        cuentas.aprobar(segunda, version(segunda));

        assertThat(cuentas.enUso(afiliado)).get().extracting(Cuenta::id).isEqualTo(segunda);
        assertThat(cuentas.listar(afiliado)).extracting(Cuenta::estado).containsExactly("APROBADA", "REEMPLAZADA");
        assertThat(auditoria.buscarPorEntidad(CuentasBancariasServicio.ENTIDAD, segunda))
                .extracting(EventoAuditoria::accion).contains("APROBAR");
    }

    @Test
    @DisplayName("RN-040: una cuenta rechazada, con motivo, no queda en uso y se puede registrar otra")
    void rechaza() {
        long id = registrar();
        como(null, "Jefe de Finanzas");
        assertThatThrownBy(() -> cuentas.rechazar(id, version(id), " ")).hasMessage("Debe ingresar el motivo");
        assertThatThrownBy(() -> cuentas.rechazar(id, version(id), "x".repeat(301)))
                .hasMessage("El motivo admite hasta 300 caracteres");

        cuentas.rechazar(id, version(id), "El número no coincide con la cartola");

        Cuenta rechazada = cuentas.listar(afiliado).get(0);
        assertThat(rechazada.estado()).isEqualTo("RECHAZADA");
        assertThat(rechazada.motivo()).isEqualTo("El número no coincide con la cartola");
        assertThat(cuentas.enUso(afiliado)).isEmpty();
        como(null, "Finanzas");
        assertThat(cuentas.registrar(afiliado, banco, "CORRIENTE", NUMERO)).isPositive();
    }

    @Test
    @DisplayName("S-3: solo el Jefe de Finanzas aprueba y no quien la registró")
    void quienAprueba() {
        long id = registrar();

        for (String perfil : new String[] {"Finanzas", "Jefatura de Bienestar", "Beneficios"}) {
            como(null, perfil);
            assertThatThrownBy(() -> cuentas.aprobar(id, version(id))).as(perfil)
                    .isInstanceOf(AccessDeniedException.class);
        }
        como(null, "Jefe de Finanzas");
        cuentas.aprobar(id, version(id));
        como(null, "Finanzas", "Jefe de Finanzas");
        long propia = cuentas.registrar(afiliado, banco, "VISTA", "777777777");
        assertThatThrownBy(() -> cuentas.aprobar(propia, version(propia)))
                .hasMessage("Quien registró la cuenta no puede aprobarla");
    }

    @Test
    @DisplayName("Una cuenta resuelta no se resuelve otra vez y la versión se comprueba")
    void resuelta() {
        long id = registrar();
        como(null, "Jefe de Finanzas");
        int version = version(id);
        assertThatThrownBy(() -> cuentas.aprobar(id, version + 1))
                .hasMessage(CuentasBancariasServicio.CAMBIADA);
        cuentas.aprobar(id, version);
        assertThatThrownBy(() -> cuentas.aprobar(id, version + 1)).hasMessage("La cuenta ya fue resuelta");
        assertThatThrownBy(() -> cuentas.rechazar(id, version + 1, "Motivo")).hasMessage("La cuenta ya fue resuelta");
    }

    @Test
    @DisplayName("S-7: valida banco activo, tipo, formato del número, cuenta repetida y una sola pendiente")
    void validaciones() {
        como(null, "Finanzas");
        assertThatThrownBy(() -> cuentas.registrar(afiliado, null, "VISTA", NUMERO)).hasMessage("Debe elegir el banco");
        assertThatThrownBy(() -> cuentas.registrar(afiliado, 0L, "VISTA", NUMERO)).hasMessage("Debe elegir el banco");
        assertThatThrownBy(() -> cuentas.registrar(afiliado, banco, "OTRA", NUMERO))
                .hasMessage("Debe elegir el tipo de cuenta");
        assertThatThrownBy(() -> cuentas.registrar(afiliado, banco, null, NUMERO))
                .hasMessage("Debe elegir el tipo de cuenta");
        for (String malo : new String[] {null, "", "12345", "1".repeat(21), "12345A78", "12 34"}) {
            assertThatThrownBy(() -> cuentas.registrar(afiliado, banco, "VISTA", malo)).as(String.valueOf(malo))
                    .hasMessage("El número de cuenta debe tener de 6 a 20 dígitos");
        }
        jdbc.update("update catalogo.banco set activo = false where id = ?", banco);
        assertThatThrownBy(() -> cuentas.registrar(afiliado, banco, "VISTA", NUMERO)).hasMessage("Debe elegir el banco");
        jdbc.update("update catalogo.banco set activo = true where id = ?", banco);

        cuentas.registrar(afiliado, banco, "VISTA", "123-456 789");
        assertThat(cuentas.listar(afiliado).get(0).numero()).isEqualTo("123456789");
        assertThatThrownBy(() -> cuentas.registrar(afiliado, banco, "VISTA", "123456789"))
                .hasMessage("Esa cuenta ya está registrada para el afiliado");
        assertThatThrownBy(() -> cuentas.registrar(afiliado, banco, "AHORRO", "999999999"))
                .hasMessage("El afiliado ya tiene una cuenta pendiente de aprobación");
    }

    @Test
    @DisplayName("La cuenta en uso no se puede registrar otra vez")
    void igualALaEnUso() {
        long id = registrar();
        como(null, "Jefe de Finanzas");
        cuentas.aprobar(id, version(id));
        como(null, "Finanzas");
        assertThatThrownBy(() -> cuentas.registrar(afiliado, banco, "CORRIENTE", NUMERO))
                .hasMessage("Esa cuenta ya está registrada para el afiliado");
    }
}
