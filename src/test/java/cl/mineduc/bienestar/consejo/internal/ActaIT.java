package cl.mineduc.bienestar.consejo.internal;

import static cl.mineduc.bienestar.consejo.internal.SesionesDePrueba.anioNuevo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.consejo.TipoSesion;
import cl.mineduc.bienestar.consejo.internal.ActasServicio.OpcionSesion;
import cl.mineduc.bienestar.consejo.internal.SesionesServicio.FormularioSesion;
import cl.mineduc.bienestar.documento.DocumentoGuardado;
import cl.mineduc.bienestar.documento.Documentos;
import cl.mineduc.bienestar.documento.internal.ArchivosDePrueba;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@PruebaIntegracion
@ComoUsuarioDePrueba
class ActaIT {

    @Autowired
    SesionesServicio sesiones;

    @Autowired
    ActasServicio actas;

    @Autowired
    Documentos documentos;

    @Autowired
    Auditoria auditoria;

    private long sesion(int anio, int mes, int asistentes) {
        return sesiones.crear(new FormularioSesion(LocalDate.of(anio, mes, 1), null, TipoSesion.ORDINARIA,
                SesionesDePrueba.integrantes(5, asistentes)));
    }

    @Test
    @DisplayName("RF-CSJ-001: adjunta el acta firmada, la descarga y la reemplaza dejando la anterior eliminada (S-3)")
    void adjuntarYReemplazar() {
        long id = sesion(anioNuevo(), 3, 3);
        assertThat(actas.acta(id)).isEmpty();
        assertThatThrownBy(() -> actas.descargar(id)).isInstanceOf(NoSuchElementException.class);

        DocumentoGuardado primera = actas.adjuntar(id, "acta-1.pdf", ArchivosDePrueba.pdf("Acta uno"));
        assertThat(primera.tipo()).isEqualTo("ACTA_CONSEJO");
        assertThat(primera.entidad()).isEqualTo("sesion");
        assertThat(sesiones.buscar(id).actaDocumentoId()).isEqualTo(primera.id());
        assertThat(actas.descargar(id).contenido()).isEqualTo(ArchivosDePrueba.pdf("Acta uno"));

        DocumentoGuardado segunda = actas.adjuntar(id, " acta-1-corregida.png ", ArchivosDePrueba.png());

        assertThat(actas.acta(id)).get().extracting(DocumentoGuardado::nombre).isEqualTo("acta-1-corregida.png");
        assertThat(documentos.buscar(primera.id())).isEmpty();
        assertThat(documentos.listarPorEntidad("sesion", id)).extracting(DocumentoGuardado::id)
                .containsExactly(segunda.id());
        assertThat(auditoria.buscarPorEntidad("sesion", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "ADJUNTAR_ACTA", "ADJUNTAR_ACTA");
    }

    @Test
    @DisplayName("D-P2-2: el acta debe ser PDF, JPEG o PNG; si no, se rechaza sin cambiar la sesión")
    void archivoNoValido() {
        long id = sesion(anioNuevo(), 3, 3);

        assertThatThrownBy(() -> actas.adjuntar(id, "acta.txt", ArchivosDePrueba.texto()))
                .isInstanceOf(ConsejoInvalidoException.class)
                .satisfies(e -> assertThat(((ConsejoInvalidoException) e).campo()).isEqualTo("acta"));
        assertThatThrownBy(() -> actas.adjuntar(id, null, null)).isInstanceOf(ConsejoInvalidoException.class);
        assertThat(sesiones.buscar(id).actaDocumentoId()).isNull();
    }

    @Test
    @DisplayName("RN-036: el acta se aprueba en una sesión posterior con quórum, con el acta adjunta (S-3)")
    void aprobar() {
        int anio = anioNuevo();
        long marzo = sesion(anio, 3, 3);
        long febrero = sesion(anio, 2, 3);
        long abrilSinQuorum = sesion(anio, 4, 2);
        long mayo = sesion(anio, 5, 3);
        long junio = sesion(anio, 6, 4);

        assertThatThrownBy(() -> actas.aprobar(marzo, mayo))
                .hasMessage("Adjunte el acta firmada antes de registrar su aprobación");
        actas.adjuntar(marzo, "acta.pdf", ArchivosDePrueba.pdf("Acta"));
        for (Long invalida : new Long[] {null, marzo, febrero, abrilSinQuorum, -1L}) {
            assertThatThrownBy(() -> actas.aprobar(marzo, invalida))
                    .hasMessage("El acta se aprueba en una sesión posterior con quórum");
        }
        assertThat(actas.sesionesQuePuedenAprobar(marzo)).extracting(OpcionSesion::id).containsExactly(mayo, junio);
        assertThat(actas.sesionesQuePuedenAprobar(marzo).get(0).nombre())
                .isEqualTo("Sesión 4/" + anio + " (01-05-" + anio + ")");

        actas.aprobar(marzo, mayo);
        actas.aprobar(marzo, mayo);
        actas.aprobar(marzo, junio);

        assertThat(sesiones.buscar(marzo).aprobadaEnSesionId()).isEqualTo(junio);
        assertThat(auditoria.buscarPorEntidad("sesion", marzo)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "ADJUNTAR_ACTA", "APROBAR_ACTA", "APROBAR_ACTA");
    }
}
