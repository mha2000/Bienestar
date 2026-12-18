package cl.mineduc.bienestar.afiliado.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.acceso.internal.UsuariosDePrueba;
import cl.mineduc.bienestar.afiliado.internal.EstadosServicio.Cambio;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.persona.RutsDePrueba;
import java.util.List;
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

/** Morosidad manual, habilitación e historial (RF-AFI-003; RN-003, RN-005; D-E2-2; E2-P3.1). Datos inventados. */
@PruebaIntegracion
class EstadosIT {

    @Autowired
    EstadosServicio estados;

    @Autowired
    AfiliadosServicio afiliados;

    @Autowired
    Auditoria auditoria;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcTemplate jdbc;

    private FichasDePrueba datos;
    private long id;

    @BeforeEach
    void preparar() {
        datos = new FichasDePrueba(jdbc);
        como(null, "Jefatura de Bienestar");
        id = afiliados.registrarExistente(RutsDePrueba.nuevo(), datos.ficha(datos.unidad("05101")));
    }

    @AfterEach
    void salir() {
        SecurityContextHolder.clearContext();
    }

    private void como(Long region, String... perfiles) {
        UsuariosDePrueba.comenzarSesion(contexto, region, perfiles);
    }

    private int version() {
        return afiliados.ficha(id).version();
    }

    @Test
    @DisplayName("RN-003: un afiliado vigente y sin morosidad está habilitado; si no, no")
    void regla() {
        assertThat(EstadosServicio.habilitado("VIGENTE", false)).isTrue();
        assertThat(EstadosServicio.habilitado("VIGENTE", true)).isFalse();
        for (String estado : new String[] {"RENUNCIADO", "FALLECIDO", "DESAFILIADO"}) {
            assertThat(EstadosServicio.habilitado(estado, false)).as(estado).isFalse();
        }
    }

    @Test
    @DisplayName("RF-AFI-003, RN-005: marcada la morosidad queda no habilitado, y al quitarla vuelve a estarlo")
    void marcarYQuitar() {
        assertThat(afiliados.ficha(id).habilitado()).isTrue();

        estados.cambiarMorosidad(id, version(), true, "Cuota social impaga");
        Ficha moroso = afiliados.ficha(id);
        assertThat(moroso.moroso()).isTrue();
        assertThat(moroso.habilitado()).isFalse();

        estados.cambiarMorosidad(id, version(), false, "Regularizó el pago");
        Ficha al_dia = afiliados.ficha(id);
        assertThat(al_dia.moroso()).isFalse();
        assertThat(al_dia.habilitado()).isTrue();
    }

    @Test
    @DisplayName("Cada cambio deja su historial, con motivo, y su evento de auditoría")
    void historial() {
        estados.cambiarMorosidad(id, version(), true, "Cuota social impaga");
        estados.cambiarMorosidad(id, version(), false, "Regularizó el pago");

        List<Cambio> cambios = estados.historial(id);
        assertThat(cambios).hasSize(4);
        assertThat(cambios).extracting(Cambio::atributo)
                .containsExactly("HABILITACION", "MOROSIDAD", "HABILITACION", "MOROSIDAD");
        Cambio ultimoDeMorosidad = cambios.get(1);
        assertThat(ultimoDeMorosidad.anterior()).isEqualTo("SI");
        assertThat(ultimoDeMorosidad.nuevo()).isEqualTo("NO");
        assertThat(ultimoDeMorosidad.motivo()).isEqualTo("Regularizó el pago");
        assertThat(cambios.get(0).motivo()).isEqualTo("Se quitó la morosidad");
        assertThat(cambios.get(3).motivo()).isEqualTo("Cuota social impaga");
        assertThat(auditoria.buscarPorEntidad("afiliado", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "MODIFICAR", "MODIFICAR");
    }

    @Test
    @DisplayName("Siempre con motivo, de hasta 300 caracteres")
    void motivo() {
        assertThatThrownBy(() -> estados.cambiarMorosidad(id, version(), true, "  "))
                .hasMessage("Debe ingresar el motivo");
        assertThatThrownBy(() -> estados.cambiarMorosidad(id, version(), true, null))
                .hasMessage("Debe ingresar el motivo");
        assertThatThrownBy(() -> estados.cambiarMorosidad(id, version(), true, "x".repeat(301)))
                .hasMessage("El motivo admite hasta 300 caracteres");
        assertThat(afiliados.ficha(id).moroso()).isFalse();
        assertThat(estados.historial(id)).isEmpty();
    }

    @Test
    @DisplayName("No hay cambio si ya está en ese estado")
    void sinCambio() {
        assertThatThrownBy(() -> estados.cambiarMorosidad(id, version(), false, "Motivo"))
                .hasMessage("El afiliado no está marcado como moroso");
        estados.cambiarMorosidad(id, version(), true, "Motivo");
        assertThatThrownBy(() -> estados.cambiarMorosidad(id, version(), true, "Motivo"))
                .hasMessage("El afiliado ya está marcado como moroso");
    }

    @Test
    @DisplayName("Solo se cambia la morosidad de una afiliación vigente")
    void soloVigente() {
        jdbc.update("update afiliado.afiliado set estado_afiliacion = 'RENUNCIADO', habilitado = false where id = ?", id);

        assertThatThrownBy(() -> estados.cambiarMorosidad(id, version(), true, "Motivo"))
                .hasMessage("Solo se cambia la morosidad de una afiliación vigente");
    }

    @Test
    @DisplayName("Nadie cambia la morosidad sobre una versión distinta de la que leyó")
    void versionAntigua() {
        int leida = version();
        estados.cambiarMorosidad(id, leida, true, "Motivo");

        assertThatThrownBy(() -> estados.cambiarMorosidad(id, leida, false, "Motivo"))
                .hasMessage(AfiliadosServicio.FICHA_CAMBIADA);
    }

    @Test
    @DisplayName("Solo la Jefatura (modificar y aprobar con un mismo perfil) cambia la morosidad")
    void permisos() {
        int version = version();
        for (String[] perfiles : new String[][] {{"Beneficios"}, {"Finanzas"}, {"Jefe de Finanzas"}, {"Administrador"},
                {"Beneficios", "Jefe de Finanzas"}}) {
            como(null, perfiles);
            assertThatThrownBy(() -> estados.cambiarMorosidad(id, version, true, "Motivo"))
                    .as(String.join(" + ", perfiles)).isInstanceOf(AccessDeniedException.class);
        }
        como(null, "Jefatura de Bienestar");
        assertThat(afiliados.ficha(id).moroso()).isFalse();
    }

    @Test
    @DisplayName("La Coordinación regional ve el historial de su región, sin cambiarlo; el de otra región no existe")
    void coordinacion() {
        estados.cambiarMorosidad(id, version(), true, "Motivo");

        como(datos.region("05"), "Coordinación regional");
        assertThat(estados.historial(id)).hasSize(2);
        assertThatThrownBy(() -> estados.cambiarMorosidad(id, version(), false, "Motivo"))
                .isInstanceOf(AccessDeniedException.class);

        como(datos.region("13"), "Coordinación regional");
        assertThatThrownBy(() -> estados.historial(id)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> estados.cambiarMorosidad(id, 0, false, "Motivo"))
                .isInstanceOf(NoSuchElementException.class);
    }
}
