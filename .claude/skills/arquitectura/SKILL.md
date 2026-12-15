---
name: arquitectura
description: Diseña o revisa la arquitectura de un proyecto Java del equipo antes de programar.
---

# Arquitectura

Diseña o revisa sin escribir código. Usa el stack de CLAUDE.md y no propongas otro sin explicar por qué.

## Pasos

1. Lee CLAUDE.md, .claude/skills/requisitos/requisitos-proyecto.md y el código actual.
2. Pregunta lo que falte.
3. Describe módulos, datos, interfaces, riesgos y etapas.
4. Guarda en .claude/skills/arquitectura/diseno-proyecto.md, con los pendientes y lo que está fuera de alcance, y espera aprobación.

## Estructura

- Monolito modular: un módulo por área de negocio, con acceso solo por interfaces públicas.
- Capas: web o API, negocio, datos e integraciones.
- Pantallas con Thymeleaf (ver skill ux-ui).
- API documentada con OpenAPI.
- Sin estado en la memoria de un pod: sesiones, códigos y contadores se comparten entre réplicas.

## Modelo de datos

- Parte de .claude/skills/requisitos/requisitos-proyecto.md. No inventes entidades ni reglas.
- Por cada entidad: propósito, módulo dueño, atributos, tipos, obligatorios y valores únicos.
- Relaciones y cardinalidad, con diagrama ER en Mermaid.
- Un módulo no accede a las tablas de otro.
- Claves, restricciones e índices según las consultas.
- Auditoría: quién y cuándo creó o modificó.
- Datos personales y sensibles: márcalos e indica protección y plazo de conservación.
- Eliminación física o lógica, según cada caso.
- Guarda el modelo en .claude/skills/arquitectura/diseno-proyecto.md y espera aprobación antes de crear migraciones Flyway.

## Datos

- Migraciones con Flyway, compatibles con la versión anterior.
- Dependencias: spring-boot-starter-flyway y flyway-database-postgresql.
- Auditoría de cambios desde el primer día: registrar quién cambió cada dato, cuándo y el valor anterior, incluidas las anulaciones y los procesos masivos.

## Datos de referencia y normativa

- Tablas paramétricas de fuente oficial (AFP, Isapres, territorio y otras), su semilla, vigencias y respaldo, y normativa que afecta al sistema: ver datos-de-referencia.md, en esta carpeta.

## Migración de datos

- Si el sistema reemplaza planillas u otro sistema, prepara plan-migracion.md en esta carpeta con el formato de plantilla-migracion.md y espera aprobación.

## Seguridad

- Autenticación con Spring Security (valores en CLAUDE.md):
  - Base: usuario y contraseña propios del sistema. Contraseñas con hash mediante un PasswordEncoder de Spring Security, nunca en texto plano.
  - Evolución: LDAP sobre conexión cifrada (LDAPS).
  - Doble factor: ver «Módulo de doble factor»; si el proyecto lo usa es un pendiente de CLAUDE.md.
- Inicio de sesión con reCAPTCHA: el servidor valida la respuesta con Google antes de dar acceso. Clave secreta en Vault. El pod necesita salida hacia Google. No reemplaza el límite de intentos. Si Google no responde (error o tiempo de espera agotado), permite el ingreso con usuario y contraseña, registra el hecho y alerta; una respuesta inválida o con puntaje bajo sí se rechaza. La caída la determina el servidor, nunca un aviso del navegador; si no, un robot podría omitir la verificación.
- Máximo 3 intentos fallidos de clave (bloqueo, puntaje y mensaje: ver CLAUDE.md). El contador se guarda en la base de datos, se reinicia al ingresar bien y cada bloqueo queda auditado. El mensaje no revela si el usuario existe.
- Autorización según .claude/skills/requisitos/matriz-permisos.md: rol y alcance validados en el servidor, denegado por defecto.
- Secretos en Vault.
- Actuator no se expone públicamente: solo los endpoints necesarios y por acceso interno.
- Auditoría de ingresos, fallos y cambios del segundo factor, sin registrar códigos ni claves.

## Módulo de doble factor

- Reutilizable, en repositorio propio, versionado y con pipeline propio.
- Starter de Spring Boot, sin lógica de negocio.
- Mecanismos: aplicación autenticadora y correo.
- Enrolamiento: se activa solo después de validar un primer código, con el usuario ya autenticado.
- Claves del autenticador cifradas en la base de datos, con la llave en Vault.
- Códigos por correo guardados como hash, de un solo uso y con caducidad corta.
- Límite de intentos y de reenvíos; no aceptar un código ya usado.
- Cambiar o quitar el segundo factor exige volver a autenticarse y se notifica al usuario.
- Migraciones propias, con ubicación e historial separados de los de cada aplicación.
- Librerías probadas, sin criptografía propia.
- Revisión de seguridad antes de cada versión mayor.

## Monitoreo

- Métricas con Prometheus.
- Logs estructurados en JSON, recogidos por Alloy hacia Loki.
- Tableros y alertas en Grafana.
