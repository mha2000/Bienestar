package cl.mineduc.bienestar.catalogo.internal;

import static org.assertj.core.api.Assertions.assertThat;

import cl.mineduc.bienestar.PruebaIntegracion;
import cl.mineduc.bienestar.catalogo.Catalogo;
import cl.mineduc.bienestar.catalogo.ValorCatalogo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@PruebaIntegracion
class TerritorioIT {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    CatalogosServicio servicio;

    private long contar(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }

    private long id(String tabla, String codigo) {
        return jdbc.queryForObject("select id from catalogo." + tabla + " where codigo = ?", Long.class, codigo);
    }

    @Test
    @DisplayName("RF-CAT-001, D-P6-2: la semilla trae la división territorial oficial con su CUT (16, 56 y 346)")
    void semillaOficial() {
        // Solo los códigos numéricos del CUT; las pruebas crean otros valores con letras
        assertThat(contar("select count(*) from catalogo.region where codigo ~ '^[0-9]{2}$'")).isEqualTo(16);
        assertThat(contar("select count(*) from catalogo.provincia where codigo ~ '^[0-9]{3}$'")).isEqualTo(56);
        assertThat(contar("select count(*) from catalogo.comuna where codigo ~ '^[0-9]{5}$'")).isEqualTo(346);
    }

    @Test
    @DisplayName("D-P6-6, S-1: cada código CUT empieza con el de su nivel superior")
    void jerarquiaCoherente() {
        assertThat(contar("""
                select count(*) from catalogo.comuna c join catalogo.provincia p on p.id = c.provincia_id
                where c.codigo ~ '^[0-9]{5}$' and left(c.codigo, 3) <> p.codigo""")).isZero();
        assertThat(contar("""
                select count(*) from catalogo.provincia p join catalogo.region r on r.id = p.region_id
                where p.codigo ~ '^[0-9]{3}$' and left(p.codigo, 2) <> r.codigo""")).isZero();
    }

    @Test
    @DisplayName("RF-CAT-001: comunas y provincias se consultan por su nivel superior")
    void consultaPorNivel() {
        assertThat(servicio.buscar(Catalogo.REGION, id("region", "16"))).get().extracting(ValorCatalogo::nombre)
                .isEqualTo("Ñuble");
        assertThat(servicio.vigentesDe(Catalogo.PROVINCIA, id("region", "13"))).extracting(ValorCatalogo::codigo)
                .containsExactlyInAnyOrder("131", "132", "133", "134", "135", "136");
        assertThat(servicio.vigentesDe(Catalogo.COMUNA, id("provincia", "131"))).extracting(ValorCatalogo::nombre)
                .contains("Santiago", "Providencia", "Ñuñoa").hasSize(32);
    }
}
