package cl.mineduc.bienestar.consejo.internal;

import static cl.mineduc.bienestar.consejo.internal.SesionesDePrueba.anioNuevo;
import static cl.mineduc.bienestar.consejo.internal.SesionesDePrueba.formulario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.ConfiguracionPruebas;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.consejo.TipoSesion;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FichaSesion;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FilaIntegrante;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FormularioSesion;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@PruebaIntegracion
@ComoUsuarioDePrueba
class SesionesIT {

    @Autowired
    SesionesServicio sesiones;

    @Autowired
    Auditoria auditoria;

    @Test
    @DisplayName("RF-CSJ-001: registra la sesión con integrantes y asistencia; cuenta asistentes y quórum (RN-036)")
    void crear() {
        int anio = anioNuevo();
        List<FilaIntegrante> filas = List.of(
                new FilaIntegrante("  Integrante Uno ", "Jefatura de Bienestar", true),
                new FilaIntegrante("", " ", false),
                new FilaIntegrante("Integrante Dos", null, true),
                new FilaIntegrante("Integrante Tres", "Representante de los afiliados", false));

        long id = sesiones.crear(new FormularioSesion(LocalDate.of(anio, 5, 20), null, TipoSesion.EXTRAORDINARIA,
                filas));

        FichaSesion sesion = sesiones.buscar(id);
        assertThat(sesion.anio()).isEqualTo(anio);
        assertThat(sesion.numero()).isEqualTo(1);
        assertThat(sesion.nombreCorto()).isEqualTo("1/" + anio);
        assertThat(sesion.tipo()).isEqualTo(TipoSesion.EXTRAORDINARIA);
        assertThat(sesion.integrantes()).extracting(FilaIntegrante::nombre)
                .containsExactly("Integrante Uno", "Integrante Dos", "Integrante Tres");
        assertThat(sesion.cantidadIntegrantes()).isEqualTo(3);
        assertThat(sesion.asistentes()).isEqualTo(2);
        assertThat(sesion.quorum()).isTrue();
        assertThat(auditoria.buscarPorEntidad("sesion", id)).singleElement().satisfies(e -> {
            assertThat(e.accion()).isEqualTo("CREAR");
            assertThat(e.usuarioId()).isEqualTo(ConfiguracionPruebas.USUARIO_PRUEBA);
            assertThat(e.despues()).containsEntry("asistentes", 2).containsKey("nomina");
        });
    }

    @Test
    @DisplayName("RF-CSJ-001, S-1: número único por año; sin número se usa el siguiente del año")
    void numeroPorAnio() {
        int anio = anioNuevo();
        assertThat(sesiones.siguienteNumero(anio)).isEqualTo(1);
        sesiones.crear(formulario(anio, 4, 3, 2));

        assertThat(sesiones.siguienteNumero(anio)).isEqualTo(5);
        assertThat(sesiones.buscar(sesiones.crear(formulario(anio, null, 3, 2))).numero()).isEqualTo(5);
        assertThatThrownBy(() -> sesiones.crear(formulario(anio, 4, 3, 2)))
                .isInstanceOf(ConsejoInvalidoException.class)
                .hasMessage("Ya existe la sesión N.º 4 de " + anio);
        assertThatThrownBy(() -> sesiones.crear(formulario(anio, 0, 3, 2)))
                .hasMessage("El número de sesión debe ser mayor que cero");
        assertThat(sesiones.buscar(sesiones.crear(formulario(anioNuevo(), 4, 3, 2))).numero()).isEqualTo(4);
    }

    @Test
    @DisplayName("RF-CSJ-001: validaciones de fecha, tipo e integrantes")
    void validaciones() {
        int anio = anioNuevo();
        LocalDate fecha = LocalDate.of(anio, 1, 15);
        List<FilaIntegrante> uno = SesionesDePrueba.integrantes(1, 1);

        assertThatThrownBy(() -> sesiones.crear(new FormularioSesion(null, null, TipoSesion.ORDINARIA, uno)))
                .hasMessage("Debe ingresar la fecha de la sesión")
                .satisfies(e -> assertThat(((ConsejoInvalidoException) e).campo()).isEqualTo("fecha"));
        assertThatThrownBy(() -> sesiones.crear(new FormularioSesion(fecha, null, null, uno)))
                .hasMessage("Debe indicar el tipo de sesión");
        assertThatThrownBy(() -> sesiones.crear(new FormularioSesion(fecha, null, TipoSesion.ORDINARIA, null)))
                .hasMessage("Debe registrar al menos un integrante");
        assertThatThrownBy(() -> sesiones.crear(new FormularioSesion(fecha, null, TipoSesion.ORDINARIA,
                List.of(new FilaIntegrante(" ", "Representación", true)))))
                .hasMessage("Debe ingresar el nombre del integrante");
        assertThatThrownBy(() -> sesiones.crear(new FormularioSesion(fecha, null, TipoSesion.ORDINARIA,
                List.of(new FilaIntegrante("x".repeat(121), null, true)))))
                .hasMessage("El nombre del integrante admite hasta 120 caracteres");
        assertThatThrownBy(() -> sesiones.crear(new FormularioSesion(fecha, null, TipoSesion.ORDINARIA,
                List.of(new FilaIntegrante("Integrante", "x".repeat(81), true)))))
                .hasMessage("La representación admite hasta 80 caracteres");
        assertThatThrownBy(() -> sesiones.crear(new FormularioSesion(fecha, null, TipoSesion.ORDINARIA,
                SesionesDePrueba.integrantes(51, 30))))
                .hasMessage("La sesión admite hasta 50 integrantes");
        assertThat(sesiones.siguienteNumero(anio)).isEqualTo(1);
    }

    @Test
    @DisplayName("D-P5-4, RF-ACC-005: modificar la sesión audita los valores anterior y nuevo; sin cambios no audita")
    void actualizar() {
        int anio = anioNuevo();
        long id = sesiones.crear(formulario(anio, 1, 4, 2));
        assertThat(sesiones.buscar(id).quorum()).isFalse();

        sesiones.actualizar(id, formulario(anio, 2, 4, 3));
        sesiones.actualizar(id, formulario(anio, 2, 4, 3));

        FichaSesion sesion = sesiones.buscar(id);
        assertThat(sesion.numero()).isEqualTo(2);
        assertThat(sesion.asistentes()).isEqualTo(3);
        assertThat(sesion.quorum()).isTrue();
        List<EventoAuditoria> eventos = auditoria.buscarPorEntidad("sesion", id);
        assertThat(eventos).extracting(EventoAuditoria::accion).containsExactly("CREAR", "MODIFICAR");
        Map<String, Object> antes = eventos.get(1).antes();
        assertThat(antes).containsEntry("numero", 1).containsEntry("asistentes", 2);
        assertThat(eventos.get(1).despues()).containsEntry("numero", 2).containsEntry("asistentes", 3);

        sesiones.actualizar(id, formulario(anio, null, 4, 3));
        assertThat(sesiones.buscar(id).numero()).as("sin número conserva el actual").isEqualTo(2);
        long otra = sesiones.crear(formulario(anio, 1, 3, 2));
        assertThatThrownBy(() -> sesiones.actualizar(otra, formulario(anio, 2, 3, 2)))
                .hasMessage("Ya existe la sesión N.º 2 de " + anio);
        assertThatThrownBy(() -> sesiones.buscar(-1)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("S-5: una sesión nueva parte con los integrantes de la más reciente, sin asistencia")
    void integrantesPropuestos() {
        int anio = anioNuevo() + 1000;
        sesiones.crear(formulario(anio, 1, 3, 3));

        assertThat(sesiones.integrantesPropuestos())
                .hasSize(3)
                .allSatisfy(f -> assertThat(f.asistio()).isFalse())
                .extracting(FilaIntegrante::nombre)
                .containsExactly("Integrante Inventado 1", "Integrante Inventado 2", "Integrante Inventado 3");
    }
}
