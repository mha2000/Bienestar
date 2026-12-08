# Reglas del proyecto

Fuente única de versiones, decisiones y pendientes. Las skills en .claude/skills/ remiten aquí.

## Stack

| Componente | Versión o herramienta |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.3 |
| Spring Modulith | 2.1.2 (importar su BOM) |
| PostgreSQL | 16 |
| JUnit Jupiter | 6 |
| Compilación | Maven |
| Pantallas | Thymeleaf con Bootstrap |

- Pruebas: Mockito, AssertJ, Testcontainers. Cobertura: JaCoCo.
- Repositorio: Git en GitHub. CI/CD: Jenkins Freestyle.
- Calidad y seguridad: Sonar, Dependency-Check, Trivy.
- Despliegue: Kubernetes con Portainer, desde Jenkins.
- Secretos: Vault. Monitoreo: Prometheus, Grafana Alloy, Loki, Grafana.
- No fijar a mano las versiones que gestiona Spring Boot sin justificarlo. No cambiar versiones sin aprobación.

## Criterios de bloqueo

- Quality Gate de Sonar, con cobertura mínima de 80 % sobre todo el proyecto.
- Dependency-Check y Trivy: bloquean vulnerabilidades altas y críticas.

## Reglas generales

- Nada de secretos en el código, los commits ni los logs.
- Nadie integra su propio cambio sin la aprobación de otra persona.
- No desplegar en producción sin aprobación de DevOps.

## Decisiones

- Autenticación (08-12-2026): en esta versión, usuario y contraseña propios del sistema; la conexión a LDAP queda para una versión posterior.
- Pantallas (08-12-2026): se hacen con Thymeleaf y Bootstrap.
- Referencia gráfica (08-12-2026): https://staticv3.mineduc.cl/
- Inicio de sesión (08-12-2026): usa reCAPTCHA v3 (por puntaje). NUNCA desafíos de identificar imágenes (autos, bicicletas, semáforos).
- Intentos de clave (08-12-2026): máximo 3 fallidos. Al tercero, bloqueo de 15 minutos, con desbloqueo automático o antes por el Administrador. El contador se reinicia al ingresar bien.
- Puntaje de reCAPTCHA (08-12-2026): mínimo 0,5, ajustable con el uso real. Con puntaje bajo, rechazar y permitir reintentar en 30 segundos.
- Claves de reCAPTCHA (08-12-2026): las entrega el responsable del proyecto; la secreta se carga en Vault, nunca en el repositorio ni en el chat.
- Si Google no responde (08-12-2026): se permite el ingreso con usuario y contraseña, se mantiene el límite de intentos y se genera una alerta.
- Analítica de uso (08-12-2026): Google Analytics. El ID de medición lo entrega el responsable del proyecto. Se miden pantallas visitadas, uso de la carga de datos, errores y dispositivos.
- Mensaje de ingreso fallido (08-12-2026): «No fue posible ingresar», sin revelar si el usuario existe.

## Fuera de alcance

- Respaldos y recuperación de la base de datos. Es el mayor riesgo abierto: necesita un responsable antes de producción.

## Pendientes (no suponer respuestas)

- Directorio LDAP que se usará (versión posterior).
- Si esta versión usa doble factor junto con el usuario y la contraseña.
- Servidor de correo para el segundo factor.
- Recuperación de acceso si se pierde el segundo factor.
- Repositorio de artefactos para el módulo de doble factor (Nexus o Artifactory).
- Registro de imágenes.
- Cómo valida Jenkins Freestyle los pull requests y reporta a GitHub.
- Si Jenkins llama a Portainer por API o por webhook.
- Cómo llegan los secretos de Vault a los pods.
- Flujo y nombres de ramas.
- Retención de logs.
- Plazos de corrección por severidad y quién aprueba excepciones.
- Manifiestos (YAML, Kustomize o Helm), réplicas, escalado y estrategia de despliegue.
- Quién decide una reversa.
- Versión de Bootstrap (la referencia gráfica usa 5.3.0; confirmar si se usa esa o un parche posterior).
- Si la referencia vigente es static3 o static4 (el sitio muestra ambos nombres).
- Si los recursos de la referencia gráfica se enlazan desde ese servidor o se copian al proyecto.
- Si las pantallas actualizan partes sin recargar (por ejemplo, con HTMX).
- Navegadores y tamaños de pantalla soportados.
- Nivel de accesibilidad (propuesto: WCAG 2.2 AA).
- Cómo se comparten las sesiones entre réplicas.
- Google Analytics: revisar con el área legal si se requiere aviso o consentimiento, antes de activarlo en producción.
- Qué hacer si el navegador no puede cargar reCAPTCHA pero el servidor sí llega a Google.
