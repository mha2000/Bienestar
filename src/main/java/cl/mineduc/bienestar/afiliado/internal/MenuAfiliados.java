package cl.mineduc.bienestar.afiliado.internal;

import cl.mineduc.bienestar.comun.AlcanceActual;
import org.springframework.stereotype.Component;

/**
 * Lo que el menú lateral pregunta a este módulo. La Coordinación regional tiene V en AFI, pero no ve solicitudes (S-5):
 * el permiso solo no alcanza para decidir si se muestra la entrada. Público porque lo llama la plantilla.
 */
@Component("menuAfiliados")
public class MenuAfiliados {

    private final AlcanceActual alcances;

    MenuAfiliados(AlcanceActual alcances) {
        this.alcances = alcances;
    }

    public boolean veSolicitudes() {
        return alcances.de(AfiliadosServicio.MODULO_MATRIZ, "V").esTotal();
    }
}
