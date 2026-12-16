# Plan del paso E1-P6B · Nemónicos, beneficios, reglas y topes, parámetros, proceso anual y folios

Estado: **aprobado por Mauricio el 15-12-2026, con D-P6B-1 a D-P6B-3 y S-1 a S-6** · Fecha: 15-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance (15-12-2026): P6B.1 a P6B.5 hechos. Al cerrar P6B.4, `mvn clean verify` quedó en verde con 73 pruebas unitarias y 145 de integración y la regla de cobertura cumplida; P6B.5 solo cambia documentación. Falta la prueba manual de la sección 1, que hace Mauricio en su PC (necesita un acuerdo del Consejo registrado con P5). El .docx del DRS se regeneró desde el .md y se abrió en Word sin errores; conviene revisarlo a la vista en las páginas 2, 50 y 55.

Ajustes al implementar:

- `V11` crea las ocho tablas de una vez; los servicios de reglas, parámetros, proceso anual y folios llegan en P6B.2 a P6B.4.
- Se agrega un único (nemónico, nombre) en beneficio, sin distinguir mayúsculas: «El beneficio ya existe en el nemónico». El diccionario no tenía ninguno.
- La base exige el nemónico en mayúsculas (S-1) y el código de parámetro con letras mayúsculas, números y guion bajo. `folio_secuencia.anio` tiene FK hacia `proceso_anual.anio`.
- En las listas de selección, el nemónico y el código contable se muestran como «código · nombre».
- La ruta de los códigos contables es `codigos-contables`: las rutas admiten guion.
- La casilla «Catástrofe» sin marcar vale «no»; la carencia en blanco toma el valor de RN-004, con un texto de ayuda en la ficha.
- La ficha del nemónico ya lista sus beneficios. Los códigos contables por regla, los avisos de cuenta faltante y «no solicitable» llegan con las reglas, en P6B.2.
- P6B.2: una regla de un beneficio médico exige el sistema de salud («Los beneficios médicos exigen el sistema de salud»); sin sistema solo quedan los subsidios (diccionario 10.5).
- P6B.2: el porcentaje admite hasta dos decimales y los topes son pesos sin decimales; las pantallas aceptan «$ 5.000», «50,5» y fechas dd-mm-aaaa.
- P6B.2: si la tabla tiene un solo código contable y ninguno marcado, ese queda como predeterminado.
- P6B.2: la nueva versión puede empezar en cualquier fecha posterior al inicio de la regla y dentro de su vigencia, también pasada (por ejemplo, un acuerdo con efecto retroactivo). En la ficha de una regla vigente, la fecha, el «hasta» y el acuerdo de la nueva versión parten en blanco.
- P6B.2: «Copiar año» omite también los beneficios inactivos y las reglas que terminan antes del 31-12.
- P6B.2: la ficha del nemónico muestra, por beneficio, las reglas vigentes hoy con su código contable, y avisa: a un beneficio médico le falta la regla o el código de Fonasa o Isapre; a un subsidio, la regla o el código.
- P6B.2: las pruebas crean sus acuerdos en sesiones del año 2200, que no usan las pruebas de consejo.
- P6B.3: el bloqueo por código del parámetro (S-6) usa `pg_advisory_xact_lock`, propio de PostgreSQL y sin extensiones, porque un código nuevo todavía no tiene fila que bloquear.
- P6B.3: el valor admite negativos, hasta 10 dígitos enteros y 4 decimales (numeric(14,4)). Un parámetro sin «hasta» rige sin fecha de término; a diferencia de las reglas, no está atado a un año.
- P6B.3: la ficha del acuerdo muestra también los parámetros que lo citan («PLAZO_ATENCION_DIAS = 15, desde 01-01-2027»).
- P6B.4: los procesos con folio son el enum público `ProcesoFolio`, con su nombre para mostrar. Pedir un folio de un año sin abrir o ya cerrado lanza `ProcesoAnualNoAbiertoException` («El proceso anual 2027 no está abierto»).
- P6B.4: un año cerrado no se vuelve a abrir («El proceso anual 2027 ya fue cerrado»). Si se necesita reabrir, se decide aparte.
- P6B.4: la pantalla propone abrir el año actual si no existe y, si no, el siguiente al último; muestra por año las reglas, los folios emitidos y el último folio de cada proceso.
- P6B.4: el folio se asigna con un solo `update … returning` dentro de la transacción de quien lo pide; si esa transacción se revierte, el número no se consume. Una prueba con dos hilos comprueba que no se repiten.

Parte de docs/plan-E1.md (paso P6), dividido según D-P6-1, y de la sección 6.3 del DRS (RF-CAT-002 y RF-CAT-004). Usa las tablas de catálogos de la sección 10.5, los folios de la sección 10.1, la matriz de permisos 0.4 (P-02, PT-05) y la interfaz `EnlacesDeAcuerdo` de consejo (P5).

Respuestas del 15-12-2026, que se registran como decisiones al aprobar:

- **D-P6B-1:** P6B se divide otra vez. Este plan trae nemónicos, beneficios, códigos contables, reglas y topes anuales con sus cuentas, parámetros, proceso anual y folios (RF-CAT-002 y 004). Prestaciones, coberturas y su importación desde archivo (RF-CAT-003) pasan a **P6C**, con su propio plan, cuando llegue el formato y la muestra del archivo (PA-11).
- **D-P6B-2:** nemónicos, beneficios, códigos contables, reglas y parámetros no se siembran en Flyway: no tienen fuente oficial pública. Se cargan por pantalla o con la migración de datos. Las pruebas usan valores inventados.
- **D-P6B-3:** toda regla de beneficio y todo parámetro nuevo exige el acuerdo del Consejo que lo aprueba (RN-037). Las filas que lleguen con la migración pueden no tenerlo.

## 1. Objetivo y comprobación

Que el Administrador configure, año a año, los beneficios con sus reglas, topes y códigos contables, y los parámetros, cada uno con el acuerdo que lo aprueba; que abra el proceso anual, y que los módulos siguientes obtengan folios anuales y la regla vigente sin consultar las tablas de catalogo.

Se comprueba así:

- `mvn clean verify` en verde, con las pruebas de la sección 7 y cobertura de 80 % o más.
- Prueba manual:
  1. El Consejo tiene una sesión con quórum y un acuerdo (P5).
  2. El Administrador crea el nemónico CMEDI, dos beneficios y los códigos contables de Fonasa e Isapre.
  3. Define las reglas 2027 de un beneficio para Fonasa e Isapre, con el acuerdo; la ficha del nemónico avisa «Falta el código contable para Isapre» hasta que asigna la cuenta.
  4. Cambia el tope desde el 01-07-2027: queda una versión nueva y la anterior se conserva.
  5. Copia las reglas de 2027 a 2028 y abre el proceso 2028.
  6. La ficha del acuerdo muestra las reglas y parámetros que lo citan.
  7. La Jefatura de Bienestar consulta y exporta; Finanzas solo consulta.

## 2. Requisitos que cubre

| Requisito | Qué cubre P6B |
|---|---|
| RF-CAT-002 | Nemónicos, beneficios y códigos contables; uno o más códigos por regla y sistema de salud; beneficio sin código contable no solicitable |
| RF-CAT-004 | Porcentaje, tope por beneficio, tope anual, vigencia y carencia; copiar reglas del año anterior; enlazar el acuerdo; abrir el proceso anual y reiniciar los folios |
| RF-CSJ-002 | La ficha del acuerdo muestra las reglas y parámetros que lo citan |
| RN-004 | Carencia por beneficio (médicos y catástrofe desde el mes siguiente; los demás, tras 6 meses) |
| RN-008 | Reglas por año; lo aplicado no se modifica (versiones) |
| RN-011 | Proceso anual abierto, consultable por los módulos siguientes |
| RN-037 | Acuerdo obligatorio en reglas y parámetros nuevos (D-P6B-3) |
| RN-056 | Parámetros con vigencia que define el Consejo (por ejemplo, plazos de atención) |
| RN-032, RN-030 | Desactivar en lugar de eliminar; exportar |
| RF-ACC-005 | Auditoría de cada cambio, con valores anterior y nuevo |
| PA-18 | Folio secuencial y anual, independiente por proceso |

Queda para P6C: RF-CAT-003 (prestaciones y coberturas).

## 3. Módulos y límites

| Módulo | Cambio en P6B | Depende de |
|---|---|---|
| catalogo | Tablas nuevas, pantallas, implementa `EnlacesDeAcuerdo`. Interfaces públicas nuevas: `ReglasDeBeneficio`, `Parametros`, `ProcesosAnuales` y `Folios` | auditoria, comun, **consejo** (nueva) |
| consejo | `Acuerdos` agrega la lista de acuerdos para elegir en un formulario | sin cambios |

- **Dependencia nueva catalogo → consejo:** se declara en `allowedDependencies` y en el diseño. No hay ciclo: consejo no depende de catalogo y muestra los enlaces por la interfaz de extensión que ya definió en P5.
- **Interfaces públicas para los módulos siguientes** (beneficio, afiliado, pago), sin consultar las tablas de catalogo:
  - `ReglasDeBeneficio`: la regla vigente de un beneficio para un sistema de salud y una fecha, con porcentaje, topes y cuenta predeterminada; y si el beneficio es solicitable.
  - `Parametros`: el valor vigente de un código en una fecha.
  - `ProcesosAnuales`: si un año está abierto (RN-011).
  - `Folios`: el siguiente folio de un proceso en un año, dentro de la transacción de quien lo pide.
- **Fuera de P6B:** el cálculo del reembolso (RF-BEN-002) y el uso de los folios llegan con los módulos que los usan.

## 4. Pantallas (PT-05 Catálogos)

Mismo estilo de P6A. La lista de catálogos suma el grupo «Beneficios». Nemónicos, beneficios y códigos contables usan la pantalla genérica; reglas, parámetros y procesos anuales tienen pantalla propia, porque llevan vigencias, acuerdo y tablas de cuentas.

| Pantalla | Roles (matriz 0.4, P-02) | Permiso |
|---|---|---|
| Lista de catálogos, grupo «Beneficios» | ADM, JBI, BNF, FIN, COO | V |
| Nemónicos, Beneficios, Códigos contables (genéricas) | Los mismos; crear con C, modificar con M, desactivar con N (ADM); exportar con E (JBI) | V, C, M, N, E |
| Reglas y topes | Los mismos | V, C, M, E |
| Parámetros | Los mismos | V, C, M, E |
| Procesos anuales | Los mismos; abrir y cerrar con M (ADM) | V, M |

### Lista de catálogos

```
Catálogos
+--------------------------------------------------------------------------------+
| Territorio            | Regiones (16) · Provincias (56) · Comunas (346)          |
| Instituciones         | Instituciones (5) · Unidades (0) · Programas (0)         |
| Previsión y salud     | AFP e IPS (8) · Fonasa e Isapres (8)                     |
| Personas              | Parentescos (0)                                          |
| Beneficios            | Nemónicos (0) · Beneficios (0) · Códigos contables (0)   |
|                       | Reglas y topes · Parámetros · Procesos anuales           |
+--------------------------------------------------------------------------------+
```

### Ficha de nemónico (genérica, con sus beneficios y avisos)

```
Catálogos » Nemónicos » CMEDI
+--------------------------------------------------------------------------------+
| Código [CMEDI     ]   Nombre [Beneficios médicos________________________]        |
+-- Beneficios del nemónico ------------------------------------------------------+
| Beneficio                 | Tipo    | Carencia | Reglas 2027              | Estado |
| Consulta médica           | Médico  | 1 mes    | Fonasa · Isapre          | Activo |
| Exámenes                  | Médico  | 1 mes    | Fonasa                   | Activo |
+--------------------------------------------------------------------------------+
| ⚠ Exámenes: falta el código contable para Isapre                               |
+--------------------------------------------------------------------------------+
| Acciones: [Desactivar]                          [ Cerrar ]  [ Guardar ]         |
```

### Reglas y topes (grilla)

```
Catálogos » Reglas y topes                [ + Nueva regla ] [ Copiar año ] [ Exportar ▾ ]
+--------------------------------------------------------------------------------+
| Año [2027 ▾]  Nemónico [Todos ▾]  Sistema [Todos ▾]  Vigentes al [31-12-2027]    |
|                                                                     [ Buscar ]  |
+--------------------------------------------------------------------------------+
| Nemónico | Beneficio ↕       | Sistema | %   | Tope    | Tope anual | Vigencia            | Acuerdo   |
| CMEDI    | Consulta médica   | Fonasa  | 50  | 5.000   | 340.000    | 01-01-27 a 30-06-27 | 2027-1/2  |
| CMEDI    | Consulta médica   | Fonasa  | 50  | 6.000   | 340.000    | 01-07-27 a —        | 2027-4/1  |
+--------------------------------------------------------------------------------+
| Mostrando 1 a 20 de 52          « 1 2 3 »                                       |
```

### Ficha de una regla

```
Catálogos » Reglas y topes » Consulta médica · Fonasa · 2027
+--------------------------------------------------------------------------------+
| Beneficio [Consulta médica (CMEDI) ▾]   Sistema de salud [Fonasa ▾]   Año [2027] |
| Porcentaje [50,00]   Tope por beneficio [$ 5.000]   Tope anual [$ 340.000]       |
| [ ] Tope sobre el valor pagado                                                  |
| Vigente desde [01-01-2027]   hasta [__-__-____]                                 |
| Acuerdo del Consejo [Sesión 2027-1 · Acuerdo 2 · Topes 2027 ▾]                  |
+-- Códigos contables ------------------------------------------------------------+
| Código contable                      | Predeterminado                            |
| [53010101 · Reembolsos Fonasa ▾]     | (•)                                       |
| [__________________________ ▾]       | ( )                                       |
+--------------------------------------------------------------------------------+
| Acciones: [Nueva versión desde…]                [ Cerrar ]  [ Guardar ]         |
```

- «Nueva versión desde…» pide la fecha y el acuerdo; cierra la regla vigente el día anterior y crea la nueva con los valores editados (S-2).
- La tabla de códigos trae filas en blanco y funciona sin JavaScript; una fila se quita vaciándola (skill ux-ui).
- «Copiar año» pide el año de origen, el de destino y el acuerdo; copia las reglas vigentes al 31-12 del año de origen, con sus cuentas, desde el 01-01 del destino (S-3).

### Parámetros (grilla y ficha)

```
Catálogos » Parámetros                                [ + Nuevo parámetro ] [ Exportar ▾ ]
+--------------------------------------------------------------------------------+
| Código ↕              | Valor      | Vigencia            | Definido por | Acuerdo  |
| PLAZO_ATENCION_DIAS   | 15         | 01-01-27 a —        | Consejo      | 2027-1/3 |
+--------------------------------------------------------------------------------+

Catálogos » Parámetros » Nuevo parámetro
| Código [PLAZO_ATENCION_DIAS]   Valor [15,0000]                                   |
| Vigente desde [01-01-2027]   hasta [__-__-____]   Definido por [Consejo______]   |
| Acuerdo del Consejo [Sesión 2027-1 · Acuerdo 3 · Plazos ▾]                       |
```

### Procesos anuales

```
Catálogos » Procesos anuales                                    [ Abrir año 2028 ]
+--------------------------------------------------------------------------------+
| Año | Abierto el | Cerrado el | Reglas vigentes | Acciones                     |
| 2028 | —         | —          | 52              |                              |
| 2027 | 02-01-2027 | —         | 52              | [Cerrar]                     |
+--------------------------------------------------------------------------------+
```

- Abrir y cerrar piden confirmación con su efecto: «Se abrirá el proceso 2028 y los folios de todos los procesos partirán en 1».

Mensajes [SUGERIDO]:

- «El nemónico ya existe» (sin distinguir mayúsculas).
- «El porcentaje debe estar entre 0 y 100».
- «Los montos no pueden ser negativos».
- «La vigencia se superpone con otra regla» (DRS) y «La vigencia se superpone con otro valor del parámetro».
- «La vigencia debe estar dentro del año de la regla».
- «Debe indicar el acuerdo del Consejo» (DRS, RF-CSJ-002).
- «Falta el código contable para Isapre» (DRS) y «Debe marcar un código contable predeterminado».
- «Esta regla ya está vigente: use Nueva versión».
- «El proceso anual 2028 ya está abierto» y «El proceso anual 2027 no está abierto».
- Confirmaciones: «Regla guardada», «Nueva versión creada», «Se copiaron 52 reglas a 2028», «Proceso 2028 abierto».

## 5. Base de datos (Flyway)

| Migración | Contenido |
|---|---|
| `V11__beneficios_reglas.sql` | Ocho tablas en el esquema `catalogo`: nemonico, beneficio, codigo_contable, beneficio_regla, beneficio_regla_cuenta, parametro, proceso_anual y folio_secuencia. Sin semilla (D-P6B-2) |

- Columnas del diseño, más `activo` en nemonico y codigo_contable (D-P6-3) y las columnas de convención de auditoría.
- **Ajustes al diccionario 10.5 [SUGERIDO]:**
  - Montos en pesos `numeric(12,0)` (convención 10.1): tope_beneficio y tope_anual.
  - `beneficio_regla.sistema_salud` con CHECK FONASA o ISAPRE; nulo para un subsidio que no depende de salud.
  - CHECK de vigencia: `vigente_hasta` nula o mayor o igual a `vigente_desde`, y ambas dentro de `anio` en las reglas.
  - Índice único parcial para una sola cuenta predeterminada por regla.
  - `beneficio_regla.acuerdo_id` y `parametro.acuerdo_id` con FK hacia `consejo.acuerdo`, solo para integridad (A-5), e índice.
  - `folio_secuencia.proceso` con CHECK de los procesos definidos en código.
- **Sin superposición de vigencias:** la valida el servicio, con bloqueo de la fila del beneficio (o del código del parámetro) mientras guarda. No se usa una restricción EXCLUDE, que exige la extensión btree_gist (S-6).
- **Compatibilidad:** solo agrega tablas nuevas; compatible con la versión anterior.

## 6. Diseño

- **Catálogos genéricos:** se agregan tres definiciones (nemónicos, beneficios y códigos contables) y dos tipos de campo, entero y sí/no, para la carencia y «catástrofe». El nemónico se guarda en mayúsculas (S-1) y la ficha del nemónico agrega la lista de sus beneficios y los avisos de cuentas faltantes.
- **Carencia por omisión (RN-004):** al crear un beneficio, la carencia se propone en 1 mes si es médico o de catástrofe y en 6 en los demás casos; es editable.
- **`ReglasServicio`:** crear, modificar (solo si la vigencia aún no empieza), nueva versión, copiar año, listar con filtros y exportar. Valida porcentaje, montos, vigencias, acuerdo y cuenta predeterminada. Audita CREAR, MODIFICAR, NUEVA_VERSION y COPIAR_ANIO con valores anterior y nuevo.
- **Solicitable:** un beneficio es solicitable en una fecha y sistema si está activo, tiene una regla vigente y la regla tiene una cuenta predeterminada (RF-CAT-002).
- **`ParametrosServicio`:** igual que las reglas, por código. El código va en mayúsculas, con letras, números y guion bajo. La lista de códigos no se fija en P6B: se registran a medida que se conocen (S-5).
- **`ProcesosAnualesServicio`:** abrir un año crea `proceso_anual` y una fila de `folio_secuencia` en 0 por cada proceso; cerrar registra la fecha. Los años de folios anteriores no se tocan.
- **`Folios`:** `siguiente(proceso, anio)` incrementa con `update … returning`, dentro de la transacción de quien lo pide (propagación obligatoria), así dos solicitudes simultáneas nunca reciben el mismo número. Si el año no está abierto, rechaza con «El proceso anual <año> no está abierto».
- **Procesos con folio** (enum en catalogo, sección 10.1): solicitud_incorporacion, desafiliacion, solicitud, nomina, egreso, prestamo, convenio_solicitud y postulacion. Las sesiones del Consejo conservan su numeración propia (P5).
- **Elegir el acuerdo:** `Acuerdos` agrega `recientes(desde)`, con sesión, número y materia, para la lista del formulario. Al guardar se usa `Acuerdos.exigir` (P5).
- **`EnlacesDeAcuerdo` en catalogo:** entrega las reglas y parámetros que citan un acuerdo, con su ruta a la ficha.
- **Exportación:** `comun.ExportadorTabular` con las columnas de cada grilla, auditada.

## 7. Pruebas

Cada prueba cita su requisito. Los datos son inventados y no chocan con otras pruebas (nemónicos con prefijo de prueba).

| Prueba | Qué verifica |
|---|---|
| `DefinicionCatalogoTest` (existente) | Las definiciones nuevas solo usan identificadores válidos |
| `NemonicosIT` | Aceptación de RF-CAT-002: el nemónico lista sus beneficios y códigos contables; nemónico repetido sin distinguir mayúsculas; carencia por omisión (RN-004); beneficio sin cuenta no solicitable |
| `ReglasIT` | Porcentaje fuera de rango, montos negativos, vigencia superpuesta o fuera del año, acuerdo obligatorio (RN-037), una sola cuenta predeterminada; nueva versión; aceptación de RF-CAT-004 y CP-07: un tope cambiado no altera la versión anterior; copiar año; auditoría |
| `ParametrosIT` | Valor vigente por fecha, superposición, acuerdo obligatorio, código inválido |
| `ProcesosAnualesIT` | Abrir crea los folios en 0; abrir el año siguiente no altera los anteriores; año ya abierto; folios consecutivos por proceso e independientes entre procesos; dos hilos simultáneos reciben números distintos; año no abierto |
| `EnlacesAcuerdoIT` | Aceptación de RF-CSJ-002: la ficha del acuerdo muestra la regla y su sesión |
| `ReglasPantallasIT` | Permisos de P-02: ADM crea, modifica, abre y cierra; JBI consulta y exporta; BNF, FIN y COO solo consultan; JFI recibe 403. Validaciones junto al campo y la ficha muestra lo guardado |
| `ModulosTest` (existente) | catalogo depende de consejo; sin ciclos |

## 8. Seguridad y datos personales

- Permisos en el servidor con `@PreAuthorize` sobre `PERMISO_CAT_*`, bajo `/catalogos/**`, con CSRF activo.
- Sin SQL armado con datos del usuario: las pantallas propias usan JPA o JdbcClient con parámetros; el orden sale de una lista permitida.
- Sin datos personales: los parámetros y reglas son montos y textos de Bienestar.

## 9. Impacto en pipeline, operación y logs

Sin dependencias ni variables nuevas. Sin cambios en Jenkins ni en los escaneos.

## 10. Rama y pull request

Rama `feature/E1-P6B-reglas` hacia `main` (D-3), un commit por paso y un pull request al final con la plantilla .github/pull_request_template.md, que aprueba Mauricio.

## 11. Reversa

Revertir el merge. `V11` solo crea tablas; en una base ya migrada se deshace con una migración nueva, y en desarrollo la base se puede recrear.

## 12. Pasos

Cada paso termina con `mvn clean verify` en verde y su commit.

| Paso | Contenido |
|---|---|
| P6B.1 | Este plan, `V11__beneficios_reglas.sql`, dependencia de consejo, definiciones de nemónicos, beneficios y códigos contables con los tipos de campo nuevos y la ficha del nemónico; `NemonicosIT` |
| P6B.2 | Reglas y topes: servicio, cuentas, versiones, copiar año, `ReglasDeBeneficio`, `Acuerdos.recientes`, `EnlacesDeAcuerdo` y pantallas; `ReglasIT`, `EnlacesAcuerdoIT` y parte de `ReglasPantallasIT` |
| P6B.3 | Parámetros: servicio, `Parametros` y pantallas; `ParametrosIT` |
| P6B.4 | Proceso anual y folios: servicio, `ProcesosAnuales`, `Folios` y pantalla; `ProcesosAnualesIT` y el resto de `ReglasPantallasIT` |
| P6B.5 | Documentación: DRS (.md y .docx), diseño, matriz si cambia, CLAUDE.md (D-P6B-1 a 3 y las S aprobadas), plan E1 con P6C y estado del proyecto |

## 13. Por confirmar con esta aprobación

| N.º | Propuesta [SUGERIDO] |
|---|---|
| S-1 | El nemónico se guarda en mayúsculas, lo que cumple «único sin distinguir mayúsculas» y unifica las variantes de los datos de origen |
| S-2 | Una regla o un parámetro se edita solo mientras su vigencia no empieza. Para cambiar uno vigente se usa «Nueva versión»: cierra el anterior el día previo y crea otro con su acuerdo. Así lo aplicado no cambia (RN-008) aunque aún no exista el módulo beneficio |
| S-3 | «Copiar año» copia las reglas vigentes al 31-12 del año de origen, con sus cuentas, desde el 01-01 del destino, todas con el acuerdo que se indique; si el destino ya tiene una regla para ese beneficio y sistema, esa no se copia y se informa |
| S-4 | Pueden estar abiertos dos años a la vez (por ejemplo, en enero, para solicitudes de diciembre). Cerrar es manual; abrir y cerrar exigen M, porque P-02 no tiene X |
| S-5 | Los parámetros no tienen lista fija de códigos ni semilla. El tope anual por afiliado (PA-09, RN-051) será el parámetro `TOPE_ANUAL_AFILIADO`, que se registra con su acuerdo cuando se conozca el valor |
| S-6 | La superposición de vigencias se valida en el servicio con bloqueo, sin la extensión btree_gist de PostgreSQL, que podría no estar permitida en los ambientes del Ministerio |

## 14. Pendientes

- **P6C:** prestaciones, coberturas e importación (RF-CAT-003). Necesita el formato y una muestra del archivo de prestaciones (PA-11), que entrega Mauricio.
- **Significado de «tope sobre el valor pagado»** (`tope_por_valor_pagado` del diccionario): la pantalla lo guarda como sí/no; su efecto en el cálculo se define con RF-BEN-002, con el reglamento.
- **Valores reales** de nemónicos, beneficios, códigos contables (PA-28), topes y parámetros: los carga Mauricio por pantalla o llegan con la migración (D-P6B-2).
- **Carencia por sistema de salud:** RF-CAT-004 la menciona por beneficio y sistema, pero el diccionario la deja en el beneficio. P6B sigue el diccionario; si el reglamento distingue por sistema, se agrega a la regla.
- Siguen pendientes las pruebas manuales de P4, P5, E1-ERR y P6A.
