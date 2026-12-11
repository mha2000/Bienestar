# Plan del paso E1-P2 · Módulos auditoria y documento

Estado: **aprobado por Mauricio el 11-12-2026, incluidas D-P2-1 a D-P2-4** · Fecha: 11-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance (11-12-2026): P2.1 a P2.3 hechos y verificados con `mvn clean verify` (24 pruebas unitarias y 13 de integración en verde, regla de cobertura cumplida). Falta la prueba manual de P2.3: partir la aplicación con un `.env` propio y ver que Flyway aplica V1 y V2. Las pruebas de integración ya aplican ambas migraciones y validan el modelo JPA.

Ajustes al implementar:

- El disparador de `auditoria.evento` usa el código `restrict_violation`, que Spring traduce como violación de integridad.
- `NuevoEvento` rechaza campos sensibles solo cuando llevan texto, para admitir indicadores como `debeCambiarClave`.
- Guardar, leer y eliminar documentos exigen un usuario identificado, porque `creado_por` es obligatorio. Hasta P3 solo las pruebas tienen usuario (uno inventado).
- Al leer un documento se comprueba su huella: si el archivo cambió en disco, la lectura falla.

Parte de docs/plan-E1.md (paso P2) y del diseño aprobado (.claude/skills/arquitectura/diseno-proyecto.md).

## 1. Objetivo y comprobación

Dejar listos los dos módulos base de los que dependen los demás:

- **auditoria**: registra eventos de auditoría (quién, cuándo, qué, valores anterior y nuevo), solo por inserción.
- **documento**: guarda y entrega archivos adjuntos (en E1, el acta firmada del Consejo), con su huella y su registro en la base.

Se comprueba con `mvn clean verify` en verde: pruebas unitarias y de integración nuevas, límites de módulos y cobertura de 80 % o más.

## 2. Requisitos que cubre

| Requisito | Qué cubre P2 |
|---|---|
| RF-ACC-005 | Registro de eventos con usuario, fecha, módulo, entidad, acción y valores; si la auditoría falla, la operación se revierte; los eventos no se editan |
| RNF-008 | Base para que toda creación, cambio, baja y aprobación quede auditada (cada módulo la usa desde P3) |
| RN-032 | Documentos con borrado lógico; eventos sin borrado |
| RF-CSJ-001 (parte) | Adjuntar y descargar el acta firmada; la sesión del Consejo se hace en P5 |

Criterio de terminado: el de CLAUDE.md.

## 3. Módulos y límites

| Módulo | Paquete | Depende de | Interfaz pública |
|---|---|---|---|
| auditoria | `cl.mineduc.bienestar.auditoria` | ninguno | `Auditoria.registrar(...)`, `Auditoria.buscarPorEntidad(...)`, `EventoAuditoria`, `UsuarioActual` (interfaz que implementa acceso en P3) |
| documento | `cl.mineduc.bienestar.documento` | auditoria | `Documentos.guardar(...)`, `Documentos.abrir(...)`, `Documentos.eliminar(...)`, `DocumentoGuardado` |

- La implementación va en el subpaquete `internal` de cada módulo; `ModulosTest` controla los límites.
- **Auditoría sincrónica en la misma transacción** (no por eventos asíncronos): así, si no se puede guardar el evento, la operación completa se revierte (RF-ACC-005). `registrar` exige una transacción activa (`Propagation.MANDATORY`).
- **Usuario del evento:** auditoria declara la interfaz `UsuarioActual`. En P2 la implementación devuelve «sin usuario» (usuario_id nulo, permitido por el modelo para eventos del sistema). En P3 acceso la reemplaza con el usuario de la sesión.
- Sin endpoints HTTP en P2: el ingreso y los permisos llegan en P3, y las pantallas que adjuntan el acta, en P5. Así no queda ninguna URL expuesta sin control de acceso.

## 4. Pantallas

Ninguna en P2. [SUGERIDO] La consulta de auditoría en pantalla no está en la lista de pantallas de E1; se anota como pendiente.

## 5. Migraciones Flyway

Carpeta `src/main/resources/db/migration`, una migración por módulo, con un esquema PostgreSQL por módulo:

| Migración | Contenido |
|---|---|
| `V1__auditoria.sql` | Esquema `auditoria`; tabla `auditoria.evento` según la sección 10.4 del DRS (`id` identidad, `ocurrido_en`, `usuario_id?`, `modulo`, `entidad`, `entidad_id?`, `accion`, `antes? jsonb`, `despues? jsonb`); índices `(entidad, entidad_id)` y `ocurrido_en`; **disparador que rechaza UPDATE, DELETE y TRUNCATE** para garantizar que sea solo inserción también en la base |
| `V2__documento.sql` | Esquema `documento`; tabla `documento.documento` según la sección 10.4 (`tipo`, `nombre`, `mime`, `tamano`, `huella char(64)`, `ruta`, `entidad`, `entidad_id`), más las columnas de convención (`creado_en`, `creado_por`, `actualizado_en?`, `actualizado_por?`, `version`, `eliminado_en?`, `eliminado_por?`); índice `(entidad, entidad_id)` que excluye eliminados; CHECK `tamano > 0` |

- Son las primeras migraciones: no hay versión anterior con la que ser compatibles.
- `documento.certificado` **no** se crea en P2: no se usa en E1 y se agrega con los certificados (afiliados).

## 6. Diseño del módulo documento

- **Almacenamiento:** interfaz interna `AlmacenArchivos` con una implementación en disco. La carpeta se lee de la variable `DOCUMENTOS_DIR` (archivo `.env`); por defecto `./almacen-documentos`, que se agrega a `.gitignore`.
- **Nombres en disco:** se generan (UUID), nunca se usa el nombre que trae el usuario, para evitar rutas manipuladas. La columna `ruta` guarda la ruta relativa a `DOCUMENTOS_DIR`.
- **Huella:** SHA-256 del contenido (librería estándar de Java), guardada en `huella`.
- **Validaciones:** tipo detectado por el contenido (firma del archivo), no por la extensión; tipos y tamaño máximo configurables (ver sección 13, D-P2-2). Archivo vacío o fuera de esos límites: se rechaza con un mensaje claro.
- **Consistencia:** si falla la base, se borra el archivo recién escrito; si falla el disco, no se inserta la fila.
- **Borrado:** lógico (`eliminado_en`, `eliminado_por`); el archivo se conserva.
- **Auditoría:** se registran guardar, eliminar y descargar (`DESCARGAR` cumple el registro de consultas de RNF-007 para documentos de salud).
- **Límite HTTP:** `spring.servlet.multipart.max-file-size` y `max-request-size` iguales al máximo aprobado, para cuando existan pantallas.

## 7. Pruebas

| Clase | Tipo | Qué prueba |
|---|---|---|
| `AuditoriaIT` | Integración (Testcontainers, PostgreSQL 16) | RF-ACC-005: guarda usuario, fecha y valores anterior y nuevo; la consulta por entidad los devuelve; UPDATE y DELETE sobre `auditoria.evento` fallan; si el evento no se puede guardar, la operación del llamador se revierte; sin transacción activa, `registrar` falla |
| `DocumentosIT` | Integración | Guardar y abrir devuelve el mismo contenido y la misma huella; eliminar es lógico; cada operación deja su evento de auditoría |
| `ValidadorArchivoTest` | Unitaria | Tipo permitido y no permitido (por contenido, también con extensión engañosa), vacío, sobre el máximo |
| `AlmacenEnDiscoTest` | Unitaria | Escribe, lee y borra en una carpeta temporal; nunca escribe fuera de `DOCUMENTOS_DIR` |
| `ModulosTest` | Unitaria | Límites: documento depende solo de auditoria; auditoria de nadie |

- Las pruebas citan el requisito en `@DisplayName` (formato RF-XXX-nnn).
- Archivos de prueba generados en la misma prueba (bytes inventados); ningún documento real.
- [SUGERIDO] Un solo contenedor PostgreSQL compartido por todas las clases `*IT` (configuración de prueba común), para que no se levante uno por clase. `BaseDeDatosIT` pasa a usarla.

## 8. Seguridad y datos personales

- Sin endpoints en P2 (ver sección 3).
- Auditoría: `antes` y `despues` nunca deben contener contraseñas, hashes ni tokens. [SUGERIDO] `registrar` rechaza claves con nombres sensibles (`clave`, `password`, `token`, `hash`, `secret`) para que un error del llamador no las guarde.
- Los documentos pueden tener datos de salud: el acceso queda detrás de los permisos de cada módulo dueño (desde P3) y cada descarga se audita.
- Logs: sin contenido de archivos, nombres originales ni valores de auditoría.
- **Aviso OneDrive:** en desarrollo, `almacen-documentos` queda dentro de la carpeta sincronizada; usar solo archivos inventados.

## 9. Impacto en pipeline, operación y logs

- Jenkins, Sonar y escaneos: sin cambios (P7). La cobertura de 80 % ya se exige en `mvn verify`.
- Kubernetes: el almacenamiento en disco local de un pod **no sirve con varias réplicas**. El almacenamiento de producción queda pendiente (sección 13); la interfaz `AlmacenArchivos` permite cambiarlo sin tocar el resto.
- `.env.example`: se agrega `DOCUMENTOS_DIR`.
- Respaldo: los documentos también necesitan respaldo; se suma al riesgo abierto de CLAUDE.md.

## 10. Rama y pull request

- Rama `feature/E1-P2-auditoria-documento` (D-3), creada desde `main` después de integrar P1 (D-P2-3).
- Un pull request hacia `main` que cita RF-ACC-005 y RF-CSJ-001.

## 11. Reversa

Revertir el pull request. En desarrollo, recrear la base (`docker compose down -v`) y borrar `almacen-documentos`. No hay datos reales ni producción.

## 12. Pasos

| Paso | Contenido | Verificación | Commit |
|---|---|---|---|
| P2.1 | Configuración común de pruebas con un contenedor compartido | `mvn clean verify` | 1 |
| P2.2 | auditoria: migración V1, API, implementación y pruebas | `mvn clean verify` | 1 |
| P2.3 | documento: migración V2, almacenamiento, validación, API y pruebas; `DOCUMENTOS_DIR` en `.env.example` y `.gitignore` | `mvn clean verify` y prueba manual: la aplicación parte con `.env` y Flyway aplica V1 y V2 | 1 |
| P2.4 | Documentación: avance en plan-E1.md, pendientes en CLAUDE.md, README | Revisión | 1 |

## 13. Por confirmar con esta aprobación

| N.º | Propuesta | Origen |
|---|---|---|
| D-P2-1 | Almacenamiento en disco detrás de una interfaz, carpeta `DOCUMENTOS_DIR`; el de producción (volumen compartido o almacenamiento de objetos) queda pendiente en CLAUDE.md | [SUGERIDO]; el DRS no lo define |
| D-P2-2 | Tipos y tamaño de adjuntos: PDF, JPEG y PNG, máximo 10 MB | [SUGERIDO] RF-POR-002 («PDF o imagen; 10 MB») |
| D-P2-3 | La rama se crea desde `main` cuando P1 esté integrado; no se empieza antes | Decisión del 11-12-2026 |
| D-P2-4 | `documento.certificado` se crea cuando se usen los certificados, no en P2 | Plan E1: documento en E1 solo adjunta el acta |

## 14. Pendientes

- Almacenamiento de documentos en producción (Kubernetes con réplicas) y su respaldo.
- Pantalla de consulta de auditoría (no figura en E1).
- Plazos de conservación de eventos y documentos (Ley 21.719, revisión legal).
- Análisis antivirus de adjuntos: el DRS no lo menciona.
