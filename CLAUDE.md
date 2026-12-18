# Reglas del proyecto

Fuente única de versiones, decisiones y pendientes. Las skills en .claude/skills/ remiten aquí.

Arquetipo para proyectos del Ministerio de Educación de Chile (Mineduc).

## Cómo usar este arquetipo

1. Crea el repositorio del proyecto con «Use this template» desde el arquetipo, en la organización del equipo y con la visibilidad que indica la skill revision (configuracion-github.md). Agrega el arquetipo como remoto para actualizarlo después (ver «Actualizar desde el arquetipo»).
2. Revisa los valores por defecto y registra los cambios en «Decisiones del proyecto».
3. Completa los requisitos (skill requisitos) y la matriz de permisos.
4. Resuelve los pendientes antes de diseñar lo que dependa de ellos.

## Actualizar desde el arquetipo

El arquetipo mejora con lo que aprende cada proyecto. Para traer esas mejoras sin perder lo propio del proyecto:

1. El proyecto tiene el arquetipo como remoto: `git remote add arquetipo <dirección del arquetipo>`. En este proyecto: https://github.com/mha2000/skill_final.git.
2. Al empezar cada etapa, o cuando el arquetipo publique cambios, compara: `git fetch arquetipo` y `git diff HEAD arquetipo/main -- .claude/skills .github .gitignore .gitattributes`.
3. Adopta los cambios en una rama y un pull request propios («Actualizar desde el arquetipo al <fecha>»). Nunca integres el arquetipo completo: solo los archivos genéricos.
4. Lo propio del proyecto no se reemplaza; se revisa a mano:
   - CLAUDE.md: copia las reglas nuevas, conservando las decisiones, pendientes, nombres y valores del proyecto.
   - Archivos que solo existen en el proyecto: diseno-proyecto.md, requisitos-proyecto.md, la matriz de permisos completa y los planes en docs/.
5. Si una regla nueva del arquetipo choca con una decisión del proyecto, prevalece la decisión registrada; si conviene cambiarla, se decide y se registra.
6. Al revés: si el proyecto aprende algo útil para otros, propónlo al arquetipo con su propio pull request.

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
| Generación de PDF | API PDF del Mineduc (api-pdf), con plantillas HTML (.claude/skills/arquitectura/api-pdf.md) |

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
- Nunca subir al repositorio planillas, volcados ni archivos con datos reales. Las pruebas usan datos anonimizados. Excepción: copias de fuentes oficiales públicas, sin datos personales, en docs/fuentes/ (ver datos-de-referencia.md en la skill arquitectura).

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

Aprobación del código en GitHub:

- GitHub no permite aprobar un pull request propio. Si Claude sube las ramas con la cuenta del responsable, ese responsable aparece como autor y no puede registrar la aprobación que exige «Código: otra persona del equipo».
- Cada proyecto elige una de estas formas y la registra en «Decisiones del proyecto»:
  1. Cuenta de servicio para Claude (recomendada): Claude sube las ramas y abre los pull requests con una cuenta propia, sin permiso para integrar en la rama principal; el responsable revisa y aprueba en GitHub.
  2. Segundo revisor: otra persona del equipo aprueba cada pull request en GitHub.
- Mientras no exista ninguna de las dos, cada pull request indica en su descripción quién lo revisó y cuándo, y la protección de la rama principal no puede exigir aprobaciones (ver la skill revision). Es la situación de este proyecto (ver «Pendientes»).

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
- Generación de PDF: API PDF del Mineduc. Desarrollo local y QA usan https://webdockerdesa.mineduc.cl/api-pdf; producción tiene su propia URL. La URL se configura por ambiente, nunca fija en el código. Definición y uso en .claude/skills/arquitectura/api-pdf.md.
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
- 12-12-2026 · Respuestas a las preguntas abiertas y a las condiciones del Anexo D.8 del DRS, y reglas agrupadas por proceso, en docs/decisiones-DRS-2026-12-12.md e incorporadas al DRS en .md (no en el .docx) · Mauricio
- 12-12-2026 · Afiliación: funcionarios a contrata o de planta, y jubilados que fueron funcionarios del Ministerio (con una marca si no estuvieron afiliados antes de jubilar); todos completan el formulario; aprueba la jefa de Bienestar, ya no el Consejo, y registra el perfil Beneficios · Mauricio
- 12-12-2026 · Pasivo y Jubilado son la misma situación laboral y se unifican · Mauricio
- 12-12-2026 · No puede haber boletas duplicadas; reemplaza a RN-009 · Mauricio
- 12-12-2026 · El pago lo genera siempre Finanzas y lo envía al banco el jefe de Finanzas, con doble aprobación; reemplaza a RN-043 · Mauricio
- 12-12-2026 · Por el momento, la misma persona del perfil Beneficios puede crear y aprobar una solicitud (excepción temporal a RN-033) · Mauricio
- 12-12-2026 · Logs: se conservan un mes; el pipeline de Jenkins pasa por Sonar, validación de código y análisis de vulnerabilidades, y la imagen queda en un registro de imágenes (PA-26) · Mauricio
- 12-12-2026 · Ambientes: desarrollo, QA y operaciones, provistos por TI del Ministerio en su data center (PA-24) · Mauricio
- 12-12-2026 · Respaldo diario de la base de datos y recuperación en 24 horas laborales (PA-17) · Mauricio
- 14-12-2026 · Se aprueban los cambios del 12-12-2026 al DRS; el .md y el .docx quedan al día · Mauricio
- 14-12-2026 · Perfiles del MVP: Supervisor pasa a Jefatura de Bienestar, Registro y validación a Beneficios (también para el apoyo) y Contador a Finanzas; se agrega Jefe de Finanzas (sección 4 del DRS y matriz de permisos 0.3) · Mauricio
- 14-12-2026 · Las dos aprobaciones de cada pago son de la Jefatura de Bienestar y del Jefe de Finanzas (RN-054) · Mauricio
- 14-12-2026 · D-P4-1: los permisos guardan, además del CRUD, Aprobar, Exportar y Alcance (Total, Región, Propio) · Mauricio
- 14-12-2026 · D-P4-2: el Administrador crea los usuarios y la Jefatura de Bienestar aprueba su ingreso · Mauricio
- 14-12-2026 · D-P4-3: la región del usuario se agrega en P6, con el catálogo de regiones · Mauricio
- 14-12-2026 · D-P4-4: la contraseña temporal se genera y se envía por correo al correo institucional (INT-03); en desarrollo, un servidor de prueba local sin clave · Mauricio
- 14-12-2026 · D-P4-5: exportan las jefaturas (Jefatura de Bienestar y Jefe de Finanzas), a CSV y Excel · Mauricio
- 14-12-2026 · D-P4-6: los cambios de permisos rigen desde el próximo ingreso; desactivar un usuario cierra sus sesiones · Mauricio
- 14-12-2026 · D-P5-1: la sesión del Consejo es Ordinaria o Extraordinaria · Mauricio
- 14-12-2026 · D-P5-2: se registran los nombres de los asistentes; los integrantes se escriben en cada sesión, con nombre y representación y sin RUT, y se marca quién asistió · Mauricio
- 14-12-2026 · D-P5-3: la materia del acuerdo es texto libre, de hasta 30 caracteres · Mauricio
- 14-12-2026 · D-P5-4: la sesión y sus acuerdos se pueden modificar aun con el acta aprobada, con auditoría · Mauricio
- 14-12-2026 · Plan de P5 aprobado con S-1 a S-6 (docs/plan-E1-P5.md): año de la fecha y número siguiente; sin quórum no hay acuerdos; el acta se aprueba en una sesión posterior con quórum; permisos de la matriz 0.4; integrantes propuestos de la sesión anterior; módulo compartido comun para exportar · Mauricio
- 14-12-2026 · D-P6-1: P6 se divide en P6A (catálogos simples, territorio y región del usuario) y P6B (nemónicos, beneficios, reglas y topes, prestaciones, parámetros, proceso anual y folios) · Mauricio
- 14-12-2026 · D-P6-2: las listas públicas (territorio, AFP e IPS, Fonasa e Isapres, instituciones) se siembran en Flyway desde su fuente oficial · Mauricio
- 14-12-2026 · D-P6-3: todos los catálogos tienen activo; un valor desactivado no se ofrece, pero se sigue viendo en los registros anteriores · Mauricio
- 14-12-2026 · D-P6-4: PT-05 es una pantalla genérica (lista de catálogos, grilla y ficha) · Mauricio
- 14-12-2026 · D-P6-5: perfil Coordinación regional con la matriz 0.4; un perfil de alcance regional exige la región del usuario · Mauricio
- 14-12-2026 · D-P6-6: la comuna lleva su código único territorial (CUT) · Mauricio
- 14-12-2026 · Plan de P6A aprobado con S-1 a S-4 (docs/plan-E1-P6A.md): códigos CUT; desactivar con N y reactivar con M; solo Isapres abiertas en la semilla; no se desactiva un valor del que dependen otros activos · Mauricio
- 15-12-2026 · Las fuentes oficiales usadas en las semillas se guardan en docs/fuentes/ con su huella SHA-256; excepción en .gitignore solo para docs/fuentes/*.xls (criterio en .claude/skills/arquitectura/datos-de-referencia.md) · Mauricio
- 15-12-2026 · Plan E1-ERR aprobado (docs/plan-E1-ERR.md): página de error común con mensaje por estado (400, 403, 404, 405, 413, 500 y 503), sin detalle técnico; código de seguimiento de 8 caracteres en cada log y en la página de 500 y 503; apagado ordenado; página del ingress para 502, 503 y 504 en despliegue/ingress/ · Mauricio
- 14-12-2026 · Los PDF del sistema (comprobantes, liquidación, comprobante de egreso y certificados) se generan con la API PDF del Mineduc, https://webdockerdesa.mineduc.cl/api-pdf/swagger-ui.html en desarrollo, accesible desde el PC de desarrollo local y usada también por QA; producción tiene su propia URL. La URL se configura por ambiente, nunca fija en el código. Se registra una plantilla HTML por sistema y nombre (POST /pdf) y se genera con POST /pdf/generar (JSON) o /pdf/obtener-pdf (el PDF) (INT-14) · Mauricio

- 15-12-2026 · Actualización desde el arquetipo skill_final al 15-12-2026 (sus pull requests #6 a #8): skills genéricas, procedimiento «Actualizar desde el arquetipo», «Aprobación del código en GitHub» y plantilla de pull request; se conservan los archivos propios del proyecto · Mauricio
- 15-12-2026 · Se agregan .github/CODEOWNERS, con @mha2000 como dueño de los archivos sensibles, y la regla docs/fuentes/*.pdf binary en .gitattributes · Mauricio
- 15-12-2026 · D-P6B-1: P6B trae nemónicos, beneficios, códigos contables, reglas y topes, parámetros, proceso anual y folios (RF-CAT-002 y 004); prestaciones, coberturas e importación pasan a P6C, cuando llegue PA-11 · Mauricio
- 15-12-2026 · D-P6B-2: nemónicos, beneficios, códigos contables, reglas y parámetros no se siembran en Flyway; se cargan por pantalla o con la migración de datos · Mauricio
- 15-12-2026 · D-P6B-3: toda regla de beneficio y todo parámetro nuevo exige el acuerdo del Consejo (RN-037); las filas migradas pueden no tenerlo · Mauricio
- 15-12-2026 · Plan de P6B aprobado con S-1 a S-6 (docs/plan-E1-P6B.md): nemónico en mayúsculas; lo vigente se cambia con una versión nueva; copiar año; dos años abiertos a la vez y abrir o cerrar con M; parámetros sin lista fija (TOPE_ANUAL_AFILIADO); vigencias validadas en el servicio, sin btree_gist · Mauricio
- 16-12-2026 · D-E2-1: el ensayo de migración de afiliados y cargas es un proceso de importación probado solo con datos inventados; lo ejecuta Mauricio en su PC con datos enmascarados · Mauricio
- 16-12-2026 · D-E2-2: hasta que existan los descuentos (E4), la morosidad es una marca manual de la Jefatura de Bienestar, con motivo e historial, que recalcula la habilitación · Mauricio
- 16-12-2026 · D-E2-3: la región de un afiliado es la de la comuna de su unidad; sin unidad o sin comuna, no lo ve ninguna Coordinación regional · Mauricio
- 16-12-2026 · D-E2-4: el banco de la cuenta bancaria sale de un catálogo sembrado desde la lista oficial de la CMF, con copia y huella en docs/fuentes · Mauricio
- 16-12-2026 · Plan de E2 aprobado con S-1 a S-5 (docs/plan-E2.md): plan y pull request por paso en ramas `feature/E2-Pn-nombre`; sin habilitación manual excepcional en E2; solo la renuncia exige acuerdo del Consejo; aviso de vencimiento en una sola réplica; importación desde CSV en UTF-8 · Mauricio
- 16-12-2026 · D-E2-P1-1: a quien ya está afiliado hoy lo registra solo la Jefatura de Bienestar, con su fecha de afiliación; los afiliados nuevos entran por la solicitud de incorporación (E2-P2) · Mauricio
- 16-12-2026 · D-E2-P1-2: la Coordinación regional ve la ficha completa de los afiliados de su región, en solo lectura · Mauricio
- 16-12-2026 · Plan de E2-P1 aprobado con S-1 a S-6 (docs/plan-E2-P1.md): campos obligatorios, con calidad jurídica opcional para jubilados; RUT no editable; una dirección particular, una laboral y varios contactos; exportación sin datos particulares, AFP ni Isapre; sin pestaña Historial en P1; título y SERBIMA ocultos hasta PA-07 · Mauricio
- 16-12-2026 · D-E2-P1-3: el correo que recibe las contraseñas temporales es propio del usuario (acceso.usuario.correo_acceso) y solo se cambia desde Usuarios, sin autocompletado; la confirmación del reseteo muestra la dirección. Ninguna credencial se envía a un correo editable desde otro módulo (hallazgo de la revisión de seguridad de E2-P1) · Mauricio
- 16-12-2026 · D-E2-P1-4: cuando cambia cualquier dato personal, se avisa a la persona en su primer correo registrado (persona.primer_correo), que ninguna pantalla modifica; el aviso dice qué cambió, sin los valores · Mauricio
- 17-12-2026 · D-E2-P2-1: el formulario de afiliación no trae sexo ni institución; los completa Beneficios al ingresar la solicitud · Mauricio
- 17-12-2026 · D-E2-P2-2: para pasar a la Jefatura, la solicitud de incorporación exige formulario firmado, última liquidación de sueldo y designación de beneficiario; la REX de cargas es opcional · Mauricio
- 17-12-2026 · D-E2-P2-3: la fecha de afiliación es el día en que la Jefatura aprueba la solicitud; la del primer descuento se registra aparte · Mauricio
- 17-12-2026 · D-E2-P2-4: la cuenta bancaria del formulario se ingresa en E2-P4; en E2-P2 queda solo en el formulario adjunto · Mauricio
- 17-12-2026 · Plan de E2-P2 aprobado con S-1 a S-5 (docs/plan-E2-P2.md): la Jefatura puede devolver una solicitud; quien la ingresó no la aprueba; aprobar exige crear y aprobar con un mismo perfil; una solicitud abierta por persona; la Coordinación regional no ve solicitudes · Mauricio
- 18-12-2026 · D-E2-P2-5: al registrar la afiliación de una persona que ya estaba en el sistema, lo que la solicitud trae en blanco no borra lo que tenía y sus contactos se conservan; la registra Beneficios o la Jefatura, con la fecha del primer descuento, que no puede ser anterior a la aprobación · Mauricio
- 18-12-2026 · Plan de E2-P3 aprobado con S-1 a S-5 (docs/plan-E2-P3.md): estado Desafiliado para las bajas que no son renuncia ni fallecimiento; la Jefatura y Beneficios registran la solicitud de renuncia; una baja no se deshace (se anula el registro y se presenta una solicitud nueva); sin aviso en pantalla sobre la devolución de aportes; la baja no puede ser futura ni anterior a la afiliación · Mauricio
- 18-12-2026 · Plan de E2-P4 aprobado con S-1 a S-8 (docs/plan-E2-P4.md): una cuenta en uso y las anteriores como historial; la registran Finanzas y la Jefatura; queda pendiente hasta que la apruebe el Jefe de Finanzas, que no es quien la registró; número enmascarado salvo para Finanzas; tipos Corriente, Vista, Ahorro y Cuenta RUT; aviso por correo sin el número; pantalla propia desde la ficha; lista de bancos descargada de la CMF con permiso previo (D-E2-P4-1) · Mauricio

## Fuera de alcance

- Respaldos y recuperación de la base de datos y de los documentos adjuntos. Los objetivos están definidos (respaldo diario, recuperación en 24 horas laborales, PA-17), pero sigue siendo el mayor riesgo abierto: necesita un responsable antes de producción.

## Pendientes (no suponer respuestas)

- Si la referencia gráfica vigente es static3 o static4.
- Navegadores y tamaños de pantalla soportados.
- Directorio LDAP.
- Si se usa doble factor, servidor de correo y recuperación de acceso.
- Repositorio de artefactos (Nexus o Artifactory), nombre del registro de imágenes y pasos del pipeline de Jenkins (PA-26).
- Cómo valida Jenkins Freestyle los pull requests y reporta a GitHub.
- Si Jenkins llama a Portainer por API o por webhook.
- Cómo llegan los secretos de Vault a los pods.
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
- Actuator y Micrometer con Prometheus (métricas, sondas y alerta por tasa de errores 5xx en Grafana), con el monitoreo y el despliegue (S-3 de E1-ERR).
- Responsable y frecuencia de revisión de las tablas paramétricas de fuente oficial (AFP, Isapres, territorio) y de la normativa que afecta al sistema.
- Configuración del ingress para entregar despliegue/ingress/no-disponible.html en 502, 503 y 504, con los manifiestos.
- Qué cuenta como «interés» en RN-057: registros propios, de sus cargas o de parientes declarados.
- Correo (INT-03): remitente oficial y servidor SMTP de QA y operaciones.
- Forma de aprobación del código en GitHub: cuenta de servicio para Claude o segundo revisor. Mientras tanto, Claude sube las ramas con la cuenta de Mauricio y cada pull request indica quién lo revisó y cuándo.
- Repositorio en GitHub (skill revision, configuracion-github.md): hoy mha2000/Bienestar es público y está en una cuenta personal. Decidir si pasa a privado o interno, en una organización del equipo, o registrar la aprobación de que sea público; y aplicar la protección de main, el escaneo de secretos y la integración con merge commit.
- P6C: prestaciones, coberturas e importación (RF-CAT-003); espera el formato y una muestra del archivo de prestaciones (PA-11).
- Significado de «tope sobre el valor pagado» (tope_por_valor_pagado) en el cálculo de RF-BEN-002, según el reglamento; y si la carencia distingue por sistema de salud (RF-CAT-004 la menciona; el diccionario la deja en el beneficio).
- Valores reales de nemónicos, beneficios, códigos contables (PA-28), topes y parámetros, como TOPE_ANUAL_AFILIADO: los carga Mauricio por pantalla o llegan con la migración (D-P6B-2).
- Si un proceso anual cerrado se puede reabrir y quién lo autoriza (hoy no se reabre).
- Regla de alerta en Grafana (desde Loki) para evento=AVISO_CAMBIO_NO_ENVIADO: el cambio de datos se guardó, pero el aviso a la persona no salió.
- Qué hacer con el aviso de cambio de datos cuando la persona no tiene ningún correo, o cuando su primer correo ya no le pertenece: quién puede corregir esa dirección y con qué verificación (D-E2-P1-4).
- Si debe auditarse quién consulta la ficha de un afiliado, además de quién la modifica o la exporta (Ley 21.719).
- Solicitud de incorporación aprobada que ya no se puede registrar (la persona se afilió por otra vía o un catálogo se desactivó): hoy solo se avisa y la solicitud sigue abierta; definir quién la cierra y cómo (E2-P2).
- Si los jubilados usan otro formulario de afiliación (RN-049), cómo llegan las solicitudes por correo y si se avisa el resultado a quien postuló (E2-P2).
- Aviso a la persona cuando se registra su baja o su morosidad, y qué hacer con sus préstamos y descuentos vigentes al desafiliarla (E2-P3; depende de E4 y E5).
- Si una baja registrada por error se corrige solo anulando el registro o necesita un procedimiento propio, y quién lo autoriza (S-3 de E2-P3).
- API PDF (INT-14), detalle en .claude/skills/arquitectura/api-pdf.md: URL de producción (existe, falta entregarla), autenticación (la documentación no declara ninguna), sintaxis de las plantillas y de los parámetros, quién registra y versiona las plantillas, límites y tiempos de respuesta, y qué hacer si no responde.
