# Estado del proyecto · Sistema de Bienestar

Resumen de traspaso al 18-12-2026, para retomar en una sesión nueva. Las fuentes de verdad son CLAUDE.md (reglas y pendientes), docs/decisiones.md (decisiones), docs/plan-E1.md y docs/plan-E2.md (planes de etapa) y el plan de cada paso en docs/plan-E*-*.md.

## En qué quedamos

`main` está en `c7283d5` (pull request #17) y contiene E1 y E2-P1 a E2-P4 completos. E2-P2, E2-P3 y los pasos P4.1 y P4.2 de E2-P4 entraron con los pull requests #15 y #16, sin pull request propio: revisó Mauricio el 18-12-2026. La siguiente rama sale de `main`.

| Paso | Contenido | Plan | Pull request |
|---|---|---|---|
| P1 | Proyecto base, `.env`, PostgreSQL 16 en el puerto 5433, Spring Modulith y JaCoCo | docs/plan-E1.md | #3 |
| P2 | Auditoría y documentos adjuntos | docs/plan-E1-P2.md | #4 |
| P3 | Ingreso, reCAPTCHA v3, bloqueo por intentos y cambio de contraseña | docs/plan-E1-P3.md | #6 |
| P4 | Usuarios, perfiles y permisos (matriz 0.4), persona con RUT, correo de contraseña temporal, exportación | docs/plan-E1-P4.md | #7 |
| P5 | Consejo: sesiones, asistencia, acta firmada y acuerdos; módulo compartido `comun` | docs/plan-E1-P5.md | #8 |
| E1-ERR | Página de error común con código de seguimiento, apagado ordenado, página del ingress | docs/plan-E1-ERR.md | #9 |
| P6A | Catálogos simples con pantalla genérica, territorio oficial con CUT, fuentes en docs/fuentes, región del usuario y Coordinación regional | docs/plan-E1-P6A.md | #10 |
| Arquetipo | Skills, CLAUDE.md y .github actualizados desde skill_final | — | #12 |
| P6B | Nemónicos, beneficios y códigos contables; reglas y topes con versiones; parámetros; proceso anual y folios | docs/plan-E1-P6B.md | #13 |
| E2-P1 | Afiliados: ficha, búsqueda y exportación con alcance por región; correo de acceso separado y aviso de cambio de datos | docs/plan-E2-P1.md | #14 |
| E2-P2 | Solicitud de incorporación: folio, adjuntos, aprobación de la Jefatura y registro de la afiliación | docs/plan-E2-P2.md | #15 y #16 |
| E2-P3 | Estados, morosidad manual, habilitación y desafiliación con la resolución del Consejo | docs/plan-E2-P3.md | #15 y #16 |
| E2-P4 | Cuenta bancaria y catálogo de bancos de la CMF | docs/plan-E2-P4.md | #17 |

Última verificación (main): `mvn clean verify` en verde, con 75 pruebas unitarias y 328 de integración, y cobertura sobre 80 %. Migraciones Flyway: V1 a V20.

Módulos (Spring Modulith): auditoria, documento, persona, acceso, consejo, catalogo, afiliado, comun y web.

## Lo que sigue

1. **E2-P5 (cargas), en curso** en la rama local `feature/E2-P5-cargas` (sin subir): plan aprobado (docs/plan-E2-P5.md) con P5.1 (`efd188d`, V21), P5.2 (`8fd0160`: aprobar, rechazar, prórrogas, vigencia) y P5.3 (`22016c8`: pantallas PT-08) hechos, y P5.4 (seguridad y documentación) hecho. Falta que Mauricio dé permiso para subir la rama y abrir el pull request. Pendiente: pantalla para corregir una carga rechazada y sus datos personales (el servicio ya lo permite).
2. **E1-P6C:** prestaciones, coberturas e importación (RF-CAT-003). Espera el formato y una muestra del archivo (PA-11).
3. **E1-P7:** pipeline de Jenkins con Sonar, Dependency-Check y Trivy. Depende de los pendientes de CLAUDE.md sobre Jenkins, Sonar y el registro de imágenes.

## Pendientes de esta etapa

- **Pruebas manuales** de P4, P5, E1-ERR, P6A, P6B, E2-P1 a E2-P4 (sección 1 de cada plan). Las hace Mauricio en su PC, con su `.env` y el servidor de correo local.
- **Skills del proyecto:** actualizadas desde el arquetipo `skill_final` el 15-12-2026 (sus pull requests #6 a #8), con el procedimiento «Actualizar desde el arquetipo» de CLAUDE.md. Quedan pendientes la forma de aprobación del código en GitHub y la configuración del repositorio (CLAUDE.md, «Pendientes»).
- **Pendientes de CLAUDE.md:** entre ellos, el remitente y el SMTP de QA, Actuator y Prometheus, el ingress, la URL de producción de la API PDF y el responsable de revisar las fuentes oficiales.

## Forma de trabajo acordada

- **Plan primero:** cada paso se planifica (skill planificar) en docs/plan-E1-<paso>.md, con preguntas al responsable y propuestas S-n. No se toca código hasta que Mauricio aprueba. Las decisiones quedan como D-<paso>-n en docs/decisiones.md.
- **Un commit por paso** del plan, cada uno con `mvn clean verify` en verde, en una rama `feature/E1-<paso>-<nombre>` desde `main`. Nunca commits directos a `main`.
- **Pull request:** sin la CLI `gh`, y el formulario de GitHub del conector no se envía. Se sube la rama y se entrega un enlace de comparación con título y descripción ya completos. Mauricio crea e integra el pull request en GitHub. Después avisa «listo pull hacia main, verificar», y se comprueba que `main` tenga los commits y no haya diferencias con la rama.
- **Lo que escribe Claude lo aprueba Mauricio;** lo que modifica Mauricio requiere otro revisor (CLAUDE.md).
- **Preguntar antes** de cambiar una regla de protección (por ejemplo, `.gitignore`), descargar un archivo o tocar algo fuera del plan aprobado.

## Reglas para gastar menos tokens

Análisis del 18-12-2026: el gasto viene de conversaciones muy largas (contexto medio de ~525.000 tokens releído en cada llamada) y de retomarlas tras pausas, que reescribe todo el contexto.

- **Un chat por paso:** plan, implementación y pull request, y se cierra. El estado está en este archivo, en CLAUDE.md y en los planes. Si el contexto pasa de ~250.000 tokens, abrir un chat nuevo.
- **No dejar pausas largas con contexto grande:** antes de almorzar, de la noche o del fin de semana, cerrar el chat y retomar en uno nuevo.
- **Modelo:** Opus para planificar y decidir; Sonnet para implementar pasos mecánicos (la mitad del precio por token).
- **Escribir menos:** editar en lugar de reescribir archivos completos, planes y explicaciones breves, y `mvn clean verify` completo al cerrar el paso.
- **Hecho:** las decisiones fechadas pasaron de CLAUDE.md a docs/decisiones.md (18-12-2026), y CLAUDE.md bajó de 25 KB a 12 KB.
- **Pendiente de decidir:** documentar el DRS por etapa y no por paso, y desactivar los conectores sin uso en esta carpeta.

## Reglas de datos y secretos

- Nunca leer ni mostrar el `.env` de Mauricio; las claves van en `.env` (desarrollo) o en Vault, nunca en el repositorio ni en el chat.
- `docs/benef medicos y sub.txt` es un archivo de Mauricio que no se sube al repositorio.
- Las semillas de tablas paramétricas salen de fuentes oficiales, con copia y huella SHA-256 en docs/fuentes/ (criterio en `.claude/skills/arquitectura/datos-de-referencia.md`).
- Las pruebas usan solo datos inventados.

## Entorno local

- La carpeta está en OneDrive: a veces bloquea archivos de `target/` y `mvn clean` falla. Se borra `target` y se reintenta, esperando unos segundos si sigue bloqueado.
- Docker Desktop debe estar encendido para las pruebas de integración (Testcontainers).
- Herramientas instaladas: Java 21, Maven, Docker, Python y Word. No están `gh`, pandoc, LibreOffice ni pdftoppm.
- El `.docx` del DRS se regenera desde el `.md` con un script propio y se revisa abriéndolo en Word. Ese script está en una carpeta temporal y puede no existir en la sesión siguiente: si se cambia el DRS, hay que volver a prepararlo.
