---
name: revision
description: Revisa cambios antes de integrarlos.
---

# Revisión

Revisa e informa. No integres ni apruebes cambios.

## Orden

1. Controles automáticos según CLAUDE.md. Comprueba que realmente bloquean y que su estado se ve en el pull request.
2. /code-review y /security-review. Si no puedes ejecutarlos, pídelo.
3. Otra persona revisa el pull request en GitHub y aprueba. Si el autor del pull request en GitHub es el mismo responsable que debe aprobar (Claude usa su cuenta), la aprobación no puede quedar en GitHub: aplica lo que el proyecto decidió en «Aprobación del código en GitHub» de CLAUDE.md.

## Qué revisar

- Cumple el plan, es acotado y explica cómo se probó.
- El pull request cita el requisito y hay una prueba que lo cubre (requisito → prueba → cambio).
- No incluye planillas, volcados ni datos reales.
- Límites entre módulos.
- Google Analytics sin datos personales ni de negocio.
- Pantallas según la skill ux-ui: consistencia, accesibilidad, CSRF y sin th:utext con datos del usuario.
- Migraciones nuevas y compatibles; las del módulo de doble factor, separadas.
- Sin secretos ni datos sensibles en código, commits o logs.
- Permisos, auditoría y exposición de Actuator.
- Las pruebas verifican comportamiento, no solo cobertura.
- La reversa sigue siendo posible.

Los cambios de autenticación o doble factor requieren revisión de seguridad. Revisa que el repositorio cumpla configuracion-github.md, en esta carpeta.

Ordena los hallazgos por gravedad, con archivo, problema y corrección. Indica qué no pudiste verificar.
