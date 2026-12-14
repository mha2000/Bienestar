/**
 * Consejo Administrativo: sesiones, asistencia, actas y acuerdos (RF-CSJ-001 y 002). Los demás módulos citan los
 * acuerdos por su interfaz pública (RN-037).
 */
@ApplicationModule(displayName = "Consejo", allowedDependencies = {"auditoria", "documento", "comun"})
package cl.mineduc.bienestar.consejo;

import org.springframework.modulith.ApplicationModule;
