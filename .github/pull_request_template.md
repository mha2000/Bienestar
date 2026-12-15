<!-- Título: «<etapa>-<paso>: qué cambia (RF-…)», por ejemplo «E1-P5: Consejo, sesiones, actas y acuerdos (RF-CSJ-001)».
     No dejes el título que GitHub arma con el nombre de la rama. -->

## Qué cambia

Plan aprobado: docs/plan-<etapa>-<paso>.md. Requisitos que cubre: RF-…, RN-…

| Paso | Contenido |
|---|---|
| <paso>.1 | |

## Por qué

## Para revisar

- Decisiones o ajustes respecto del plan:
- Cambios fuera del módulo principal:
- Dependencias nuevas (versión fijada y motivo, si Spring Boot no la gestiona):

## Datos, seguridad y migraciones

- [ ] Sin secretos, planillas, volcados ni datos reales (CLAUDE.md).
- [ ] Migraciones Flyway nuevas, compatibles con la versión anterior: <V…, o «ninguna»>.
- [ ] Permisos validados en el servidor según la matriz.
- [ ] Datos personales: <cuáles se tratan, o «ninguno nuevo»>.

## Verificación

- [ ] `mvn clean verify` en verde: <n> pruebas unitarias y <n> de integración, cobertura ≥ 80 %.
- [ ] Controles de CLAUDE.md (Sonar, Dependency-Check, Trivy) en verde, cuando el pipeline exista.
- Prueba manual pendiente: <qué y quién>.

## Revisión

Revisó: <nombre> · <fecha> (obligatorio si la aprobación no queda registrada en GitHub; ver «Aprobación del código en GitHub» en CLAUDE.md).

## Reversa

<cómo se revierte; qué pasa con las migraciones aplicadas>
