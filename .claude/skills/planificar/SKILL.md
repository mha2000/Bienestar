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

## Documento del plan

- Guarda cada plan en docs/plan-<etapa>-<paso>.md (por ejemplo, docs/plan-E1-P5.md). La primera línea indica el estado: «propuesto, pendiente de aprobación» o «aprobado por <nombre> el <fecha>».
- Las respuestas del responsable a tus preguntas quedan como decisiones numeradas (D-<paso>-n). Lo que propones sin que te lo hayan pedido queda como propuesta por confirmar (S-n), con [SUGERIDO].
- Al aprobarse el plan, registra las decisiones en «Decisiones del proyecto» de CLAUDE.md, con fecha, número y quien aprueba.
- Si un paso abarca demasiado para revisarlo de una vez (por ejemplo, más de diez tablas o varias pantallas nuevas), propón dividirlo en dos pull requests, cada uno con su plan.

## Durante y después de implementar

- Un commit por paso del plan, cada uno con mvn clean verify en verde. El mensaje cita los requisitos y las decisiones que cubre.
- Si al implementar algo cambia respecto del plan (un tipo de columna, un mensaje, una regla que faltaba), agrégalo al plan en «Avance y ajustes» y avísalo al terminar el paso. Si el cambio altera el alcance, detente y pregunta.
- Al cerrar el último paso, deja en el plan qué se verificó, qué falta probar a mano y quién lo hará.
