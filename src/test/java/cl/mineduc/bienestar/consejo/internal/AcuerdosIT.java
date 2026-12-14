package cl.mineduc.bienestar.consejo.internal;

import static cl.mineduc.bienestar.consejo.internal.SesionesDePrueba.anioNuevo;
import static cl.mineduc.bienestar.consejo.internal.SesionesDePrueba.formulario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.consejo.Acuerdo;
import cl.mineduc.bienestar.consejo.AcuerdoRequeridoException;
import cl.mineduc.bienestar.consejo.Acuerdos;
import cl.mineduc.bienestar.consejo.EnlaceAcuerdo;
import cl.mineduc.bienestar.consejo.EnlacesDePrueba;
import cl.mineduc.bienestar.consejo.internal.AcuerdosServicio.FichaAcuerdo;
import cl.mineduc.bienestar.consejo.internal.AcuerdosServicio.FormularioAcuerdo;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@PruebaIntegracion
@ComoUsuarioDePrueba
class AcuerdosIT {

    @Autowired
    SesionesServicio sesiones;

    @Autowired
    AcuerdosServicio servicio;

    @Autowired
    Acuerdos acuerdos;

    @Autowired
    EnlacesDePrueba enlacesDePrueba;

    @Autowired
    Auditoria auditoria;

    private static FormularioAcuerdo acuerdo(Integer numero) {
        return new FormularioAcuerdo(numero, "Reglas de beneficio", "Se aprueban los topes del año siguiente.");
    }

    @Test
    @DisplayName("RF-CSJ-001, RN-036: dada una sesión sin mayoría absoluta, cuando se registra un acuerdo, se rechaza")
    void sinQuorum() {
        long sesion = sesiones.crear(formulario(anioNuevo(), 1, 4, 2));

        assertThatThrownBy(() -> servicio.crear(sesion, acuerdo(null)))
                .isInstanceOf(ConsejoInvalidoException.class)
                .hasMessage("La sesión no tiene quórum");
        assertThat(servicio.listarPorSesion(sesion)).isEmpty();
    }

    @Test
    @DisplayName("RF-CSJ-002: registra acuerdos numerados por sesión y los audita")
    void crear() {
        int anio = anioNuevo();
        long sesion = sesiones.crear(formulario(anio, 3, 5, 3));

        long primero = servicio.crear(sesion, new FormularioAcuerdo(null, "  Parámetros ", " Texto uno. "));
        long segundo = servicio.crear(sesion, acuerdo(null));

        assertThat(servicio.listarPorSesion(sesion)).extracting(Acuerdo::numero).containsExactly(1, 2);
        Acuerdo uno = acuerdos.buscar(primero).orElseThrow();
        assertThat(uno.materia()).isEqualTo("Parámetros");
        assertThat(uno.texto()).isEqualTo("Texto uno.");
        assertThat(uno.sesion()).isEqualTo("3/" + anio);
        assertThat(uno.fechaSesion()).isEqualTo(LocalDate.of(anio, 3, 10));
        assertThat(uno.referencia()).isEqualTo("Acuerdo N.º 1 de la sesión 3/" + anio);
        assertThat(servicio.siguienteNumero(sesion)).isEqualTo(3);
        assertThat(auditoria.buscarPorEntidad("acuerdo", segundo)).singleElement()
                .satisfies(e -> assertThat(e.despues()).containsEntry("numero", 2).containsEntry("sesionId",
                        (int) sesion));
        assertThatThrownBy(() -> servicio.crear(sesion, acuerdo(2)))
                .hasMessage("Ya existe el acuerdo N.º 2 en esta sesión");
    }

    @Test
    @DisplayName("RF-CSJ-002: validaciones de número, materia y texto")
    void validaciones() {
        long sesion = sesiones.crear(formulario(anioNuevo(), 1, 3, 2));

        assertThatThrownBy(() -> servicio.crear(sesion, new FormularioAcuerdo(null, " ", "Texto")))
                .hasMessage("Debe ingresar la materia");
        assertThatThrownBy(() -> servicio.crear(sesion, new FormularioAcuerdo(null, "x".repeat(31), "Texto")))
                .hasMessage("La materia admite hasta 30 caracteres");
        assertThatThrownBy(() -> servicio.crear(sesion, new FormularioAcuerdo(null, "Materia", null)))
                .hasMessage("Debe ingresar el texto del acuerdo");
        assertThatThrownBy(() -> servicio.crear(sesion, new FormularioAcuerdo(null, "Materia", "x".repeat(4001))))
                .hasMessage("El texto admite hasta 4000 caracteres");
        assertThatThrownBy(() -> servicio.crear(sesion, acuerdo(0)))
                .hasMessage("El número de acuerdo debe estar entre 1 y 999");
        assertThatThrownBy(() -> servicio.crear(sesion, acuerdo(1000)))
                .hasMessage("El número de acuerdo debe estar entre 1 y 999");
        assertThat(servicio.listarPorSesion(sesion)).isEmpty();
    }

    @Test
    @DisplayName("D-P5-4: modificar un acuerdo audita los valores anterior y nuevo")
    void actualizar() {
        long sesion = sesiones.crear(formulario(anioNuevo(), 1, 3, 2));
        long id = servicio.crear(sesion, acuerdo(1));
        long otro = servicio.crear(sesion, acuerdo(2));

        servicio.actualizar(id, new FormularioAcuerdo(5, "Préstamos", "Texto corregido."));
        servicio.actualizar(id, new FormularioAcuerdo(5, "Préstamos", "Texto corregido."));

        assertThat(acuerdos.buscar(id).orElseThrow().numero()).isEqualTo(5);
        assertThat(auditoria.buscarPorEntidad("acuerdo", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "MODIFICAR");
        assertThat(auditoria.buscarPorEntidad("acuerdo", id).get(1).antes()).containsEntry("materia",
                "Reglas de beneficio");
        assertThatThrownBy(() -> servicio.actualizar(otro, acuerdo(5)))
                .hasMessage("Ya existe el acuerdo N.º 5 en esta sesión");
        assertThatThrownBy(() -> servicio.ficha(-1)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("S-2: una sesión con acuerdos no puede quedar sin quórum")
    void conservaQuorum() {
        int anio = anioNuevo();
        long sesion = sesiones.crear(formulario(anio, 1, 5, 3));
        servicio.crear(sesion, acuerdo(null));

        assertThatThrownBy(() -> sesiones.actualizar(sesion, formulario(anio, 1, 5, 2)))
                .hasMessage("La sesión tiene acuerdos y no puede quedar sin quórum");
        sesiones.actualizar(sesion, formulario(anio, 1, 5, 4));
        assertThat(sesiones.buscar(sesion).asistentes()).isEqualTo(4);
    }

    @Test
    @DisplayName("RF-CSJ-002: dado un tope aprobado por un acuerdo, cuando se consulta el acuerdo, muestra el tope y su sesión")
    void enlaces() {
        int anio = anioNuevo();
        long sesion = sesiones.crear(formulario(anio, 7, 3, 2));
        long id = servicio.crear(sesion, acuerdo(null));
        EnlaceAcuerdo tope = new EnlaceAcuerdo("Regla de beneficio", "Tope anual: $ 340.000", null);
        enlacesDePrueba.citar(id, tope);

        FichaAcuerdo ficha = servicio.ficha(id);

        assertThat(ficha.enlaces()).containsExactly(tope);
        assertThat(ficha.acuerdo().sesion()).isEqualTo("7/" + anio);
        assertThat(servicio.ficha(servicio.crear(sesion, acuerdo(null))).enlaces()).isEmpty();
    }

    @Test
    @DisplayName("RN-037: otro módulo exige el acuerdo que respalda su registro")
    void exigir() {
        long id = servicio.crear(sesiones.crear(formulario(anioNuevo(), 1, 1, 1)), acuerdo(null));

        assertThat(acuerdos.exigir(id).id()).isEqualTo(id);
        assertThatThrownBy(() -> acuerdos.exigir(null))
                .isInstanceOf(AcuerdoRequeridoException.class)
                .hasMessage("Debe indicar el acuerdo del Consejo");
        assertThatThrownBy(() -> acuerdos.exigir(-1L))
                .isInstanceOf(AcuerdoRequeridoException.class)
                .hasMessage("El acuerdo indicado no existe");
    }
}
