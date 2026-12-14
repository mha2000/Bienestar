# Plan del paso E1-P5 · Consejo Administrativo

Estado: **aprobado por Mauricio el 14-12-2026, con D-P5-1 a D-P5-4 y S-1 a S-6** · Fecha: 14-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance (14-12-2026): P5.1 a P5.6 hechos y verificados con `mvn clean verify` (66 pruebas unitarias y 89 de integración en verde, regla de cobertura cumplida). Falta la prueba manual de la sección 1.

Ajustes al implementar:

- `consejo.sesion_integrante.orden` es `int`, el tipo que Hibernate usa para el orden de una lista.
- Al modificar una sesión sin número se conserva el actual, si no cambia el año.
- Número de acuerdo de 1 a 999 y texto de hasta 4000 caracteres.
- Un registro que no existe responde 404 («La página solicitada no existe») en todas las pantallas.
- El menú muestra «Consejo » Sesiones y acuerdos» a quien tiene V en P-03.

Parte de docs/plan-E1.md (paso P5), de la sección 6.17 del DRS (RF-CSJ-001 y 002), de RN-032, RN-036 y RN-037, de las tablas `consejo.sesion` y `consejo.acuerdo` (sección 10.4) y de la matriz de permisos 0.4 (P-03, PT-16).

Respuestas del 14-12-2026, que se registran como decisiones al aprobar:

- **D-P5-1:** la sesión es Ordinaria o Extraordinaria.
- **D-P5-2:** se registran los nombres de los asistentes. Los integrantes se escriben en cada sesión, con nombre y representación y sin RUT, y se marca quién asistió.
- **D-P5-3:** la materia del acuerdo es texto libre, de hasta 30 caracteres.
- **D-P5-4:** la sesión y sus acuerdos se pueden modificar aun con el acta aprobada; cada cambio queda auditado con sus valores anterior y nuevo.

## 1. Objetivo y comprobación

Que la Jefatura de Bienestar y Beneficios registren las sesiones del Consejo con su asistencia, el acta firmada y su aprobación, y los acuerdos de cada sesión. Que cualquier módulo pueda, desde ahora, citar el acuerdo que respalda una regla, un parámetro o una resolución (RN-037).

Se comprueba así:

- `mvn clean verify` en verde, con las pruebas de la sección 7 y cobertura de 80 % o más.
- Prueba manual:
  1. Una persona de Beneficios crea la sesión N.º 1 con cinco integrantes y tres asistentes, y registra un acuerdo.
  2. La Jefatura de Bienestar adjunta el acta firmada.
  3. Se crea la sesión N.º 2, sin quórum, y no admite acuerdos.
  4. Se agrega un asistente a la sesión N.º 2; ahora tiene quórum y en ella se registra la aprobación del acta de la N.º 1.
  5. Finanzas ve todo, pero no modifica.

## 2. Requisitos que cubre

| Requisito | Qué cubre P5 |
|---|---|
| RF-CSJ-001 | Sesión con número, año, fecha, tipo, integrantes, asistentes, acta firmada adjunta y la sesión en que se aprobó el acta |
| RF-CSJ-002 | Acuerdos de cada sesión, con su consulta y la sección de enlaces. Los enlaces reales llegan con catalogo (P6) y afiliados |
| RN-036 | Mayoría absoluta para tomar acuerdos; el acta se aprueba en una sesión posterior |
| RN-037 | Interfaz pública para que otros módulos citen y validen el acuerdo |
| RN-032 | Nada se borra: no hay acción de anular en CSJ (nadie tiene N en P-03) |
| RN-030 | Exportar la lista de sesiones (Jefatura de Bienestar, E en P-03) |
| RF-ACC-005 | Auditoría de sesiones, asistencia, actas y acuerdos |

## 3. Módulos y límites

| Módulo | Cambio en P5 | Depende de |
|---|---|---|
| consejo | Nuevo. Interfaz pública `Acuerdos` (buscar y validar un acuerdo, RN-037) y extensión `EnlacesDeAcuerdo`, que implementan los módulos que citan acuerdos | documento, auditoria |
| comun | Nuevo módulo compartido, sin dependencias: escritor de CSV y Excel que hoy está en acceso (ver S-6) | ninguno |
| acceso | Usa `comun` para exportar usuarios, y agrega la regla de seguridad de `/consejo/**` y el menú «Consejo» | persona, auditoria, comun |

- **Enlaces sin ciclo:** catalogo dependerá de consejo, así que consejo no puede consultar a catalogo. Por eso consejo define `EnlacesDeAcuerdo` («qué registros citan este acuerdo») y cada módulo que cita acuerdos la implementa. En P5 no hay implementaciones y la sección muestra «Sin enlaces registrados».
- **Integrantes sin RUT:** no se enlazan con persona. persona dependerá de catalogo y catalogo de consejo, así que el enlace formaría un ciclo, y además se guardan menos datos personales.
- **Acta firmada:** se guarda con `Documentos` (tipo `ACTA_CONSEJO`, entidad `sesion`), con los formatos y el tamaño de D-P2-2.

## 4. Pantallas (PT-16 Consejo)

Siguen el mismo estilo de PT-03 y PT-04: tablas de staticv3, formularios con «Cerrar» y «Guardar», confirmación antes de reemplazar el acta.

| Pantalla | Roles (matriz 0.4, P-03) | Permiso |
|---|---|---|
| Menú «Consejo» | ADM, JBI, BNF, FIN | V |
| Lista de sesiones | ADM, JBI, BNF, FIN; «Nueva sesión» con C (JBI, BNF); «Exportar» con E (JBI) | V |
| Ficha de sesión | Ver con V; crear con C; modificar, adjuntar el acta y registrar su aprobación con M (JBI) | V, C, M |
| Ficha de acuerdo | Ver con V; crear con C; modificar con M | V, C, M |

### Lista de sesiones

```
Consejo · Sesiones                               [ + Nueva sesión ] [ Exportar ▾ ]
+--------------------------------------------------------------------------------+
| Año [2026 ▾]  Tipo [Todos ▾]  Acta [Todas ▾]                       [ Buscar ]   |
|               (Sin acta, Pendiente de aprobación, Aprobada)                    |
+--------------------------------------------------------------------------------+
| N.º/Año ↕ | Fecha ↕    | Tipo          | Asistencia | Quórum | Acta      | Acuerdos |
| 2/2026    | 10-12-2026 | Ordinaria     | 2 de 5     | No     | Sin acta  | 0        |
| 1/2026    | 12-11-2026 | Extraordinaria| 3 de 5     | Sí     | Aprobada  | 2        |
+--------------------------------------------------------------------------------+
| Mostrando 1 a 2 de 2                                                           |
```

### Ficha de sesión

```
Sesión N.º 1 de 2026 · Ordinaria                    Acta: [Pendiente de aprobación]
+-- Datos -----------------------------------------------------------------------+
| Fecha [12-11-2026]  Número [1] (se sugiere el siguiente del año)  Tipo [Ordinaria ▾]
+-- Integrantes y asistencia (3 de 5 · Con quórum) --------------------------------+
| Nombre                        | Representación               | Asistió | Quitar |
| [Persona Inventada Uno     ]  | [Jefatura de Bienestar    ]  |  [x]    |  [x]   |
| [Persona Inventada Dos     ]  | [Representante afiliados  ]  |  [ ]    |  [x]   |
| [ + Agregar integrante ]   (una sesión nueva parte con los de la sesión anterior) |
+-- Acta firmada ------------------------------------------------------------------+
| acta-1-2026.pdf (240 KB) [Descargar]  [Reemplazar…]                             |
| Aprobada en: [Sesión 2/2026 ▾]  [Registrar aprobación]                          |
+-- Acuerdos ----------------------------------------------------------- [+ Nuevo] -+
| N.º | Materia            | Texto (inicio)                         | Enlaces       |
| 1   | Reglas de beneficio | Se aprueban los topes del año 2027 … | 0             |
+--------------------------------------------------------------------------------+
|                                                   [ Cerrar ]  [ Guardar ]       |
```

- **Integrantes y asistentes** se calculan de la tabla; no se escriben a mano.
- **«+ Nuevo» acuerdo** se deshabilita sin quórum, con el aviso «La sesión no tiene quórum».
- **Solo consulta:** quien no tiene M ve los integrantes y el acta como texto, sin campos para editar.

### Ficha de acuerdo

```
Acuerdo N.º 1 · Sesión 1/2026 (12-11-2026)
+--------------------------------------------------------------------------------+
| Número [1]   Materia [Reglas de beneficio      ]                                |
| Texto  [_____________________________________________________________ ]         |
|        [_____________________________________________________________ ]         |
+-- Enlaces (RF-CSJ-002) ------------------------------------------------------------+
| Sin enlaces registrados. (Desde P6: reglas de beneficio y parámetros que lo citan)|
+--------------------------------------------------------------------------------+
|                                                   [ Cerrar ]  [ Guardar ]       |
```

Mensajes [SUGERIDO]:

- Validación:
  - «Debe ingresar la fecha de la sesión».
  - «Debe indicar el tipo de sesión».
  - «Ya existe la sesión N.º 1 de 2026».
  - «Debe registrar al menos un integrante».
  - «Debe ingresar el nombre del integrante».
  - «La sesión no tiene quórum» (DRS).
  - «La sesión tiene acuerdos y no puede quedar sin quórum».
  - «Ya existe el acuerdo N.º 1 en esta sesión».
  - «Debe ingresar la materia».
  - «Debe ingresar el texto del acuerdo».
  - «Adjunte el acta firmada antes de registrar su aprobación».
  - «El acta se aprueba en una sesión posterior con quórum».
- Confirmación: «Sesión guardada», «Acuerdo guardado», «Acta adjuntada», «Aprobación del acta registrada».

## 5. Base de datos (Flyway)

| Migración | Contenido |
|---|---|
| `V7__consejo.sql` | Esquema `consejo` y tres tablas: `consejo.sesion`, `consejo.sesion_integrante` y `consejo.acuerdo` (detalle abajo) |

- **`consejo.sesion`:** como en el DRS, más las columnas de convención.
  - `tipo` con CHECK `ORDINARIA` o `EXTRAORDINARIA` (D-P5-1).
  - CHECK `integrantes > 0` y `asistentes <= integrantes`; UK (anio, numero).
  - FK `acta_documento_id → documento.documento` y `aprobada_en_sesion_id → consejo.sesion`, que no puede ser la misma sesión.
- **`consejo.sesion_integrante`:** se agrega al modelo del DRS por D-P5-2.
  - Columnas: `sesion_id → sesion`, `orden smallint`, `nombre varchar(120)`, `representacion? varchar(80)`, `asistio boolean`.
  - UK (sesion_id, orden).
- **`consejo.acuerdo`:** como en el DRS (`materia varchar(30)`, `texto text`), más las columnas de convención; UK (sesion_id, numero).

Solo agrega un esquema nuevo, así que es compatible con la versión anterior. No hay datos semilla.

## 6. Diseño

- **`SesionesServicio`:** crear, modificar (datos e integrantes), listar con filtros y paginación, siguiente número del año, adjuntar o reemplazar el acta y registrar su aprobación.
- **`AcuerdosServicio`:** crear y modificar, y consultar los enlaces reuniendo todas las implementaciones de `EnlacesDeAcuerdo`.
- **Quórum (RN-036):** mayoría absoluta, es decir `asistentes > integrantes / 2`; por ejemplo, 3 de 5 y 3 de 4 tienen quórum, 2 de 4 no.
- **Auditoría:** CREAR y MODIFICAR de sesión (con los integrantes) y de acuerdo, ADJUNTAR_ACTA, APROBAR_ACTA y EXPORTAR. Siempre con valores anterior y nuevo (D-P5-4).

## 7. Pruebas

Cada prueba cita su requisito (RF-CSJ-001, RF-CSJ-002, RN-036 o RN-037).

| Prueba | Qué verifica |
|---|---|
| `QuorumTest` (unitaria) | Mayoría absoluta con integrantes pares e impares, y el año tomado de la fecha |
| `SesionesIT` | Crear con integrantes, número repetido, siguiente número, modificación auditada, no dejar sin quórum una sesión con acuerdos |
| `AcuerdosIT` | Aceptación de RF-CSJ-001 (sin mayoría absoluta se rechaza el acuerdo), número repetido, modificación auditada. Aceptación de RF-CSJ-002 con un `EnlacesDeAcuerdo` de prueba que simula un tope: el acuerdo muestra el tope y su sesión |
| `ActaIT` | Adjuntar, reemplazar y descargar el acta; aprobación en una sesión posterior con quórum; rechazo sin acta, en la misma sesión, en una anterior o en una sin quórum |
| `ConsejoPantallasIT` | Permisos de P-03: ADM ve pero no crea; BNF crea, pero no modifica ni adjunta el acta; FIN solo ve; sin permiso, 403. Menú «Consejo». Exportación de JBI |
| `ModulosTest` (existente) | Dependencias de consejo y comun |

## 8. Seguridad y datos personales

- Reglas en el servidor con `@PreAuthorize` sobre `PERMISO_CSJ_*`, CSRF activo y descarga del acta con V.
- Los integrantes son nombre y representación, sin RUT. No van a los logs; la auditoría los guarda, como los demás datos de las fichas.
- El acta pasa por las validaciones de documento (tipo por contenido, hasta 10 MB) y su descarga queda auditada.
- Las pruebas usan solo nombres inventados.

## 9. Impacto en pipeline, operación y logs

Sin dependencias nuevas: Apache POI ya está desde P4. Sin configuración ni variables nuevas en `.env`. Sin cambios en Jenkins ni en los escaneos.

## 10. Rama y pull request

Rama `feature/E1-P5-consejo` hacia `main` (D-3), con un commit por paso y un pull request al final, que aprueba Mauricio (lo escribe Claude).

## 11. Reversa

Revertir el merge. `V7__consejo.sql` solo crea el esquema `consejo`; en una base ya migrada se deshace con una migración nueva. En desarrollo, la base se puede recrear.

## 12. Pasos

Cada paso termina con `mvn clean verify` en verde y su commit.

| Paso | Contenido |
|---|---|
| P5.1 | Este plan, `V7__consejo.sql`, módulo consejo con sesiones, integrantes y quórum; `QuorumTest` y `SesionesIT` |
| P5.2 | Acuerdos, interfaz `Acuerdos` y extensión `EnlacesDeAcuerdo`; `AcuerdosIT` |
| P5.3 | Acta firmada: adjuntar, reemplazar, descargar y registrar su aprobación; `ActaIT` |
| P5.4 | PT-16: lista, ficha de sesión, ficha de acuerdo y menú; `ConsejoPantallasIT` |
| P5.5 | Módulo `comun` con el escritor CSV y Excel; exportación de sesiones y de usuarios con él |
| P5.6 | Documentación: DRS (.md y .docx) con `sesion_integrante` y el tipo, matriz (pantallas por rol), diseño, CLAUDE.md (D-P5-1 a D-P5-4 y lo que se confirme en la sección 13), plan E1 y README si cambia algo |

## 13. Por confirmar con esta aprobación

| N.º | Propuesta [SUGERIDO] |
|---|---|
| S-1 | El año de la sesión se toma de su fecha. El número se propone como el siguiente del año y se puede cambiar |
| S-2 | Una sesión sin quórum se registra, pero no admite acuerdos. Si tiene acuerdos, no se le puede quitar asistencia hasta quedar sin quórum |
| S-3 | El acta se aprueba en una sesión de fecha posterior y con quórum, y exige el acta firmada adjunta. Reemplazar el acta pide confirmación y deja el anterior como eliminado lógico |
| S-4 | Con la matriz 0.4: C crea sesiones (con integrantes) y acuerdos; M modifica, adjunta el acta y registra su aprobación; V consulta y descarga; E exporta. Nadie tiene N en P-03, así que no se eliminan sesiones ni acuerdos |
| S-5 | Una sesión nueva parte con los integrantes de la sesión anterior, sin marcas de asistencia |
| S-6 | El escritor de CSV y Excel pasa de acceso a un módulo compartido `comun`, para reutilizarlo en Consejo y en los catálogos (P6) |

## 14. Pendientes

- Enlaces reales de los acuerdos: reglas de beneficio y parámetros en P6; incorporación y desafiliación con el módulo de afiliados.
- RN-050 [VALIDAR] con Jurídica: si el Consejo deja de resolver la incorporación.
- PA-13 (fase 2): si el Consejo y el directorio de Bienestar son el mismo órgano.
- La prueba manual de P4 sigue pendiente.
