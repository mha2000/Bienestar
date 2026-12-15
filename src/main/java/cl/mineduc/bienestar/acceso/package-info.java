/**
 * Usuarios, perfiles, ingreso y sesión (RF-ACC-001, RF-ACC-006). Depende de auditoria y persona; catalogo se
 * agrega cuando exista (región, P6).
 */
@ApplicationModule(displayName = "Acceso", allowedDependencies = {"auditoria", "persona", "comun", "catalogo"})
package cl.mineduc.bienestar.acceso;

import org.springframework.modulith.ApplicationModule;
