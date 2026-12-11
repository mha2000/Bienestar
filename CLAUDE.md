# Reglas del proyecto

Fuente única de versiones, decisiones y pendientes. Las skills en .claude/skills/ remiten aquí.

Arquetipo para proyectos del Ministerio de Educación de Chile (Mineduc).

## Cómo usar este arquetipo

1. Copia este repositorio para el proyecto nuevo.
2. Revisa los valores por defecto y registra los cambios en «Decisiones del proyecto».
3. Completa los requisitos (skill requisitos) y la matriz de permisos.
4. Resuelve los pendientes antes de diseñar lo que dependa de ellos.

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
| Requisitos y matriz de permisos | Responsable del producto | Mauricio (etapa MVP) |
| Arquitectura y modelo de datos | Área de arquitectura | Mauricio (etapa MVP) |
| Pantallas | Responsable del producto, con usuarios | Mauricio (etapa MVP) |
| Plan de un cambio | Líder técnico | Mauricio (etapa MVP) |
| Código | Otra persona del equipo | Mauricio (etapa MVP), ver «Decisiones del proyecto» |
| Pruebas de aceptación | Responsable del producto | Mauricio (etapa MVP) |
| Migración de datos | Responsable del producto | Mauricio (etapa MVP) |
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

- 10-12-2026 · DRS v0.2 aprobado de forma provisional para generar el MVP · Mauricio
- 10-12-2026 · Arquitectura y modelo de datos aprobados (.claude/skills/arquitectura/diseno-proyecto.md), con los agregados A-1 a A-5 · Mauricio
- 10-12-2026 · El MVP ingresa con usuario y contraseña propios, sin doble factor (RF-ACC-002 fuera del MVP) · Mauricio
- 10-12-2026 · D-1: Bootstrap 5.3.0, incluido con WebJars · Mauricio
- 10-12-2026 · D-2: recarga normal de página, sin HTMX · Mauricio
- 10-12-2026 · D-3: ramas `feature/E1-Pn-nombre` hacia `main` · Mauricio
- 10-12-2026 · D-4: accesibilidad WCAG 2.2 AA; sin Google Analytics en E1 (PA-29) · Mauricio
- 10-12-2026 · D-5: primer Administrador desde `.env` (ADMIN_LOGIN y ADMIN_CLAVE_TEMPORAL), con cambio obligatorio de clave · Mauricio
- 10-12-2026 · En la etapa MVP, Mauricio aprueba todas las etapas salvo producción. Lo que escribe Claude lo aprueba Mauricio; lo que modifica Mauricio requiere otro revisor · Mauricio
- 11-12-2026 · La cobertura mínima de 80 % se exige también en `mvn verify` (regla check de JaCoCo), excluida la clase de arranque BienestarApplication · Mauricio
- 11-12-2026 · D-P2-1: documentos adjuntos en disco (DOCUMENTOS_DIR) detrás de una interfaz; el almacenamiento de producción queda pendiente · Mauricio
- 11-12-2026 · D-P2-2: adjuntos PDF, JPEG y PNG, detectados por su contenido, hasta 10 MB · Mauricio
- 11-12-2026 · D-P2-4: documento.certificado se crea cuando se usen los certificados, no en E1 · Mauricio
- 11-12-2026 · D-P3-1: el módulo persona se crea en P4, con la administración de usuarios · Mauricio
- 11-12-2026 · D-P3-2: modo simulado de reCAPTCHA solo con el perfil local; con otro perfil la aplicación no parte · Mauricio
- 11-12-2026 · D-P3-3: la caída de Google reCAPTCHA genera un log ERROR con evento=RECAPTCHA_NO_DISPONIBLE y un evento de auditoría; la regla en Grafana se configura con el monitoreo · Mauricio
- 11-12-2026 · D-P3-4: logo del Mineduc copiado de staticv3 y hoja propia con sus azules; fuente del sistema hasta confirmar la licencia de Museo Sans · Mauricio
- 11-12-2026 · D-P3-5: contraseña de 12 a 64 caracteres; un rechazo de reCAPTCHA no suma intentos de clave; tiempos de espera con Google de 2 s y 3 s · Mauricio
- 11-12-2026 · Sesiones compartidas entre réplicas con Spring Session JDBC en PostgreSQL (A-4, aplicado en P3) · Mauricio

## Fuera de alcance

- Respaldos y recuperación de la base de datos y de los documentos adjuntos. Es el mayor riesgo abierto: necesita un responsable antes de producción.

## Pendientes (no suponer respuestas)

- Si la referencia gráfica vigente es static3 o static4.
- Navegadores y tamaños de pantalla soportados.
- Directorio LDAP.
- Si se usa doble factor, servidor de correo y recuperación de acceso.
- Repositorio de artefactos (Nexus o Artifactory) y registro de imágenes.
- Cómo valida Jenkins Freestyle los pull requests y reporta a GitHub.
- Si Jenkins llama a Portainer por API o por webhook.
- Cómo llegan los secretos de Vault a los pods.
- Retención de logs.
- Plazos de corrección por severidad y quién aprueba excepciones.
- Manifiestos (YAML, Kustomize o Helm), réplicas, escalado y estrategia de despliegue.
- Quién decide una reversa.
- Revisión legal de datos personales y de Google Analytics.
- Qué hacer si el navegador no puede cargar reCAPTCHA pero el servidor sí llega a Google.
- Almacenamiento de documentos adjuntos en producción, con varias réplicas: volumen compartido o almacenamiento de objetos.
- Análisis antivirus de los documentos adjuntos.
- Pantalla de consulta de la auditoría y quién puede verla.
- Plazos de conservación de eventos de auditoría y documentos (Ley 21.719).
- Claves de reCAPTCHA v3 para localhost y cada ambiente.
- Licencia de la fuente Museo Sans de la referencia gráfica.
- Regla de alerta en Grafana (desde Loki) para evento=RECAPTCHA_NO_DISPONIBLE.
