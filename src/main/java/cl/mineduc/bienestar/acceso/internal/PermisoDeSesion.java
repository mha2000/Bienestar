package cl.mineduc.bienestar.acceso.internal;

import java.io.Serializable;

/**
 * Lo que un perfil permite en un módulo, tal como se guarda en la sesión: las acciones con su alcance. Se guarda por
 * perfil, para que dos perfiles no sumen acciones que ninguno da por sí solo.
 *
 * @param letras  acciones en letras de la matriz, por ejemplo {@code VCM}
 * @param alcance T total, R región, P propio
 */
record PermisoDeSesion(String modulo, String letras, String alcance) implements Serializable {

    boolean permite(String moduloPedido, String accionesPedidas) {
        return modulo.equals(moduloPedido)
                && accionesPedidas.chars().allMatch(letra -> letras.indexOf(letra) >= 0);
    }
}
