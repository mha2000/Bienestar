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
import cl.mineduc.bienestar.catalogo.internal.CatalogosServicio.BeneficioDeNemonico;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Nemónicos, beneficios y códigos contables (RF-CAT-002, P6B.1). Datos inventados, con prefijo de prueba. */
@PruebaIntegracion
@ComoUsuarioDePrueba
class NemonicosIT {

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

    private long nemonico() {
        return servicio.crear(Catalogo.NEMONICO, valores("codigo", codigo("tn"), "nombre", "Nemónico inventado"));
    }

    private long beneficio(long nemonico, String nombre, String tipo, String catastrofe, String carencia) {
        return servicio.crear(Catalogo.BENEFICIO, valores("nemonico_id", String.valueOf(nemonico), "nombre", nombre,
                "tipo", tipo, "es_catastrofe", catastrofe, "carencia_meses", carencia));
    }

    @Test
    @DisplayName("RF-CAT-002, S-1: el nemónico se guarda en mayúsculas y no se repite sin distinguir mayúsculas")
    void nemonicoUnico() {
        String codigo = codigo("tn");
        long id = servicio.crear(Catalogo.NEMONICO, valores("codigo", codigo, "nombre", "Beneficios inventados"));

        assertThat(catalogos.buscar(Catalogo.NEMONICO, id)).get().extracting(ValorCatalogo::codigo)
                .isEqualTo(codigo.toUpperCase());
        assertThat(catalogos.buscar(Catalogo.NEMONICO, id)).get().extracting(ValorCatalogo::nombre)
                .isEqualTo(codigo.toUpperCase() + " · Beneficios inventados");
        assertThatThrownBy(() -> servicio.crear(Catalogo.NEMONICO,
                valores("codigo", codigo.toUpperCase(), "nombre", "Otro nombre")))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("El nemónico ya existe");
        assertThatThrownBy(() -> servicio.crear(Catalogo.NEMONICO, valores("codigo", "", "nombre", "Sin código")))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("Debe ingresar el nemónico");
        assertThatThrownBy(() -> servicio.crear(Catalogo.NEMONICO,
                valores("codigo", "ABCDEFGHIJKLM", "nombre", "Largo")))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("El nemónico admite hasta 12 caracteres");
    }

    @Test
    @DisplayName("RF-CAT-002: aceptación, el nemónico lista sus beneficios; RN-004: carencia propuesta según el tipo")
    void beneficiosDelNemonico() {
        long nemonico = nemonico();
        long consulta = beneficio(nemonico, "Consulta inventada", "MEDICO", null, "");
        long subsidio = beneficio(nemonico, "Subsidio inventado", "SUBSIDIO", null, null);
        long catastrofe = beneficio(nemonico, "Catástrofe inventada", "SUBSIDIO", "true", " ");
        long propio = beneficio(nemonico, "Carencia propia", "SUBSIDIO", null, "3");

        assertThat(servicio.leer(Catalogo.BENEFICIO, consulta).valores()).containsEntry("es_catastrofe", false)
                .extractingByKey("carencia_meses").extracting(v -> ((Number) v).intValue()).isEqualTo(1);
        assertThat(servicio.leer(Catalogo.BENEFICIO, subsidio).valores().get("carencia_meses"))
                .extracting(v -> ((Number) v).intValue()).isEqualTo(6);
        assertThat(servicio.leer(Catalogo.BENEFICIO, catastrofe).valores()).containsEntry("es_catastrofe", true)
                .extractingByKey("carencia_meses").extracting(v -> ((Number) v).intValue()).isEqualTo(1);
        assertThat(servicio.leer(Catalogo.BENEFICIO, propio).valores().get("carencia_meses"))
                .extracting(v -> ((Number) v).intValue()).isEqualTo(3);

        assertThat(servicio.beneficiosDe(nemonico)).extracting(BeneficioDeNemonico::nombre)
                .containsExactly("Carencia propia", "Catástrofe inventada", "Consulta inventada", "Subsidio inventado");
        assertThat(servicio.beneficiosDe(nemonico)).filteredOn(b -> b.id() == consulta).singleElement()
                .satisfies(b -> {
                    assertThat(b.tipo()).isEqualTo("Médico");
                    assertThat(b.catastrofe()).isFalse();
                    assertThat(b.carenciaMeses()).isEqualTo(1);
                    assertThat(b.activo()).isTrue();
                });
        assertThat(servicio.beneficiosDe(nemonico())).isEmpty();
    }

    @Test
    @DisplayName("RF-CAT-002: el beneficio no se repite en el nemónico; tipo y carencia se validan")
    void validacionesDelBeneficio() {
        long nemonico = nemonico();
        long otro = nemonico();
        beneficio(nemonico, "Lentes inventados", "MEDICO", null, null);

        assertThatThrownBy(() -> beneficio(nemonico, "LENTES INVENTADOS", "MEDICO", null, null))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("El beneficio ya existe en el nemónico");
        assertThat(beneficio(otro, "Lentes inventados", "MEDICO", null, null)).isPositive();
        assertThatThrownBy(() -> beneficio(nemonico, "Sin tipo", "OTRO", null, null))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("Debe elegir el tipo");
        for (String carencia : new String[] {"-1", "121", "dos", "1.5"}) {
            assertThatThrownBy(() -> beneficio(nemonico, "Carencia " + carencia, "MEDICO", null, carencia))
                    .as(carencia).isInstanceOf(CatalogoInvalidoException.class)
                    .hasMessage("La carencia en meses debe ser un número entero entre 0 y 120");
        }
        assertThatThrownBy(() -> beneficio(-1, "Sin nemónico", "MEDICO", null, null))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("Debe elegir el nemónico");
    }

    @Test
    @DisplayName("RN-032, RF-ACC-005: un nemónico con beneficios activos no se desactiva; cambios auditados")
    void desactivarYAuditar() {
        long nemonico = nemonico();
        long beneficio = beneficio(nemonico, "Dental inventado", "MEDICO", null, null);

        assertThatThrownBy(() -> servicio.desactivar(Catalogo.NEMONICO, nemonico))
                .isInstanceOf(CatalogoInvalidoException.class)
                .hasMessage("Primero desactive los valores que dependen de este");

        Map<String, String> cambio = valores("nemonico_id", String.valueOf(nemonico), "nombre", "Dental inventado",
                "tipo", "MEDICO", "es_catastrofe", "true", "carencia_meses", "1");
        servicio.actualizar(Catalogo.BENEFICIO, beneficio, cambio);
        servicio.desactivar(Catalogo.BENEFICIO, beneficio);
        servicio.desactivar(Catalogo.NEMONICO, nemonico);

        assertThat(auditoria.buscarPorEntidad("beneficio", beneficio)).extracting(EventoAuditoria::accion)
                .containsExactly("CREAR", "MODIFICAR", "DESACTIVAR");
        assertThatThrownBy(() -> servicio.reactivar(Catalogo.BENEFICIO, beneficio))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("Primero reactive el nemónico");
        assertThat(catalogos.vigentes(Catalogo.BENEFICIO)).extracting(ValorCatalogo::id).doesNotContain(beneficio);
    }

    @Test
    @DisplayName("RF-CAT-002: códigos contables con código único y descripción")
    void codigosContables() {
        String codigo = codigo("CC");
        long id = servicio.crear(Catalogo.CODIGO_CONTABLE,
                valores("codigo", codigo, "descripcion", "Reembolsos inventados"));

        assertThat(catalogos.buscar(Catalogo.CODIGO_CONTABLE, id)).get().extracting(ValorCatalogo::nombre)
                .isEqualTo(codigo + " · Reembolsos inventados");
        assertThatThrownBy(() -> servicio.crear(Catalogo.CODIGO_CONTABLE,
                valores("codigo", codigo, "descripcion", "Otra")))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("El código ya existe");
        assertThatThrownBy(() -> servicio.crear(Catalogo.CODIGO_CONTABLE, valores("codigo", codigo("CC"))))
                .isInstanceOf(CatalogoInvalidoException.class).hasMessage("Debe ingresar la descripción");
    }
}
