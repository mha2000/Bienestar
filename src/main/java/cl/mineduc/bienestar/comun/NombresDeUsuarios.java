package cl.mineduc.bienestar.comun;

import java.util.Collection;
import java.util.Map;

/**
 * Nombres de los usuarios del sistema, para mostrar quién hizo un cambio sin que el módulo que lo muestra dependa de
 * acceso. La implementa acceso. Solo entrega el nombre, nunca el login ni otros datos de la cuenta.
 */
public interface NombresDeUsuarios {

    /**
     * El nombre de cada usuario pedido; los que no existen no aparecen en el resultado.
     *
     * @param ids ids de usuario; los nulos se ignoran
     */
    Map<Long, String> de(Collection<Long> ids);
}
