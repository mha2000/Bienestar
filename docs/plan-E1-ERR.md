# Plan del paso E1-ERR · Manejo de errores en ejecución

Estado: **aprobado por Mauricio el 15-12-2026, con S-1 a S-4** · Fecha: 15-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance (15-12-2026): ERR.1 a ERR.3 hechos y verificados con `mvn clean verify` (69 pruebas unitarias y 96 de integración en verde, regla de cobertura cumplida). Falta la prueba manual de la sección 1.

Ajustes al implementar:

- **S-2 ajustada:** con Tomcat real, un acta de más de 10 MB se rechaza al leer el token CSRF del formulario, antes de llegar al controlador. Por eso no vuelve a la ficha: muestra la página de error 413 («El archivo supera el máximo de 10 MB») y no guarda nada. La ficha avisa en el navegador antes de enviar un archivo mayor. Lo comprueba `ActaGrandeServidorIT`, que usa un servidor real.
- `server.tomcat.max-swallow-size: 30MB`, para que Tomcat responda con la página en lugar de cortar la conexión ante un archivo grande.
- `ActaGrandeServidorIT` levanta su propio contexto con Tomcat real (puerto aleatorio), porque MockMvc no aplica el límite de carga ni el despacho de error del contenedor. También verifica las páginas 404 y 403 del contenedor.
- La página del ingress quedó en `despliegue/ingress/no-disponible.html`, autónoma (logo y estilos incluidos), y no en los recursos de la aplicación, que no la sirve.
- El 403 sigue a cargo de Spring Security; el manejador común lo deja pasar para no convertirlo en 500.

Mauricio aprobó la propuesta el 15-12-2026 en el chat, a partir de la revisión de errores 403, 404, 500, 502 y 503. Este plan la detalla. Es un paso aparte de P6A, porque toca el módulo web y todas las pantallas. El mismo criterio quedó como punto 9 en la rama `feature/lecciones-bienestar` de skill_final.

## 1. Objetivo y comprobación

Que cada error en ejecución muestre una página clara, sin detalle técnico. Los errores graves llevan un código de seguimiento que permite encontrarlos en los logs. Ninguna solicitud cortada por un despliegue o una caída debe mostrar la página por omisión del proxy.

Se comprueba así:

- `mvn clean verify` en verde, con las pruebas de la sección 7 y cobertura de 80 % o más.
- Prueba manual:
  1. Abrir una dirección inexistente.
  2. Subir un acta de más de 10 MB.
  3. Detener PostgreSQL y abrir una lista: debe aparecer «El servicio no está disponible» con un código.
  4. Buscar ese código en el log.

## 2. Requisitos que cubre

| Requisito | Qué cubre |
|---|---|
| RNF-018 | Observabilidad: cada error en el log JSON con su código de seguimiento y sin datos personales |
| RNF-009 | Disponibilidad: apagado ordenado y página del ingress para 502, 503 y 504 (preparada; se aplica con los manifiestos) |
| Skill ux-ui | Mensajes claros, sin detalle técnico |
| CLAUDE.md | Logs sin contraseñas, tokens ni datos personales |

## 3. Módulos y límites

| Módulo | Cambio |
|---|---|
| web | Filtro de código de seguimiento, manejador común de errores y página `error.html` |
| consejo | El formulario del acta muestra el error 413 en la misma ficha |
| acceso | La regla de seguridad ya deja pasar `/error`; sin cambios |

El manejador común solo traduce excepciones técnicas a un estado HTTP. Las validaciones de negocio siguen en cada módulo, junto a cada campo.

## 4. Pantallas

### Página de error (todas las pantallas)

```
Estás en » Error
+--------------------------------------------------------------------------------+
| (!) No fue posible completar la operación. Intente nuevamente.                 |
|     Código para soporte: 7F3A-21C9                                             |
+--------------------------------------------------------------------------------+
[ Volver al inicio ]
```

| Estado | Mensaje | Código de seguimiento |
|---|---|---|
| 400 | «La solicitud no es válida» | No |
| 403 | «No tiene permiso para realizar esta operación» (sin cambio) | No |
| 404 y 405 | «La página solicitada no existe» (sin cambio) | No |
| 413 | «El archivo supera el máximo de 10 MB» | No |
| 500 | «No fue posible completar la operación. Intente nuevamente» | Sí |
| 503 | «El servicio no está disponible; intente en unos minutos» | Sí |

- El acta del Consejo (único adjunto hoy) muestra el 413 en la misma ficha, sobre el formulario de adjuntar, sin salir de la sesión.
- La página no muestra la traza, el nombre de la excepción, el SQL ni el mensaje técnico. Spring Boot ya los oculta por omisión, y una prueba lo confirma.

### Página del ingress (502, 503 y 504)

Archivo estático `despliegue/ingress/no-disponible.html`, con el logo y los colores del sistema y sin dependencias externas. Dice «El sistema no está disponible en este momento. Intente en unos minutos». El ingress la servirá cuando no haya pods disponibles; su configuración se hace con los manifiestos (pendiente de CLAUDE.md).

## 5. Base de datos

Sin migraciones.

## 6. Diseño

- **`CodigoSeguimientoFiltro`** (web, primer filtro de la cadena):
  - Genera un código de 8 caracteres en hexadecimal, que se muestra como `7F3A-21C9`.
  - Lo deja en el MDC con la clave `codigo_seguimiento`, para que salga en cada log JSON de esa solicitud, y en un atributo de la solicitud.
  - Lo devuelve en el encabezado `X-Codigo-Seguimiento`.
- **Manejador de errores** (web, `@ControllerAdvice` con prioridad baja), solo para excepciones técnicas:
  - Solicitud mal formada (parámetro con tipo inválido o faltante): 400.
  - Archivo mayor que el máximo (`MaxUploadSizeExceededException`): 413. Si viene del formulario del acta, se redirige a la ficha con el mensaje.
  - Base de datos u otro servicio no disponible (`DataAccessResourceFailureException`, `CannotCreateTransactionException`): 503.
  - Cualquier otra excepción no controlada: 500.
  - 403 y 404 siguen como hoy.
- **Logs:**
  - ERROR una vez para 500 y 503, con el código y la excepción.
  - WARN para 413 y 403.
  - Sin log de error para 400, 404 y 405.
  - Nunca se registran parámetros del formulario, porque pueden traer datos personales o claves.
- **Apagado ordenado:** `server.shutdown: graceful` y `spring.lifecycle.timeout-per-shutdown-phase: 20s`, explícitos en `application.yml`.

## 7. Pruebas

| Prueba | Qué verifica |
|---|---|
| `CodigoSeguimientoFiltroTest` (unitaria) | Formato del código; MDC con el código durante la solicitud y limpio al terminar; encabezado de respuesta |
| `ErroresIT` | Página y estado de 400, 404, 405, 413, 500 y 503 (con controladores de prueba que lanzan cada excepción): mensaje, sin traza ni nombre de clase, código en la página y en el encabezado para 500 y 503 |
| `ErroresIT` | El log de un 500 incluye el código de seguimiento y la excepción, y no incluye los parámetros del formulario |
| `ConsejoPantallasIT` (existente) | Acta de más de 10 MB: la ficha muestra «El archivo supera el máximo de 10 MB» |

## 8. Seguridad y datos personales

- No se muestra detalle técnico al usuario.
- El código de seguimiento no revela información: es aleatorio y no es un identificador de sesión ni de usuario.
- Los logs de error no incluyen parámetros del formulario.
- La página del ingress es estática y pública, sin datos.

## 9. Impacto en pipeline, operación y logs

- Logs: aparece el campo `codigo_seguimiento` en cada registro JSON. Soporte lo usa para buscar en Loki.
- Sin dependencias nuevas.
- La alerta por tasa de 5xx en Grafana necesita Actuator y Micrometer con Prometheus, que aún no están en el proyecto: queda pendiente con el monitoreo (ver S-3).

## 10. Rama y pull request

Rama `feature/E1-ERR-errores` desde `main`, un commit por paso y un pull request al final. La rama `feature/E1-P6A-catalogos` queda como está y se retoma después.

## 11. Reversa

Revertir el merge. No hay migraciones.

## 12. Pasos

| Paso | Contenido |
|---|---|
| ERR.1 | Este plan, filtro de código de seguimiento y apagado ordenado; `CodigoSeguimientoFiltroTest` |
| ERR.2 | Manejador común, `error.html` con los mensajes y el código, y 413 en la ficha del acta; `ErroresIT` |
| ERR.3 | Página estática del ingress y documentación: CLAUDE.md (decisiones y pendientes), README (cómo buscar un código) y plan E1 |

## 13. Por confirmar con esta aprobación

| N.º | Propuesta [SUGERIDO] |
|---|---|
| S-1 | Código de seguimiento de 8 caracteres en hexadecimal (`7F3A-21C9`), nuevo en cada solicitud |
| S-2 | El 413 del acta vuelve a la ficha con el mensaje; en otras pantallas muestra la página de error |
| S-3 | Actuator y Prometheus (métricas, sondas y alerta de 5xx) se agregan con el monitoreo y el despliegue, no en este paso |
| S-4 | Este paso va antes de terminar P6A; P6A se retoma después en su rama |

## 14. Pendientes

- Configuración del ingress para servir la página de 502, 503 y 504 (con los manifiestos, pendiente de CLAUDE.md).
- Actuator, Prometheus, sondas y alertas en Grafana (S-3).
- Las pruebas manuales de P4 y P5 siguen pendientes.
