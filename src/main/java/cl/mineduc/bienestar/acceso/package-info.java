/**
 * Usuarios, perfiles, ingreso y sesión (RF-ACC-001, RF-ACC-006). En P3 depende solo de auditoria; persona y
 * catalogo se agregan cuando existan.
 */
@ApplicationModule(displayName = "Acceso", allowedDependencies = "auditoria")
package cl.mineduc.bienestar.acceso;

import org.springframework.modulith.ApplicationModule;
