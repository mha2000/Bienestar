package cl.mineduc.bienestar.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;

import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.internal.Campo.Tipo;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DefinicionCatalogoTest {

    private static final Pattern IDENTIFICADOR = Pattern.compile("[a-z][a-z_]{0,40}");

    /** Segmento de la dirección: letras y guion, por ejemplo {@code codigos-contables}. */
    private static final Pattern RUTA = Pattern.compile("[a-z][a-z-]{0,40}");

    @Test
    @DisplayName("D-P6-4: cada catálogo tiene su definición, con nombres de tabla y columna seguros para el SQL")
    void identificadoresSeguros() {
        assertThat(DefinicionCatalogo.todas()).hasSize(Catalogo.values().length);
        for (DefinicionCatalogo d : DefinicionCatalogo.todas()) {
            assertThat(d.tabla()).as(d.titulo()).matches(IDENTIFICADOR);
            assertThat(d.ruta()).as(d.titulo()).matches(RUTA);
            assertThat(d.grupo()).as(d.titulo()).isIn(DefinicionCatalogo.GRUPOS);
            d.campos().forEach(c -> assertThat(c.columna()).as(d.titulo()).matches(IDENTIFICADOR));
            if (d.columnaCodigo() != null) {
                assertThat(d.campo(d.columnaCodigo())).as(d.titulo()).isPresent();
            }
            d.unicos().forEach(u -> {
                u.columnas().forEach(c -> assertThat(d.campo(c)).as(d.titulo() + " " + c).isPresent());
                assertThat(d.campo(u.campo())).as(d.titulo()).isPresent();
            });
        }
        assertThat(DefinicionCatalogo.todas()).extracting(DefinicionCatalogo::ruta).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("D-P6-4: cada referencia apunta a otro catálogo definido; las jerarquías tienen un solo padre")
    void referencias() {
        for (DefinicionCatalogo d : DefinicionCatalogo.todas()) {
            d.campos().stream().filter(c -> c.tipo() == Tipo.REFERENCIA).forEach(c -> {
                assertThat(c.referencia()).as(d.titulo()).isNotNull().isNotEqualTo(d.catalogo());
                assertThat(DefinicionCatalogo.de(c.referencia())).isNotNull();
            });
            assertThat(d.campos().stream().filter(Campo::padre).count()).as(d.titulo()).isLessThanOrEqualTo(1);
            d.campos().stream().filter(c -> c.tipo() == Tipo.OPCION)
                    .forEach(c -> assertThat(c.opciones()).as(d.titulo()).isNotEmpty());
        }
        assertThat(DefinicionCatalogo.de(Catalogo.COMUNA).padre()).get().extracting(Campo::referencia)
                .isEqualTo(Catalogo.PROVINCIA);
        assertThat(DefinicionCatalogo.porRuta("comunas")).get().extracting(DefinicionCatalogo::catalogo)
                .isEqualTo(Catalogo.COMUNA);
        assertThat(DefinicionCatalogo.porRuta("nada")).isEmpty();
    }

    @Test
    @DisplayName("RF-CAT-001: mensajes con el artículo de cada campo")
    void mensajes() {
        DefinicionCatalogo provincia = DefinicionCatalogo.de(Catalogo.PROVINCIA);
        Campo region = provincia.campo("region_id").orElseThrow();
        Campo codigo = provincia.campo("codigo").orElseThrow();

        assertThat(region.mensajeObligatorio()).isEqualTo("Debe elegir la región");
        assertThat(region.mensajeInactivo()).isEqualTo("La región elegida está inactiva");
        assertThat(codigo.mensajeObligatorio()).isEqualTo("Debe ingresar el código");
        assertThat(codigo.mensajeLargo()).isEqualTo("El código admite hasta 3 caracteres");
        assertThat(codigo.mensajeInactivo()).isEqualTo("El código elegido está inactivo");
        assertThat(provincia.nuevo()).isEqualTo("Nueva provincia");
        assertThat(DefinicionCatalogo.de(Catalogo.PARENTESCO).nuevo()).isEqualTo("Nuevo parentesco");
        assertThat(provincia.singularMayuscula()).isEqualTo("Provincia");
    }

    @Test
    @DisplayName("RF-CAT-002, RN-004: nemónico en mayúsculas (S-1), carencia entera y casilla de catástrofe")
    void beneficios() {
        DefinicionCatalogo beneficio = DefinicionCatalogo.de(Catalogo.BENEFICIO);
        Campo carencia = beneficio.campo("carencia_meses").orElseThrow();
        Campo catastrofe = beneficio.campo("es_catastrofe").orElseThrow();

        assertThat(DefinicionCatalogo.de(Catalogo.NEMONICO).campo("codigo")).get().extracting(Campo::mayusculas)
                .isEqualTo(true);
        assertThat(beneficio.padre()).get().extracting(Campo::referencia).isEqualTo(Catalogo.NEMONICO);
        assertThat(carencia.tipo()).isEqualTo(Tipo.ENTERO);
        assertThat(carencia.mensajeObligatorio()).isEqualTo("Debe ingresar la carencia en meses");
        assertThat(carencia.mensajeEntero()).isEqualTo("La carencia en meses debe ser un número entero entre 0 y 120");
        assertThat(catastrofe.tipo()).isEqualTo(Tipo.SINO);
        assertThat(ListadoCatalogo.mostrar(catastrofe, "t")).isEqualTo("Sí");
        assertThat(ListadoCatalogo.mostrar(catastrofe, "f")).isEqualTo("No");
        assertThat(ListadoCatalogo.mostrar(beneficio.campo("tipo").orElseThrow(), "MEDICO")).isEqualTo("Médico");
        assertThat(ListadoCatalogo.mostrar(carencia, null)).isNull();
        assertThat(CatalogosServicio.carenciaPorOmision(java.util.Map.of("tipo", "MEDICO", "es_catastrofe", false)))
                .isEqualTo(1);
        assertThat(CatalogosServicio.carenciaPorOmision(java.util.Map.of("tipo", "SUBSIDIO", "es_catastrofe", true)))
                .isEqualTo(1);
        assertThat(CatalogosServicio.carenciaPorOmision(java.util.Map.of("tipo", "SUBSIDIO", "es_catastrofe", false)))
                .isEqualTo(6);
    }
}
