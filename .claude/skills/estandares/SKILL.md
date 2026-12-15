---
name: estandares
description: Reglas de programación del equipo; úsala al escribir o modificar código.
---

# Estándares de programación

Versiones y herramientas: ver CLAUDE.md.

## Forma de trabajo

- Sigue el plan aprobado y el estilo del código existente.
- Una rama por paso del plan, desde la rama principal actualizada, sin commits directos a la rama principal:
  - feature/<etapa>-<paso>-<nombre> para funciones, por ejemplo feature/E1-P5-consejo.
  - fix/<etapa>-<descripción> para correcciones, por ejemplo fix/E1-sesion-numero.
  - Cada proyecto puede cambiar estos nombres y lo registra en «Decisiones del proyecto».
- Commits pequeños, que compilen y pasen las pruebas; uno por paso del plan.
- Mensaje del commit:
  - Primera línea: «<etapa>-<paso>: qué hace (requisitos)», por ejemplo «E1-P6A.3: pantallas PT-05 Catálogos (RF-CAT-001)».
  - Cuerpo: qué cambió y por qué, decisiones que aplica y ajustes respecto del plan.
  - Si el commit lo escribe Claude, termina con la línea Co-Authored-By que indica el modelo, para distinguirlo de lo que escribe una persona (CLAUDE.md: lo que escribe Claude lo aprueba el responsable; lo que modifica una persona requiere otro revisor).
- Si la rama principal avanzó mientras se trabajaba, se trae a la rama con merge, no con rebase, y se vuelve a verificar con mvn clean verify antes de subir.
- Integra solo mediante pull request. Sin push forzado en ramas compartidas.
- Nunca `git add -A` ni `git add .`: agrega los archivos por su ruta, para no subir por error archivos personales o con datos.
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
- Configura `spring.jpa.hibernate.ddl-auto=validate`: Hibernate compara las entidades con las tablas al partir y la aplicación no inicia si no coinciden. Nunca uses update ni create en un ambiente compartido.
- Tipos que Hibernate exige: la columna de orden de una lista (@OrderColumn) es int, no smallint.
- Fechas con hora: en la base, timestamptz; en Java, Instant con JPA. Con JdbcClient o JdbcTemplate pasa OffsetDateTime, porque el driver de PostgreSQL no acepta Instant como parámetro.
- Si el SQL se arma en el código (por ejemplo, un servicio genérico para varias tablas), los nombres de tabla y columna salen solo de definiciones del código, nunca de lo que envía el usuario. Los valores van siempre como parámetros, y una prueba verifica que esos nombres sean identificadores válidos.
- Los filtros, el orden y la paginación de una lista se resuelven en la base. El campo de orden sale de una lista permitida, no del texto recibido.

## Seguridad y logs

- Secretos en Vault. Sin criptografía propia.
- Logs en JSON, sin contraseñas, códigos, tokens ni datos personales.

Antes de terminar, ejecuta mvn clean verify y di qué no pudiste verificar.
