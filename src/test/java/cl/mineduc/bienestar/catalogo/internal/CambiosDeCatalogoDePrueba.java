package cl.mineduc.bienestar.catalogo.internal;

import cl.mineduc.bienestar.catalogo.Catalogo;
import java.util.HashMap;
import java.util.Map;
import org.springframework.context.ApplicationContext;

/** Modifica un valor de catálogo como lo hace la pantalla, para las pruebas de otros módulos. */
public final class CambiosDeCatalogoDePrueba {

    private CambiosDeCatalogoDePrueba() {
    }

    /** Cambia una referencia del valor, por ejemplo la comuna de una unidad; nula la quita. */
    public static void cambiar(ApplicationContext contexto, Catalogo catalogo, long id, String columna, Long valor) {
        Map<String, String> cambio = new HashMap<>();
        cambio.put(columna, valor == null ? null : valor.toString());
        cambiar(contexto, catalogo, id, cambio);
    }

    /** Cambia las columnas indicadas y conserva las demás. */
    public static void cambiar(ApplicationContext contexto, Catalogo catalogo, long id, Map<String, String> cambios) {
        CatalogosServicio servicio = contexto.getBean(CatalogosServicio.class);
        Map<String, String> entrada = new HashMap<>();
        servicio.leer(catalogo, id).valores()
                .forEach((columna, actual) -> entrada.put(columna, actual == null ? null : actual.toString()));
        entrada.putAll(cambios);
        servicio.actualizar(catalogo, id, entrada);
    }
}
