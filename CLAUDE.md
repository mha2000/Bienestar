# Reglas del proyecto

Fuente única de versiones, decisiones y pendientes. Las skills en .claude/skills/ remiten aquí.

Arquetipo para proyectos del Ministerio de Educación de Chile (Mineduc).

## Cómo usar este arquetipo

1. Copia este repositorio para el proyecto nuevo.
2. Revisa los valores por defecto y registra los cambios en «Decisiones del proyecto».
3. Completa los requisitos (skill requisitos) y la matriz de permisos.
4. Resuelve los pendientes antes de diseñar lo que dependa de ellos.

## Herramientas de desarrollo

- Servidor de lenguaje Java para Claude Code: JDT.LS 1.64.0 con un JDK 25 solo para el servidor (variable `JDTLS_JAVA_HOME`; los proyectos siguen en Java 21), solo Windows, instalación manual y sin Python ni scripts de PowerShell. Guía en `docs/jdtls.md` y lanzador en `herramientas/jdtls/jdtls.bat`. Se instala una vez por computador.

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
- Despliegue: Kubernetes con Portainer, desde Jenkins. Todo sistema pasa a producción en Kubernetes.
- Secretos: Vault. Monitoreo: Prometheus, Grafana Alloy, Loki, Grafana.
- No fijar a mano las versiones que gestiona Spring Boot sin justificarlo. No cambiar versiones sin aprobación.

## Criterios de bloqueo

- Quality Gate de Sonar, con cobertura mínima de 80 % sobre todo el proyecto.
- Dependency-Check y Trivy: bloquean vulnerabilidades altas y críticas.

## Reglas generales

- Nada de secretos en el código, los commits ni los logs.
- Nadie integra su propio cambio sin la aprobación de otra persona.
- No desplegar en producción sin aprobación de DevOps.
- Nunca subir al repositorio planillas, volcados ni archivos con datos reales. Las pruebas usan datos anonimizados.

## Aprobaciones por etapa

Roles propuestos; confirma y anota el nombre en cada proyecto.

| Etapa | Aprueba | Nombre |
|---|---|---|
| Requisitos y matriz de permisos | Responsable del producto | <nombre> |
| Arquitectura y modelo de datos | Área de arquitectura | <nombre> |
| Pantallas | Responsable del producto, con usuarios | <nombre> |
| Plan de un cambio | Líder técnico | <nombre> |
| Código | Otra persona del equipo | <nombre> |
| Pruebas de aceptación | Responsable del producto | <nombre> |
| Migración de datos | Responsable del producto | <nombre> |
| Producción | DevOps | <nombre> |

## Criterio de terminado por tarea

- Cumple sus criterios de aceptación, con pruebas que citan el requisito.
- Pull request que cita el requisito, aprobado por otra persona.
- Controles de CLAUDE.md en verde.
- Documentación actualizada y sin datos reales ni secretos.

## Valores por defecto

- Referencia gráfica: la del Mineduc, https://staticv3.mineduc.cl/
- Autenticación: usuario y contraseña propios del sistema; LDAP sobre conexión cifrada como evolución.
- Inicio de sesión: reCAPTCHA v3 (por puntaje). NUNCA desafíos de identificar imágenes.
- Intentos de clave: máximo 3 fallidos. Al tercero, bloqueo de 15 minutos, con desbloqueo automático o antes por el Administrador. El contador se reinicia al ingresar bien.
- Puntaje de reCAPTCHA: mínimo 0,5, ajustable con el uso real. Con puntaje bajo, rechazar y permitir reintentar en 30 segundos.
- Claves de reCAPTCHA: las entrega el responsable del proyecto; la secreta va en Vault, nunca en el repositorio ni en un chat.
- Si Google no responde: se permite el ingreso con usuario y contraseña, se mantiene el límite de intentos y se genera una alerta.
- Mensaje de ingreso fallido: «No fue posible ingresar», sin revelar si el usuario existe.
- Analítica de uso: Google Analytics. El ID de medición lo entrega el responsable del proyecto. Se miden pantallas visitadas, uso de las funciones principales, errores y dispositivos.

## Decisiones del proyecto

- <fecha · decisión · quién la tomó>

## Fuera de alcance

- Respaldos y recuperación de la base de datos. Es el mayor riesgo abierto: necesita un responsable antes de producción.

## Pendientes (no suponer respuestas)

- Versión de Bootstrap (la referencia gráfica usa 5.3.0) y si sus recursos se enlazan o se copian.
- Si la referencia gráfica vigente es static3 o static4.
- Si las pantallas actualizan partes sin recargar (por ejemplo, con HTMX).
- Navegadores y tamaños de pantalla soportados.
- Nivel de accesibilidad (propuesto: WCAG 2.2 AA).
- Directorio LDAP.
- Si se usa doble factor, servidor de correo y recuperación de acceso.
- Repositorio de artefactos (Nexus o Artifactory) y registro de imágenes.
- Cómo valida Jenkins Freestyle los pull requests y reporta a GitHub.
- Si Jenkins llama a Portainer por API o por webhook.
- Cómo llegan los secretos de Vault a los pods.
- Cómo se comparten las sesiones entre réplicas.
- Flujo y nombres de ramas.
- Retención de logs.
- Plazos de corrección por severidad y quién aprueba excepciones.
- Manifiestos (YAML, Kustomize o Helm), réplicas, escalado y estrategia de despliegue.
- Quién decide una reversa.
- Revisión legal de datos personales y de Google Analytics.
- Qué hacer si el navegador no puede cargar reCAPTCHA pero el servidor sí llega a Google.
