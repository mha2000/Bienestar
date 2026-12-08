---
name: estandares
description: Reglas de programación del equipo; úsala al escribir o modificar código.
---

# Estándares de programación

Versiones y herramientas: ver CLAUDE.md.

## Forma de trabajo

- Sigue el plan aprobado y el estilo del código existente.
- Una rama por tarea; sin commits directos a la rama principal.
- Commits pequeños y claros, que compilen y pasen las pruebas.
- Integra solo mediante pull request. Sin push forzado en ramas compartidas.
- Si se sube un secreto, avisa de inmediato para revocarlo.

## Código

- Cada módulo expone solo interfaces públicas.
- Mantén una prueba con ApplicationModules.verify() de Spring Modulith.
- Separa API, negocio, datos e integraciones.
- Valida entradas y maneja errores de forma consistente.
- Documenta los cambios de API con OpenAPI.
- Sin estado en memoria que deba compartirse entre réplicas.

## Base de datos

- Cada cambio va en una migración nueva. Nunca edites una aplicada.
- No elimines ni renombres columnas en la misma versión que deja de usarlas.

## Seguridad y logs

- Secretos en Vault. Sin criptografía propia.
- Logs en JSON, sin contraseñas, códigos, tokens ni datos personales.

Antes de terminar, ejecuta mvn clean verify y di qué no pudiste verificar.
