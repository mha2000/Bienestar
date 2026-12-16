/**
 * Personas identificadas por RUT (D-P3-1): la identificación que usan los usuarios del sistema y, desde E2-P1, los
 * antecedentes personales, direcciones y contactos de los afiliados. Depende de catalogo por la comuna.
 */
@ApplicationModule(displayName = "Persona", allowedDependencies = {"auditoria", "catalogo"})
package cl.mineduc.bienestar.persona;

import org.springframework.modulith.ApplicationModule;
