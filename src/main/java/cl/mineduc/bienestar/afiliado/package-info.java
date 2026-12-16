/**
 * Afiliados de Bienestar (etapa E2): ficha, búsqueda y, en los pasos siguientes, incorporación, estados, cuentas
 * bancarias y cargas. consejo y documento se agregan a sus dependencias en los pasos que los usan.
 */
@ApplicationModule(displayName = "Afiliado", allowedDependencies = {"persona", "catalogo", "auditoria", "comun"})
package cl.mineduc.bienestar.afiliado;

import org.springframework.modulith.ApplicationModule;
