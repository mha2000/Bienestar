/**
 * Catálogos y parámetros (RF-CAT-001 a 004). En P6A, los catálogos simples y el territorio; las reglas, topes,
 * prestaciones y parámetros llegan en P6B, cuando catalogo dependa también de consejo.
 */
@ApplicationModule(displayName = "Catálogo", allowedDependencies = {"auditoria", "comun"})
package cl.mineduc.bienestar.catalogo;

import org.springframework.modulith.ApplicationModule;
