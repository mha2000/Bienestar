/**
 * Afiliados de Bienestar (etapa E2): ficha, búsqueda y, en los pasos siguientes, incorporación, estados, cuentas
 * bancarias y cargas. documento se usa desde E2-P2, por los adjuntos de la solicitud de incorporación; consejo se
 * agrega en el paso que lo use.
 */
@ApplicationModule(displayName = "Afiliado",
        allowedDependencies = {"persona", "catalogo", "documento", "auditoria", "comun"})
package cl.mineduc.bienestar.afiliado;

import org.springframework.modulith.ApplicationModule;
