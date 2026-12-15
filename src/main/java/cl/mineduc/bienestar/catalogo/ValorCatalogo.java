package cl.mineduc.bienestar.catalogo;

/**
 * Valor de un catálogo, tal como lo ven otros módulos.
 *
 * @param codigo nulo en los catálogos sin código
 * @param activo un valor inactivo no se ofrece al registrar, pero se sigue mostrando en los registros anteriores
 */
public record ValorCatalogo(long id, String codigo, String nombre, boolean activo) {

    /** Nombre para mostrar; los inactivos llevan la marca «(inactivo)» (RF-CAT-001). */
    public String etiqueta() {
        return activo ? nombre : nombre + " (inactivo)";
    }
}
