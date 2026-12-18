/**
 * Afiliados de Bienestar (etapa E2): ficha, búsqueda y, en los pasos siguientes, incorporación, estados, cuentas
 * bancarias y cargas. documento se usa desde E2-P2, por los adjuntos de la solicitud de incorporación; consejo, desde
 * E2-P3, por el acuerdo que resuelve una renuncia.
 */
@ApplicationModule(displayName = "Afiliado",
        allowedDependencies = {"persona", "catalogo", "consejo", "documento", "auditoria", "comun"})
package cl.mineduc.bienestar.afiliado;

import org.springframework.modulith.ApplicationModule;
