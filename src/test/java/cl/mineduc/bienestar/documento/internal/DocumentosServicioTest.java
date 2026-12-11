package cl.mineduc.bienestar.documento.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.UsuarioActual;
import cl.mineduc.bienestar.documento.NuevoDocumento;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.util.unit.DataSize;

class DocumentosServicioTest {

    private final DocumentoRepositorio repositorio = mock(DocumentoRepositorio.class);
    private final AlmacenArchivos almacen = mock(AlmacenArchivos.class);
    private final Auditoria auditoria = mock(Auditoria.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<UsuarioActual> usuarioActual = mock(ObjectProvider.class);

    private final DocumentosServicio servicio = new DocumentosServicio(repositorio, almacen,
            new ValidadorArchivo(DataSize.ofMegabytes(10), List.of(ValidadorArchivo.PDF)), auditoria, usuarioActual);

    private final NuevoDocumento datos = new NuevoDocumento("ACTA_CONSEJO", "acta.pdf", "sesion", 1L);

    @Test
    @DisplayName("Sin usuario identificado no se guarda, lee ni elimina nada")
    void exigeUsuario() {
        when(usuarioActual.getIfAvailable()).thenReturn(null);

        assertThatIllegalStateException().isThrownBy(() -> servicio.guardar(datos, ArchivosDePrueba.pdf("x")));
        assertThatIllegalStateException().isThrownBy(() -> servicio.leerContenido(1L));
        assertThatIllegalStateException().isThrownBy(() -> servicio.eliminar(1L));

        when(usuarioActual.getIfAvailable()).thenReturn(Optional::empty);
        assertThatIllegalStateException().isThrownBy(() -> servicio.eliminar(1L));

        verifyNoInteractions(almacen, repositorio, auditoria);
    }

    @Test
    @DisplayName("La huella es el SHA-256 del contenido en hexadecimal")
    void huellaSha256() {
        assertThat(DocumentosServicio.huella("abc".getBytes()))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    @DisplayName("RF-CSJ-001: tipo, nombre y entidad son obligatorios y con largo máximo")
    void validaDatos() {
        assertThatIllegalArgumentException().isThrownBy(() -> new NuevoDocumento(" ", "a.pdf", "sesion", 1L));
        assertThatIllegalArgumentException().isThrownBy(() -> new NuevoDocumento("ACTA", null, "sesion", 1L));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NuevoDocumento("ACTA", "n".repeat(201), "sesion", 1L));
        assertThatIllegalArgumentException().isThrownBy(() -> new NuevoDocumento("ACTA", "a.pdf", "e".repeat(61), 1L));
    }
}
