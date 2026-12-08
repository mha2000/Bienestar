---
name: planificar
description: Prepara el plan de un cambio antes de modificar código; úsala con tareas que toquen varios archivos.
---

# Planificar

No modifiques código ni configuración hasta que se apruebe el plan.

## Antes

1. Lee CLAUDE.md, .claude/skills/arquitectura/diseno-proyecto.md y .claude/skills/requisitos/requisitos-proyecto.md.
2. Revisa el código afectado.
3. Pregunta lo que no esté claro. No supongas los pendientes.

## El plan incluye

- Objetivo y cómo se comprueba.
- Requisitos que cubre (RF-nn-nn) y criterio de terminado de CLAUDE.md.
- Módulos afectados y sus límites.
- Pantallas afectadas, con boceto (ver skill ux-ui).
- Migraciones Flyway, compatibles con la versión anterior.
- Pruebas unitarias y de integración.
- Seguridad: autenticación, permisos, doble factor, secretos y datos personales.
- Impacto en Jenkins, Sonar, escaneos, métricas y logs.
- Rama y pull requests en GitHub.
- Reversa.
- Pasos pequeños, cada uno con commit y verificación.
- Pendientes.

Si cambia el alcance, detente y actualiza el plan.
