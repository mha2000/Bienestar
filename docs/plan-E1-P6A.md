# Plan del paso E1-P6A · Catálogos simples, territorio y región del usuario

Estado: **aprobado por Mauricio el 14-12-2026, con D-P6-1 a D-P6-6 y S-1 a S-4** · Fecha: 14-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance (15-12-2026): P6A.1 a P6A.5 hechos y verificados con `mvn clean verify` (72 pruebas unitarias y 112 de integración en verde, regla de cobertura cumplida). Falta la prueba manual de la sección 1.

Ajustes al implementar:

- Semillas verificadas en las fuentes oficiales: AFP en la Superintendencia de Pensiones e Isapres abiertas en la Superintendencia de Salud (14-12-2026); territorio desde la planilla CUT de la SUBDERE (Decreto Exento N.º 1.115 de 2018), descargada el 15-12-2026. Copias y huellas en docs/fuentes/ (decisión del 15-12-2026).
- Las Isapres cerradas de la fuente (Isalud, Cruz del Norte y Fundación) quedan para agregarlas por pantalla (S-3).
- Con JdbcClient, las fechas van como OffsetDateTime: el driver de PostgreSQL no acepta Instant.
- En la grilla, el enlace a la ficha y el orden van en «Código» y «Nombre»; en provincias y comunas la primera columna es el nivel superior.
- Se integró main con E1-ERR (página de error común) antes de P6A.3.
- Se copió a .claude/skills/arquitectura/datos-de-referencia.md el criterio integrado en skill_final (PR #6).

Parte de docs/plan-E1.md (paso P6) y de la sección 6.3 del DRS (RF-CAT-001). También usa las tablas de catálogos de la sección 10.5, la sección 10.8 (semilla), la matriz de permisos 0.4 (P-02, PT-05) y D-P4-3 (región del usuario en P6).

Respuestas del 14-12-2026, que se registran como decisiones al aprobar:

- **D-P6-1:** P6 se divide en dos pull requests. Este, P6A, trae los catálogos simples, el territorio y la región del usuario. P6B traerá nemónicos, beneficios, códigos contables, reglas y topes anuales, prestaciones, coberturas, parámetros, proceso anual y folios, con su propio plan.
- **D-P6-2:** las listas públicas se siembran en Flyway: territorio oficial, AFP e IPS, Fonasa e Isapres, y las cinco instituciones de la sección 3.5 del DRS. Parentescos, unidades y programas llegan con la migración o por pantalla.
- **D-P6-3:** todos los catálogos tienen la columna `activo`. Un valor desactivado no se ofrece al registrar, pero se sigue viendo en los registros anteriores. Nada se elimina (RN-032).
- **D-P6-4:** PT-05 es una pantalla genérica: lista de catálogos y, para cada uno, grilla y ficha armadas con la misma plantilla.
- **D-P6-5:** se siembra el perfil Coordinación regional con su columna de la matriz 0.4. Un usuario con un perfil de alcance regional debe tener región.
- **D-P6-6:** la comuna lleva su código único territorial (CUT, 5 dígitos).

## 1. Objetivo y comprobación

Que el Administrador mantenga los catálogos simples desde una sola pantalla, que los demás perfiles los consulten y la Jefatura de Bienestar los exporte, y que cada usuario tenga su región.

Se comprueba así:

- `mvn clean verify` en verde, con las pruebas de la sección 7 y cobertura de 80 % o más.
- Prueba manual:
  1. El Administrador crea un parentesco y una unidad, y desactiva una Isapre.
  2. La Isapre desactivada ya no se ofrece en las listas, pero sigue en la grilla con la marca «Inactivo».
  3. La Jefatura de Bienestar exporta las comunas de una región.
  4. El Administrador crea un usuario Coordinación regional y el sistema le pide la región.
  5. Finanzas consulta los catálogos sin poder modificarlos.

## 2. Requisitos que cubre

| Requisito | Qué cubre P6A |
|---|---|
| RF-CAT-001 | Regiones, provincias, comunas, instituciones, unidades, programas, AFP o IPS, Fonasa o Isapre y parentescos: crear, modificar, desactivar y reactivar |
| RN-032 | Desactivar en lugar de eliminar |
| RN-028 | Coordinación regional con alcance por región (el filtro de datos llega con los módulos que lo usan) |
| D-P4-3 | Región del usuario |
| RN-030 | Exportar cada catálogo (E en P-02: Jefatura de Bienestar) |
| RF-ACC-005 | Auditoría de cada cambio, con valores anterior y nuevo |

Quedan para P6B: RF-CAT-002, RF-CAT-003 y RF-CAT-004.

## 3. Módulos y límites

| Módulo | Cambio en P6A | Depende de |
|---|---|---|
| catalogo | Nuevo. Interfaz pública `Catalogos`: valores vigentes para ofrecer en las listas, búsqueda por id aunque esté inactivo, y regiones | auditoria, comun |
| acceso | Región del usuario, perfil Coordinación regional y regla de región obligatoria | auditoria, persona, comun, catalogo |

- **Dependencia de consejo:** catalogo dependerá de consejo en P6B, cuando las reglas y los parámetros citen acuerdos. P6A no lo necesita.
- **Consultas sin cruzar módulos:** acceso guarda `region_id` con FK hacia `catalogo.region` (A-5) y pide el nombre de la región a `Catalogos`, sin consultar las tablas de catalogo.
- **Catálogo genérico sin SQL armado con datos del usuario:** cada catálogo se describe en código (tabla, campos, etiquetas, largo, obligatorio, único y referencia a otro catálogo). El servicio genérico arma el SQL solo con esos nombres fijos; los valores van siempre como parámetros.

## 4. Pantallas (PT-05 Catálogos)

Tienen el mismo estilo de PT-03 y PT-16. Desactivar y reactivar piden confirmación con su efecto.

| Pantalla | Roles (matriz 0.4, P-02) | Permiso |
|---|---|---|
| Menú «Catálogos» | ADM, JBI, BNF, FIN, COO | V |
| Lista de catálogos | Los mismos | V |
| Grilla de un catálogo | Los mismos; «Nuevo» con C (ADM); «Exportar» con E (JBI) | V |
| Ficha de un valor | Ver con V; crear con C; modificar y reactivar con M; desactivar con N (ADM) | V, C, M, N |

### Lista de catálogos

```
Catálogos
+--------------------------------------------------------------------------------+
| Territorio            | Regiones (16) · Provincias (56) · Comunas (346)          |
| Instituciones         | Instituciones (5) · Unidades (0) · Programas (0)         |
| Previsión y salud     | AFP e IPS (8) · Fonasa e Isapres (8)                     |
| Personas              | Parentescos (0)                                          |
+--------------------------------------------------------------------------------+
```

### Grilla de un catálogo (ejemplo: Comunas)

```
Catálogos » Comunas                                   [ + Nueva comuna ] [ Exportar ▾ ]
+--------------------------------------------------------------------------------+
| Buscar [__________]  Región [Todas ▾]  Provincia [Todas ▾]  Estado [Activos ▾]   |
|                                                                     [ Buscar ]  |
+--------------------------------------------------------------------------------+
| Código ↕ | Nombre ↕          | Provincia        | Región                 | Estado   |
| 13101    | Santiago          | Santiago         | Metropolitana          | Activo   |
| 13102    | Cerrillos         | Santiago         | Metropolitana          | Activo   |
+--------------------------------------------------------------------------------+
| Mostrando 1 a 20 de 52          « 1 2 3 »                                       |
```

### Ficha de un valor (ejemplo: Unidad)

```
Catálogos » Unidades » Nueva unidad
+--------------------------------------------------------------------------------+
| Código [__________]   Nombre [__________________________________]              |
| Institución [Subsecretaría de Educación ▾]   Comuna [Santiago ▾]               |
| Dirección [______________________________]   Teléfono [__________]             |
+--------------------------------------------------------------------------------+
| Acciones: [Desactivar]                          [ Cerrar ]  [ Guardar ]         |
```

- Las listas de selección ofrecen solo valores activos. Si el registro ya tenía un valor que después se desactivó, ese valor se sigue mostrando como «(inactivo)».
- Los campos y columnas de cada catálogo salen de su descripción en código; no se inventan campos fuera del diseño.

### Ficha de usuario (PT-03, cambio)

```
+-- Acceso ---------------------------------------------------------------------+
| Usuario [pinventada]   Cargo [______________]   Región [Valparaíso ▾]           |
| Perfiles  [ ] Beneficios  [x] Coordinación regional  ...                        |
```

Mensajes [SUGERIDO]:

- «Debe ingresar el código».
- «Debe ingresar el nombre».
- «El código ya existe» (DRS).
- «El nombre ya existe».
- «Debe elegir la región».
- «Los perfiles de alcance regional exigen la región del usuario».
- Confirmaciones: «Valor guardado», «Valor desactivado», «Valor reactivado».

## 5. Base de datos (Flyway)

| Migración | Contenido |
|---|---|
| `V8__catalogo.sql` | Esquema `catalogo` con nueve tablas: region, provincia, comuna, institucion, unidad, institucion_previsional, institucion_salud, parentesco y programa. Semilla de las cinco instituciones, de AFP e IPS y de Fonasa e Isapres |
| `V9__territorio.sql` | Semilla de la división territorial oficial: 16 regiones, 56 provincias y 346 comunas, con su CUT |
| `V10__region_usuario.sql` | FK `acceso.usuario.region_id → catalogo.region`, con índice. Perfil Coordinación regional con sus permisos de la matriz 0.4 (detalle abajo) |

- **`V8__catalogo.sql`:**
  - Columnas del diseño, más `activo boolean` (D-P6-3) y las columnas de convención de auditoría.
  - `comuna.codigo varchar(5)` único (D-P6-6).
  - Las UK del diseño, más UK del nombre donde el diseño no tiene código.
- **Permisos de Coordinación regional en `V10__region_usuario.sql`:** CAT V:T; AFI, CAR, BEN, CON y REP V:R; SCJ VCM:R.
- **Origen de la semilla:** al implementar, verifico cada lista contra su fuente oficial pública: SUBDERE e INE para el territorio, la Superintendencia de Pensiones para AFP e IPS y la Superintendencia de Salud para las Isapres abiertas. Ninguna tiene datos personales. Las Isapres cerradas se agregan por pantalla.
- **Compatibilidad:** solo agregan un esquema nuevo y una FK sobre una columna que hoy está vacía. Son compatibles con la versión anterior.

## 6. Diseño

- **`DefinicionCatalogo`:** describe cada catálogo con su tabla, título, grupo, campos y filtros. Hay nueve definiciones en código.
- **`CatalogosServicio`:** listar con filtros, orden y paginación; buscar; crear; modificar; desactivar y reactivar; opciones vigentes. Valida obligatorios, largos, unicidad y referencias a valores activos.
  - Implementa la interfaz pública `Catalogos`.
  - Audita con la tabla como entidad y las acciones CREAR, MODIFICAR, DESACTIVAR y REACTIVAR.
- **Usuarios:** el formulario agrega la región. Si algún perfil asignado tiene alcance R y falta la región, se rechaza con «Los perfiles de alcance regional exigen la región del usuario».
- **Exportación:** usa `comun.ExportadorTabular` con las columnas de la grilla y queda auditada.

## 7. Pruebas

Cada prueba cita su requisito.

| Prueba | Qué verifica |
|---|---|
| `DefinicionCatalogoTest` (unitaria) | Las definiciones solo usan nombres de tabla y columna válidos y cada referencia apunta a otro catálogo definido |
| `CatalogosIT` | Crear, modificar, código repetido, obligatorios y largos, desactivar y reactivar con auditoría. Aceptación de RF-CAT-001: un valor desactivado no se ofrece, pero se encuentra por id |
| `TerritorioIT` | Semilla con 16, 56 y 346; cada comuna tiene provincia y región; filtros por región y provincia |
| `CatalogosPantallasIT` | Permisos de P-02: ADM crea, modifica y desactiva; JBI consulta y exporta; BNF, FIN y COO solo consultan; JFI recibe 403. Menú, grilla, ficha y validaciones junto al campo |
| `UsuariosIT` y `PermisosMatrizIT` (existentes) | Región del usuario; la Coordinación regional exige región; la matriz sembrada incluye la columna COO |
| `ModulosTest` (existente) | Dependencias de catalogo y acceso |

## 8. Seguridad y datos personales

- Permisos en el servidor con `@PreAuthorize` sobre `PERMISO_CAT_*`, regla `/catalogos/**` con V y CSRF activo.
- El SQL genérico usa solo identificadores definidos en el código; los filtros y valores van como parámetros.
- Los catálogos no tienen datos personales. Las unidades pueden tener una dirección y un teléfono institucionales.

## 9. Impacto en pipeline, operación y logs

Sin dependencias ni variables nuevas. Sin cambios en Jenkins ni en los escaneos.

## 10. Rama y pull request

Rama `feature/E1-P6A-catalogos` hacia `main` (D-3), un commit por paso y un pull request al final, que aprueba Mauricio.

## 11. Reversa

Revertir el merge. Las migraciones V8 a V10 crean el esquema `catalogo`, una FK y un perfil con sus permisos. En una base ya migrada se deshacen con una migración nueva; en desarrollo, la base se puede recrear.

## 12. Pasos

Cada paso termina con `mvn clean verify` en verde y su commit.

| Paso | Contenido |
|---|---|
| P6A.1 | Este plan, `V8__catalogo.sql`, módulo catalogo con las definiciones, servicio genérico e interfaz `Catalogos`; `DefinicionCatalogoTest` y `CatalogosIT` |
| P6A.2 | `V9__territorio.sql` con la división territorial verificada; `TerritorioIT` |
| P6A.3 | PT-05: lista de catálogos, grilla, ficha, menú y exportación; `CatalogosPantallasIT` |
| P6A.4 | `V10__region_usuario.sql`, región en la ficha de usuario y perfil Coordinación regional; pruebas de usuarios y de la matriz |
| P6A.5 | Documentación: DRS (.md y .docx), diseño, matriz, CLAUDE.md (D-P6-1 a D-P6-6) y plan E1 con la división de P6 |

## 13. Por confirmar con esta aprobación

| N.º | Propuesta [SUGERIDO] |
|---|---|
| S-1 | Los códigos de región y provincia son los del CUT (región «13», provincia «131»), dentro del varchar(3) del diseño |
| S-2 | Desactivar exige N y reactivar exige M, como al desactivar y reactivar usuarios |
| S-3 | Se siembran las Isapres abiertas vigentes; las cerradas se agregan por pantalla |
| S-4 | Un valor no se puede desactivar si otro valor activo depende de él (por ejemplo, una región con provincias activas): «Primero desactive los valores que dependen de este» |

## 14. Pendientes

- P6B: plan propio para RF-CAT-002 a 004. Necesita el formato del archivo de prestaciones (PA-11) para la importación y la tabla de nemónicos (PA-09, cerrada).
- El filtro de datos por región de la Coordinación regional (C-02) se aplica en afiliados, beneficios y sala cuna, cuando existan.
- Siguen pendientes las pruebas manuales de P4 y P5.
