/**
 * Catálogos y parámetros (RF-CAT-001 a 004). En P6A, los catálogos simples y el territorio; en P6B, nemónicos,
 * beneficios, códigos contables, reglas y topes, parámetros, proceso anual y folios, que citan acuerdos del Consejo
 * (RN-037); por eso catalogo depende de consejo. Prestaciones y coberturas llegan en P6C (D-P6B-1).
 */
@ApplicationModule(displayName = "Catálogo", allowedDependencies = {"auditoria", "comun", "consejo"})
package cl.mineduc.bienestar.catalogo;

import org.springframework.modulith.ApplicationModule;
