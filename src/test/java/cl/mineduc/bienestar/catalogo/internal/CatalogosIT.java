package cl.mineduc.bienestar.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.mineduc.bienestar.ComoUsuarioDePrueba;
import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.auditoria.Auditoria;
import cl.mineduc.bienestar.auditoria.EventoAuditoria;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.Catalogos;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@PruebaIntegracion
@ComoUsuarioDePrueba
class CatalogosIT {

    /** Códigos inventados con letra, para no chocar con los códigos CUT de la semilla del territorio. */
    private static final AtomicInteger SECUENCIA = new AtomicInteger(10);

    @Autowired
    CatalogosServicio servicio;

    @Autowired
    Catalogos catalogos;

    @Autowired
    Auditoria auditoria;

    private static String codigo(String prefijo) {
        return prefijo + SECUENCIA.getAndIncrement();
    }

    private static Map<String, String> valores(String... pares) {
        Map<String, String> mapa = new HashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            mapa.put(pares[i], pares[i + 1]);
        }
        return mapa;
    }

    private long region() {
        String codigo = codigo("R");
        return servicio.crear(Catalogo.REGION, valores("codigo", codigo, "nombre", "Región Inventada " + codigo));
    }

    private long provincia(long region) {
        String codigo = codigo("P");
        return servicio.crear(Catalogo.PROVINCIA,
                valores("region_id", String.valueOf(region), "codigo", codigo, "nombre", "Provincia " + codigo));
    }

    private long comuna(long provincia) {
        String codigo = codigo("C");
        return servicio.crear(Catalogo.COMUNA,
                valores("provincia_id", String.valueOf(provincia), "codigo", codigo, "nombre", "Comuna " + codigo));
    }

    @Test
    @DisplayName("D-P6-2: semilla de instituciones, AFP e IPS, y Fonasa e Isapres abiertas")
    void semilla() {
        assertThat(catalogos.vigentes(Catalogo.INSTITUCION)).extracting(ValorCatalogo::nombre)
                .contains("Subsecretaría de Educación", "Dirección de Educación Pública").hasSizeGreaterThanOrEqualTo(5);
        assertThat(catalogos.vigentes(Catalogo.PREVISION)).extracting(ValorCatalogo::nombre)
                .contains("Capital", "Cuprum", "Habitat", "Modelo", "PlanVital", "ProVida", "Uno",
                        "Instituto de Previsión Social");
        assertThat(catalogos.vigentes(Catalogo.SALUD)).extracting(ValorCatalogo::nombre)
                .contains("Fonasa", "Banmédica", "Colmena Golden Cross", "Consalud", "Cruz Blanca", "Esencial",
                        "Nueva Masvida", "Vida Tres");
    }

    @Test
    @DisplayName("D-E2-4: semilla de los 18 bancos de la CMF, con códigos únicos de tres cifras")
    void semillaDeBancos() {
        assertThat(catalogos.vigentes(Catalogo.BANCO)).hasSize(18).extracting(ValorCatalogo::nombre)
                .contains("Banco de Chile", "Banco del Estado de Chile", "Banco Santander-Chile", "Tenpo Bank Chile");
        assertThat(catalogos.vigentes(Catalogo.BANCO)).extracting(ValorCatalogo::codigo).doesNotHaveDuplicates()
                .allMatch(c -> c.matches("[0-9]{3}"));
    }

    @Test
    @DisplayName("RF-CAT-001: crea y modifica un valor, con validaciones y auditoría; sin cambios no audita")
    void crearYModificar() {
        String nombre = "Parentesco Inventado " + codigo("");
        long id = servicio.crear(Catalogo.PARENTESCO, valores("nombre", "  " + nombre + " "));

        assertThat(catalogos.buscar(Catalogo.PARENTESCO, id)).get()
                .satisfies(v -> {
                    assertThat(v.nombre()).isEqualTo(nombre);
                    assertThat(v.codigo()).isNull();
                    assertThat(v.etiqueta()).isEqualTo(nombre);
                });
        assertThatThrownBy(() -> servicio.crear(Catalogo.PARENTESCO, valores("nombre", nombre.toUpperCase())))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("El nombre ya existe")
                .satisfies(e -> assertThat(((CatalogoInvalidoException) e).campo()).isEqualTo("nombre"));
        assertThatThrownBy(() -> servicio.crear(Catalogo.PARENTESCO, valores("nombre", " ")))
                .hasMessage("Debe ingresar el nombre");
        assertThatThrownBy(() -> servicio.crear(Catalogo.PARENTESCO, valores("nombre", "x".repeat(41))))
                .hasMessage("El nombre admite hasta 40 caracteres");

        servicio.actualizar(Catalogo.PARENTESCO, id, valores("nombre", nombre + " corregido"));
        servicio.actualizar(Catalogo.PARENTESCO, id, valores("nombre", nombre + " corregido"));
        servicio.actualizar(Catalogo.PARENTESCO, id, valores("nombre", nombre + " corregido"));

        assertThat(servicio.leer(Catalogo.PARENTESCO, id).valores()).containsEntry("nombre", nombre + " corregido");
        assertThat(servicio.leer(Catalogo.PARENTESCO, id).version()).isEqualTo(3);
        assertThat(auditoria.buscarPorEntidad("parentesco", id)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "MODIFICAR");
        assertThat(auditoria.buscarPorEntidad("parentesco", id).get(1).antes()).containsEntry("nombre", nombre);
        assertThatThrownBy(() -> servicio.leer(Catalogo.PARENTESCO, -1)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    @DisplayName("RF-CAT-001: jerarquía región, provincia y comuna; código único por región y referencias válidas")
    void jerarquia() {
        long region = region();
        long otraRegion = region();
        long provincia = provincia(region);
        String codigoProvincia = (String) servicio.leer(Catalogo.PROVINCIA, provincia).valores().get("codigo");
        long comuna = comuna(provincia);

        assertThatThrownBy(() -> servicio.crear(Catalogo.PROVINCIA, valores("region_id", String.valueOf(region),
                "codigo", codigoProvincia, "nombre", "Otra")))
                .hasMessage("El código ya existe en la región");
        servicio.crear(Catalogo.PROVINCIA, valores("region_id", String.valueOf(otraRegion), "codigo",
                codigoProvincia, "nombre", "Homónima"));
        assertThatThrownBy(() -> servicio.crear(Catalogo.PROVINCIA, valores("codigo", "X", "nombre", "Sin región")))
                .hasMessage("Debe elegir la región");
        assertThatThrownBy(() -> servicio.crear(Catalogo.PROVINCIA, valores("region_id", "-5", "codigo", "X",
                "nombre", "Región inexistente")))
                .hasMessage("Debe elegir la región");
        assertThatThrownBy(() -> servicio.crear(Catalogo.PROVINCIA, valores("region_id", "abc", "codigo", "X",
                "nombre", "Región no numérica")))
                .hasMessage("Debe elegir la región");
        assertThat(servicio.vigentesDe(Catalogo.PROVINCIA, region)).extracting(ValorCatalogo::id)
                .containsExactly(provincia);
        assertThat(servicio.vigentesDe(Catalogo.COMUNA, provincia)).extracting(ValorCatalogo::id)
                .containsExactly(comuna);
        assertThatThrownBy(() -> servicio.vigentesDe(Catalogo.REGION, 1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("RF-CAT-001, S-4: desactivar en orden; el inactivo no se ofrece, pero se encuentra por id")
    void desactivarYReactivar() {
        long region = region();
        long provincia = provincia(region);
        long comuna = comuna(provincia);

        assertThatThrownBy(() -> servicio.desactivar(Catalogo.REGION, region))
                .hasMessage("Primero desactive los valores que dependen de este");
        servicio.desactivar(Catalogo.COMUNA, comuna);
        servicio.desactivar(Catalogo.PROVINCIA, provincia);
        servicio.desactivar(Catalogo.REGION, region);
        assertThatThrownBy(() -> servicio.desactivar(Catalogo.REGION, region)).hasMessage("El valor ya está inactivo");

        assertThat(catalogos.vigentes(Catalogo.REGION)).extracting(ValorCatalogo::id).doesNotContain(region);
        assertThat(catalogos.buscar(Catalogo.REGION, region)).get().satisfies(v -> {
            assertThat(v.activo()).isFalse();
            assertThat(v.etiqueta()).endsWith(" (inactivo)");
        });
        assertThatThrownBy(() -> servicio.reactivar(Catalogo.COMUNA, comuna))
                .hasMessage("Primero reactive la provincia");
        servicio.reactivar(Catalogo.REGION, region);
        servicio.reactivar(Catalogo.PROVINCIA, provincia);
        servicio.reactivar(Catalogo.COMUNA, comuna);
        assertThatThrownBy(() -> servicio.reactivar(Catalogo.COMUNA, comuna)).hasMessage("El valor ya está activo");
        assertThat(auditoria.buscarPorEntidad("region", region)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "DESACTIVAR", "REACTIVAR");
    }

    @Test
    @DisplayName("D-P6-3, S-4: no se elige un valor inactivo, ni se desactiva uno que usa un valor activo")
    void referenciaInactiva() {
        long provincia = provincia(region());
        long enUso = comuna(provincia);
        long otra = comuna(provincia);
        String unidad = codigo("U");
        long id = servicio.crear(Catalogo.UNIDAD, valores("codigo", unidad, "nombre", "Unidad Inventada",
                "comuna_id", String.valueOf(enUso), "telefono", "221234567"));

        assertThatThrownBy(() -> servicio.desactivar(Catalogo.COMUNA, enUso))
                .hasMessage("Primero desactive los valores que dependen de este");
        servicio.desactivar(Catalogo.COMUNA, otra);
        assertThatThrownBy(() -> servicio.crear(Catalogo.UNIDAD, valores("codigo", codigo("U"), "nombre", "Otra",
                "comuna_id", String.valueOf(otra))))
                .hasMessage("La comuna elegida está inactiva");
        servicio.actualizar(Catalogo.UNIDAD, id, valores("codigo", unidad, "nombre", "Unidad Renombrada",
                "comuna_id", String.valueOf(enUso)));
        assertThat(servicio.leer(Catalogo.UNIDAD, id).valores()).containsEntry("nombre", "Unidad Renombrada")
                .containsEntry("telefono", null);
    }

    @Test
    @DisplayName("RF-CAT-001: las opciones fijas solo admiten sus valores")
    void opciones() {
        assertThatThrownBy(() -> servicio.crear(Catalogo.SALUD, valores("sistema", "OTRO", "nombre", "Isapre X")))
                .hasMessage("Debe elegir el sistema");
        assertThatThrownBy(() -> servicio.crear(Catalogo.SALUD, valores("sistema", "ISAPRE", "nombre", "fonasa")))
                .hasMessage("El nombre ya existe");
        long id = servicio.crear(Catalogo.SALUD, valores("sistema", "ISAPRE", "nombre", "Isapre Cerrada " + codigo("")));
        assertThat(servicio.leer(Catalogo.SALUD, id).valores()).containsEntry("sistema", "ISAPRE");

        String programa = codigo("Q");
        long sinNombre = servicio.crear(Catalogo.PROGRAMA, valores("codigo", programa));
        assertThat(catalogos.buscar(Catalogo.PROGRAMA, sinNombre)).get().extracting(ValorCatalogo::nombre)
                .isEqualTo(programa);
    }
}
