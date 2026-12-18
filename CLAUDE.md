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

El registro está en docs/decisiones.md, una línea por decisión con fecha, número y quien aprueba. Las decisiones nuevas se agregan allí, no en este archivo. Léelo antes de planificar o cambiar un área ya decidida. Si una decisión cambia una regla de este archivo, la regla se actualiza aquí.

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
- Aviso a Finanzas cuando el propio afiliado cambie su cuenta (RN-055): en el MVP el afiliado no la edita; definirlo cuando exista el portal del afiliado (E2-P4).
- Código de banco que pida el listado de transferencias, si no es el código SBIF del catálogo (PA-11, E2-P4).
- API PDF (INT-14), detalle en .claude/skills/arquitectura/api-pdf.md: URL de producción (existe, falta entregarla), autenticación (la documentación no declara ninguna), sintaxis de las plantillas y de los parámetros, quién registra y versiona las plantillas, límites y tiempos de respuesta, y qué hacer si no responde.
