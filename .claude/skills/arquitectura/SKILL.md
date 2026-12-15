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
- Dependencias entre módulos sin ciclos (Spring Modulith lo verifica):
  - Si un módulo necesita mostrar datos de otro que depende de él, define una interfaz de extensión en su API pública y que el otro módulo la implemente. Ejemplo: consejo muestra qué reglas citan un acuerdo; las reglas están en catalogo, que depende de consejo; consejo define EnlacesDeAcuerdo y catalogo la implementa.
  - Las utilidades sin reglas de negocio (exportar a CSV o Excel, formatos) van en un módulo compartido sin dependencias (por ejemplo, comun), no en el módulo que las usó primero.
  - Si un módulo necesita un dato de otro para filtrar o listar, guarda una copia controlada de ese dato (por ejemplo, el RUT en la tabla de usuarios) en lugar de consultar las tablas ajenas. Indica en el diseño quién la mantiene al día.
- Toda dependencia nueva entre módulos se declara en allowedDependencies y se registra en el diseño.
- Documentación técnica generada desde el código (módulos, base de datos, Javadoc) y dónde publicarla: ver documentacion-tecnica.md, en esta carpeta.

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

## Documentos PDF

- Todo PDF que emita el sistema se genera con la API PDF del Mineduc, a partir de plantillas HTML: definición, ambientes, forma de integrarla y pendientes en api-pdf.md, en esta carpeta.
- No uses una librería propia para generar PDF sin aprobación registrada en CLAUDE.md.

## Correo

- Envío con spring-boot-starter-mail detrás de una interfaz propia del módulo que lo usa, para poder reemplazarlo en las pruebas.
- Servidor, puerto, usuario, clave y remitente se configuran por ambiente (variables de entorno; la clave en Vault), nunca fijos en el código. El remitente oficial y el servidor de cada ambiente son un pendiente de CLAUDE.md hasta que TI los entregue.
- En desarrollo: un servidor de correo de prueba local, sin credenciales, que recibe los mensajes y no los entrega (por ejemplo, Mailpit o MailHog).
- En las pruebas automáticas: un correo simulado que guarda los mensajes para verificarlos y que se puede hacer fallar; ninguna prueba envía correo real.
- Si el envío falla en una operación que depende del correo (por ejemplo, entregar una contraseña temporal), la operación no se guarda y se muestra un mensaje para reintentar.
- Ningún correo ni log incluye la contraseña o el código más allá del mensaje al destinatario; la auditoría registra el envío, no su contenido secreto.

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
- Alerta cuando sube la tasa de respuestas 5xx (métrica http_server_requests de Prometheus) y cuando el ingress responde 502, 503 o 504.
- Cada solicitud lleva un código de seguimiento en sus logs (MDC), el mismo que ve el usuario en la página de error.
