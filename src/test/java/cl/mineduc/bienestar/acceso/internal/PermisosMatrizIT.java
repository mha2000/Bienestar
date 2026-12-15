package cl.mineduc.bienestar.acceso.internal;

import static org.assertj.core.api.Assertions.assertThat;

import cl.mineduc.bienestar.PruebaIntegracion;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

/** La semilla de permisos coincide con la matriz 0.3 y con D-P4-2 y D-P4-5. */
@PruebaIntegracion
class PermisosMatrizIT {

    /** Matriz esperada: perfil, módulo y letras (V ver, C crear, M modificar, N anular, X aprobar, E exportar). */
    private static final Map<String, Map<String, String>> MATRIZ = Map.of(
            "Administrador", Map.ofEntries(
                    Map.entry("ACC", "VCMN"), Map.entry("CAT", "VCMN"), Map.entry("CSJ", "V"), Map.entry("AFI", "VCMN"),
                    Map.entry("CAR", "VCMN"), Map.entry("BEN", "V"), Map.entry("PAG", "V"), Map.entry("DES", "V"),
                    Map.entry("PRE", "V"), Map.entry("SEG", "V"), Map.entry("CON", "VCMN"), Map.entry("SCJ", "V"),
                    Map.entry("CER", "VCMN"), Map.entry("REP", "V")),
            "Jefatura de Bienestar", Map.ofEntries(
                    Map.entry("ACC", "VXE"), Map.entry("CAT", "VE"), Map.entry("CSJ", "VCME"), Map.entry("AFI", "VCMXE"),
                    Map.entry("CAR", "VCMXE"), Map.entry("BEN", "VCMNXE"), Map.entry("PAG", "VXE"), Map.entry("DES", "VE"),
                    Map.entry("PRE", "VCME"), Map.entry("SEG", "VE"), Map.entry("CON", "VCME"), Map.entry("CNB", "VE"),
                    Map.entry("SCJ", "VCME"), Map.entry("CER", "VCXE"), Map.entry("REP", "VE")),
            "Beneficios", Map.ofEntries(
                    Map.entry("CAT", "V"), Map.entry("CSJ", "VC"), Map.entry("AFI", "VCM"), Map.entry("CAR", "VCM"),
                    Map.entry("BEN", "VCMX"), Map.entry("PAG", "V"), Map.entry("DES", "V"), Map.entry("PRE", "VC"),
                    Map.entry("SEG", "V"), Map.entry("CON", "VC"), Map.entry("SCJ", "VC"), Map.entry("CER", "VC"),
                    Map.entry("REP", "V")),
            "Finanzas", Map.ofEntries(
                    Map.entry("CAT", "V"), Map.entry("CSJ", "V"), Map.entry("AFI", "V"), Map.entry("CAR", "V"),
                    Map.entry("BEN", "V"), Map.entry("PAG", "VCM"), Map.entry("DES", "VCM"), Map.entry("PRE", "VM"),
                    Map.entry("SEG", "VCM"), Map.entry("CON", "VM"), Map.entry("CNB", "VCM"), Map.entry("SCJ", "VM"),
                    Map.entry("CER", "V"), Map.entry("REP", "V")),
            "Jefe de Finanzas", Map.of("AFI", "VXE", "PAG", "VXE"));

    @Autowired
    PerfilRepositorio perfiles;

    @Autowired
    UsuarioRepositorio usuarioRepositorio;

    @Autowired
    CuentasDeUsuario cuentas;

    @Autowired
    PasswordEncoder codificador;

    @Autowired
    TransactionTemplate transaccion;

    @Autowired
    JdbcTemplate jdbc;

    UsuariosDePrueba usuarios;

    @BeforeEach
    void preparar() {
        usuarios = new UsuariosDePrueba(usuarioRepositorio, perfiles, codificador, transaccion, jdbc);
    }

    @Test
    @DisplayName("RF-ACC-004: la semilla de cada perfil coincide con la matriz de permisos 0.3")
    void semillaIgualALaMatriz() {
        MATRIZ.forEach((nombre, esperado) -> {
            PerfilEntidad perfil = perfiles.findByNombre(nombre).orElseThrow();
            Map<String, String> real = perfil.getPermisos().stream()
                    .collect(Collectors.toMap(PermisoModulo::moduloCodigo, PermisoModulo::letras, (a, b) -> a, TreeMap::new));
            assertThat(real).as(nombre).isEqualTo(new TreeMap<>(esperado));
            assertThat(perfil.getPermisos()).allSatisfy(p -> assertThat(p.alcance()).isEqualTo("T"));
        });
        assertThat(perfiles.findByNombre("Supervisor")).isEmpty();
        assertThat(perfiles.findByNombre("Contador")).isEmpty();
        Integer modulos = jdbc.queryForObject("select count(*) from acceso.modulo", Integer.class);
        assertThat(modulos).isEqualTo(15);
    }

    @Test
    @DisplayName("D-P6-5, RN-028: Coordinación regional con la columna COO de la matriz 0.4 y alcance por región")
    void coordinacionRegional() {
        PerfilEntidad perfil = perfiles.findByNombre("Coordinación regional").orElseThrow();
        Map<String, String> real = perfil.getPermisos().stream().collect(Collectors.toMap(PermisoModulo::moduloCodigo,
                p -> p.letras() + ":" + p.alcance(), (a, b) -> a, TreeMap::new));

        assertThat(real).isEqualTo(new TreeMap<>(Map.of("CAT", "V:T", "AFI", "V:R", "CAR", "V:R", "BEN", "V:R",
                "CON", "V:R", "SCJ", "VCM:R", "REP", "V:R")));
        assertThat(perfil.tieneAlcanceRegional()).isTrue();
        assertThat(perfiles.findByNombre("Beneficios").orElseThrow().tieneAlcanceRegional()).isFalse();
    }

    @Test
    @DisplayName("C-09: Finanzas no anula registros en ningún módulo (RN-057)")
    void finanzasSinAnular() {
        assertThat(perfiles.findByNombre("Finanzas").orElseThrow().getPermisos())
                .noneMatch(PermisoModulo::eliminar);
    }

    @Test
    @DisplayName("P-01: al ingresar, cada perfil recibe solo sus permisos de ACC")
    void autorizacionesDeAcc() {
        assertThat(autorizaciones("Administrador")).contains("PERMISO_ACC_V", "PERMISO_ACC_C", "PERMISO_ACC_M",
                "PERMISO_ACC_N").doesNotContain("PERMISO_ACC_X", "PERMISO_ACC_E");
        assertThat(autorizaciones("Jefatura de Bienestar")).contains("PERMISO_ACC_V", "PERMISO_ACC_X", "PERMISO_ACC_E")
                .doesNotContain("PERMISO_ACC_C", "PERMISO_ACC_M", "PERMISO_ACC_N");
        assertThat(autorizaciones("Beneficios")).noneMatch(a -> a.startsWith("PERMISO_ACC_"));
        assertThat(autorizaciones("Finanzas")).noneMatch(a -> a.startsWith("PERMISO_ACC_"));
        assertThat(autorizaciones("Jefe de Finanzas")).containsOnly("PERFIL_Jefe de Finanzas", "PERMISO_AFI_V",
                "PERMISO_AFI_X", "PERMISO_AFI_E", "PERMISO_PAG_V", "PERMISO_PAG_X", "PERMISO_PAG_E");
    }

    @Test
    @DisplayName("Con varios perfiles, los permisos se suman (matriz, regla 3)")
    void perfilesSeSuman() {
        UsuarioEntidad usuario = usuarios.crear("Finanzas");
        transaccion.executeWithoutResult(estado -> {
            UsuarioEntidad actual = usuarioRepositorio.findById(usuario.getId()).orElseThrow();
            actual.agregarPerfil(perfiles.findByNombre("Jefe de Finanzas").orElseThrow());
        });

        assertThat(cuentas.loadUserByUsername(usuario.getLogin()).getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("PERMISO_PAG_C", "PERMISO_PAG_X", "PERFIL_Finanzas", "PERFIL_Jefe de Finanzas");
    }

    private java.util.List<String> autorizaciones(String perfil) {
        UsuarioEntidad usuario = usuarios.crear(perfil);
        CuentaUsuario cuenta = (CuentaUsuario) cuentas.loadUserByUsername(usuario.getLogin());
        assertThat(cuenta.tiene("PERFIL_" + perfil)).isTrue();
        return cuenta.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }
}
