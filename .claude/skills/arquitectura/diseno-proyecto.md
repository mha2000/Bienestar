# Diseño del proyecto · Sistema de Bienestar (MVP)

Estado: **aprobado por Mauricio el 10-12-2026; actualizado con las decisiones del 12-12 y del 14-12-2026 (campo de jubilado, catálogos y perfiles)** (arquitectura y modelo de datos, secciones 9 y 10 del DRS, con ingreso por usuario y contraseña) · En la etapa MVP todas las aprobaciones las realiza Mauricio.

Los agregados A-1 a A-5 (sección 8) se aprobaron el mismo día y ya están en el DRS. Si este archivo y el DRS difieren, rige el DRS y se avisa.

## 1. Arquitectura

Se propone un monolito modular en Java 21, Spring Boot 4.1 y Spring Modulith, con PostgreSQL 16 y migraciones Flyway.

### Contexto

```mermaid
flowchart LR
  U[Personal de Bienestar y coordinaciones] --> S[Sistema de Bienestar]
  A[Afiliados, fase 2] --> S
  S --> RC[Google reCAPTCHA]
  S --> FG[FirmaGob]
  S --> M[Servidor de correo]
  S <-->|archivos| UNR[UNR y remuneraciones]
  S <-->|archivos| B[Banco]
  S <-->|archivos| CT[Contabilidad SUSESO y SIGFE]
  S -->|archivos| AS[Aseguradora]
```

### Componentes

```mermaid
flowchart TD
  UI[Interfaz web] --> API[API REST /api/v1]
  API --> APP[Módulos de negocio]
  APP --> DB[(PostgreSQL 16)]
  APP --> FS[(Almacenamiento de documentos)]
  APP --> INT[Adaptadores: reCAPTCHA, FirmaGob, correo, archivos]
  APP --> V[Vault]
  APP --> OBS[Prometheus, Loki, Grafana]
```

## 2. Módulos del MVP

Cada módulo expone solo su interfaz pública y no accede a las tablas de otro. Las dependencias no forman ciclos y se verifican con Spring Modulith. En «reporte» y «notificacion» las dependencias se limitan a los módulos del MVP.

| Módulo | Responsabilidad | Puede depender de | Eventos que publica |
| --- | --- | --- | --- |
| auditoria | Registro de eventos de auditoría | ninguno | - |
| comun | Utilidades compartidas: exportar tablas a CSV y Excel | ninguno | - |
| consejo | Sesiones, actas y acuerdos del Consejo. Los módulos que citan acuerdos implementan EnlacesDeAcuerdo | documento, auditoria, comun | - |
| catalogo | Catálogos, reglas y parámetros. Pantalla genérica para los catálogos simples (D-P6-4). Interfaces públicas: Catalogos, ReglasDeBeneficio, Parametros, ProcesosAnuales y Folios; implementa EnlacesDeAcuerdo de consejo (P6B) | consejo, auditoria, comun | - |
| persona | Datos de personas, direcciones y contactos. Avisa a la persona cuando cambian sus datos (D-E2-P1-4) | catalogo, auditoria | PersonaModificada |
| acceso | Usuarios, perfiles y permisos | persona, catalogo, auditoria, comun | - |
| documento | Adjuntos, certificados y firma | auditoria | DocumentoFirmado |
| afiliado | Afiliación, estados, cuentas y cargas. Aplica el alcance del usuario con la interfaz AlcanceActual de comun (E2-P1) | persona, catalogo, consejo, documento, auditoria, comun | AfiliadoDesafiliado, CargaPorVencer |
| pago | Nóminas, egresos y resultado bancario | afiliado, catalogo, auditoria | PagoConfirmado, PagoRechazado |
| beneficio | Solicitudes, cálculo y saldos | afiliado, catalogo, documento, pago, auditoria | SolicitudAprobada, SolicitudRechazada |
| descuento | Aportes, planillas, liquidaciones y cuadratura | afiliado, catalogo, documento, auditoria | DescuentoImputado, DiferenciaDetectada |
| notificacion | Correos y alertas, escuchando eventos | documento y módulos que publican | - |
| reporte | Reportes y SLA, solo lectura | interfaces de consulta de todos | - |

Fuera del MVP: prestamo, seguro, convenio, salacuna y conciliacion.

## 3. Interfaces

- Recursos en plural bajo `/api/v1`, JSON, documentados con OpenAPI.
- [SUGERIDO] Errores con formato Problem Details, paginación y orden en toda lista.
- [SUGERIDO] Las cargas de archivos son idempotentes por huella del archivo.
- [SUGERIDO] Bloqueo optimista por campo `version`.

Integraciones del MVP: correo (INT-03), aportes (INT-04), banco (INT-05), cartola del banco para confirmar pagos (INT-10) Google reCAPTCHA v3 (INT-13) y la API PDF del Mineduc para generar los PDF desde plantillas HTML (INT-14). Detalle en la sección 12 del DRS.

## 4. Ingreso y autorización

- Spring Security con usuario y contraseña propios (PasswordEncoder), reCAPTCHA v3 y bloqueo según RN-039; LDAP cifrado como evolución y ClaveÚnica en fase posterior.
- Posterior al MVP: segundo factor propio como starter de Spring Boot en repositorio separado: códigos de un solo uso por celular o correo, caducidad corta, límite de intentos y librerías probadas.
- Autorización por módulo y acción CRUD, más filtro por región o por titular, aplicada en el servidor.
- FirmaGob solo para firma de documentos. Las sesiones web se comparten entre réplicas en PostgreSQL con Spring Session JDBC.

La interfaz web usa Thymeleaf con Bootstrap, según CLAUDE.md. El MVP no usa doble factor; su canal y su recuperación se definen después (PA-06). Las reglas de contraseña están en RN-047.

Valores de CLAUDE.md para el ingreso:

- reCAPTCHA v3 con puntaje mínimo 0,5; con puntaje bajo, reintento a los 30 segundos. Nunca desafíos con imágenes.
- Tercer intento fallido: bloqueo de 15 minutos (RN-039), con desbloqueo automático o por el Administrador; el bloqueo se audita.
- Mensaje de fallo: «No fue posible ingresar», sin revelar si el usuario existe.
- Si Google no responde, se permite ingresar con la contraseña, se mantiene el límite y se genera una alerta.
- Contraseña según RN-047: mínimo 12 caracteres, temporal en el primer ingreso, sin caducidad periódica y recuperación con una nueva temporal.
- Sin doble factor en el MVP.
- La configuración y los datos de la base se leen de un archivo .env que no se sube al repositorio. [SUPUESTO] En pruebas y producción, Vault entrega las mismas variables, incluida la clave secreta de reCAPTCHA (CLAUDE.md).
- La sesión expira a los 30 minutos, con aviso 2 minutos antes (skill ux-ui).

## 5. Modelo de datos

### Convenciones

- Base 3FN. Se copian a propósito porcentaje, tope y código contable aplicados, para conservar la historia (RN-008).
- [SUGERIDO] Un esquema PostgreSQL por módulo, con el nombre del módulo.
- Toda tabla tiene `id bigint` identidad como PK, salvo indicación.
- Auditoría en tablas de negocio: `creado_en timestamptz`, `creado_por bigint`, `actualizado_en?`, `actualizado_por?`, `version int`.
- Borrado lógico con `eliminado_en?` y `eliminado_por?`; los índices únicos excluyen eliminados.
- Montos en pesos `numeric(12,0)`, UF `numeric(12,2)`, porcentajes `numeric(5,2)`. Período mensual: `date` con día 1.
- Toda FK lleva índice. Las FK entre esquemas se usan solo para integridad: no hay consultas ni relaciones JPA entre módulos.
- Notación del diccionario: `?` permite nulo (sin `?` es NOT NULL); `→t` es FK a la tabla t; UK es único.

**Folios.** Todos los procesos llevan un folio secuencial y anual, que parte nuevamente al abrir el año. Los contadores de cada proceso son independientes.

- `catalogo.folio_secuencia`: proceso varchar(30), anio smallint →proceso_anual(anio), ultimo int (parte en 0); PK (proceso, anio); CHECK de los ocho procesos de la interfaz `ProcesoFolio` (P6B).
- Las tablas `solicitud_incorporacion`, `desafiliacion`, `prestamo`, `convenio_solicitud` y `postulacion` agregan folio_anio smallint y folio int, con UK (folio_anio, folio); en filas migradas pueden quedar vacíos.
- En `solicitud`, `nomina` y `egreso` el folio es su número anual.
- El folio se asigna al guardar, dentro de la misma transacción, con `Folios.siguiente` (P6B); si la transacción se revierte, el número no se consume. Un registro anulado conserva el suyo. Sin año abierto no hay folio (RN-011).

### Diagrama entidad-relación

```mermaid
erDiagram
  PERSONA ||--o{ AFILIADO : es
  PERSONA ||--o{ BENEFICIARIO : es
  AFILIADO ||--o{ BENEFICIARIO : tiene
  PARENTESCO ||--o{ BENEFICIARIO : clasifica
  INSTITUCION ||--o{ AFILIADO : emplea
  UNIDAD ||--o{ AFILIADO : ubica
  PROGRAMA ||--o{ AFILIADO : imputa
  AFILIADO ||--o{ CUENTA_BANCARIA : posee
  AFILIADO ||--o{ DESAFILIACION : registra
  SESION ||--o{ ACUERDO : adopta
  ACUERDO |o--o{ BENEFICIO_REGLA : aprueba
  ACUERDO |o--o{ PARAMETRO : fija
  ACUERDO |o--o{ SOLICITUD_INCORPORACION : resuelve
  ACUERDO |o--o{ DESAFILIACION : resuelve
  NEMONICO ||--o{ BENEFICIO : agrupa
  BENEFICIO ||--o{ BENEFICIO_REGLA : parametriza
  BENEFICIO_REGLA ||--o{ BENEFICIO_REGLA_CUENTA : admite
  CODIGO_CONTABLE ||--o{ BENEFICIO_REGLA_CUENTA : imputa
  BENEFICIO_REGLA ||--o{ COBERTURA : cubre
  BENEFICIO_REGLA_CUENTA ||--o{ COBERTURA : contabiliza
  PRESTACION ||--o{ COBERTURA : tiene
  AFILIADO ||--o{ SOLICITUD : presenta
  SOLICITUD ||--|{ SOLICITUD_DETALLE : contiene
  BENEFICIARIO ||--o{ SOLICITUD_DETALLE : recibe
  BENEFICIO_REGLA ||--o{ SOLICITUD_DETALLE : aplica
  SOLICITUD ||--o{ SOLICITUD_HISTORIAL : cambia
  NOMINA ||--|{ EGRESO : agrupa
  AFILIADO ||--o{ EGRESO : cobra
  EGRESO ||--|{ EGRESO_DETALLE : detalla
  CARTOLA ||--|{ CARTOLA_MOVIMIENTO : contiene
  EGRESO |o--o{ CARTOLA_MOVIMIENTO : confirma
  AFILIADO ||--o{ APORTE : paga
  AFILIADO ||--o{ CARGO : adeuda
  PERFIL ||--|{ PERFIL_PERMISO : define
  USUARIO ||--o{ USUARIO_PERFIL : tiene
  PERFIL ||--o{ USUARIO_PERFIL : asigna
```

### Acceso, persona, auditoría y documento

| Tabla | Campos | Restricciones e índices |
| --- | --- | --- |
| persona.persona | rut? varchar(12), nombres varchar(100), apellido_paterno? varchar(60), apellido_materno? varchar(60), nombre_origen? varchar(254), fecha_nacimiento? date, sexo? char(1), correo_personal? varchar(150), correo_institucional? varchar(150), primer_correo? varchar(150) | UK rut; CHECK sexo F o M; índice por apellidos y nombres. primer_correo se fija con el primer correo de la persona y no cambia: ahí se avisan los cambios de sus datos (D-E2-P1-4) |
| persona.direccion | persona_id →persona, tipo varchar(10), calle? varchar(254), comuna_id? →comuna, telefono? varchar(140) | CHECK tipo PARTICULAR o LABORAL |
| persona.contacto | persona_id →persona, nombre varchar(150), correo? varchar(150), telefono? varchar(20) | - |
| acceso.usuario | persona_id? →persona, login varchar(60), clave_hash? varchar(100), intentos_fallidos smallint, bloqueado_hasta? timestamptz, debe_cambiar_clave boolean, run? varchar(12), nombre varchar(150), cargo? varchar(100), region_id? →region, correo_acceso? varchar(150), activo boolean, aprobado_en? timestamptz, aprobado_por? →usuario | UK login; UK run; CHECK intentos_fallidos >= 0. clave_hash nulo hasta que se define la contraseña. run guarda el RUT de la persona del usuario (A-5) |
| acceso.perfil | nombre varchar(60), descripcion? varchar(200) | UK nombre |
| acceso.modulo | codigo varchar(3) PK, nombre varchar(80) | Semilla |
| acceso.perfil_permiso | perfil_id →perfil, modulo_codigo →modulo, crear, consultar, modificar, eliminar, aprobar, exportar boolean, alcance char(1) | PK (perfil_id, modulo_codigo); CHECK alcance T, R o P (D-P4-1) |
| acceso.usuario_perfil | usuario_id →usuario, perfil_id →perfil | PK (usuario_id, perfil_id) |
| auditoria.evento | ocurrido_en timestamptz, usuario_id? bigint, modulo varchar(20), entidad varchar(60), entidad_id? bigint, accion varchar(20), antes? jsonb, despues? jsonb | Solo inserción; índices (entidad, entidad_id) y ocurrido_en |
| documento.documento | tipo varchar(30), nombre varchar(200), mime varchar(80), tamano bigint, huella char(64), ruta varchar(300), entidad varchar(60), entidad_id bigint | Índice (entidad, entidad_id) |
| documento.certificado | tipo varchar(20), persona_ref bigint, codigo varchar(20), documento_id →documento, emitido_en timestamptz, anulado_en? timestamptz, estado_firma? varchar(15) | UK codigo; persona_ref sin FK para no depender de afiliado |

### Catálogos y Consejo

| Tabla | Campos | Restricciones e índices |
| --- | --- | --- |
| catalogo.region | codigo varchar(3), nombre varchar(80), activo boolean | UK codigo; UK nombre. Código CUT de dos dígitos (S-1 de P6A) |
| catalogo.provincia | region_id →region, codigo varchar(3), nombre varchar(80), activo boolean | UK (region_id, codigo). Código CUT de tres dígitos |
| catalogo.comuna | provincia_id →provincia, codigo varchar(5), nombre varchar(80), activo boolean | UK codigo (CUT, D-P6-6); UK (provincia_id, nombre) |
| catalogo.institucion | nombre varchar(120), activo boolean | UK nombre |
| catalogo.unidad | codigo varchar(10), institucion_id? →institucion, comuna_id? →comuna, nombre varchar(150), direccion? varchar(200), telefono? varchar(20), activo boolean | UK codigo |
| catalogo.institucion_previsional | regimen varchar(3), nombre varchar(80), activo boolean | CHECK AFP o IPS; UK (regimen, nombre) |
| catalogo.institucion_salud | sistema varchar(6), nombre varchar(80), activo boolean | CHECK FONASA o ISAPRE; UK nombre |
| catalogo.parentesco | nombre varchar(40), activo boolean | UK nombre |
| catalogo.programa | codigo varchar(5), nombre? varchar(100), activo boolean | UK codigo. Programa presupuestario o centro de costo |
| catalogo.nemonico | codigo varchar(12), nombre varchar(150), activo boolean | UK lower(codigo); CHECK codigo en mayúsculas (S-1 de P6B) |
| catalogo.beneficio | nemonico_id →nemonico, nombre varchar(200), tipo varchar(10), es_catastrofe boolean, carencia_meses smallint, activo boolean | CHECK tipo MEDICO o SUBSIDIO; carencia >= 0; UK (nemonico_id, lower(nombre)). Carencia propuesta por RN-004: 1 mes si es médico o de catástrofe, 6 en los demás casos |
| catalogo.codigo_contable | codigo varchar(10), descripcion varchar(150), activo boolean | UK codigo |
| catalogo.beneficio_regla | beneficio_id →beneficio, sistema_salud? varchar(6), anio smallint, porcentaje? numeric(5,2), tope_beneficio? numeric(12,0), tope_anual? numeric(12,0), tope_por_valor_pagado boolean, vigente_desde date, vigente_hasta? date, acuerdo_id? →acuerdo | CHECK porcentaje 0 a 100, montos >= 0, sistema FONASA o ISAPRE y vigencia dentro de anio; sin vigencias superpuestas por (beneficio, sistema), validado por el servicio (S-6 de P6B). Sistema nulo: subsidio que no depende de salud; un beneficio médico exige sistema. Lo vigente se cambia con una nueva versión (S-2 de P6B); acuerdo obligatorio en reglas nuevas (D-P6B-3) |
| catalogo.beneficio_regla_cuenta | beneficio_regla_id →beneficio_regla, codigo_contable_id →codigo_contable, predeterminada boolean | PK (beneficio_regla_id, codigo_contable_id); una sola predeterminada por regla. Admite varios códigos por nemónico y sistema |
| catalogo.prestacion | codigo_fonasa varchar(10), nombre text, grupo? varchar(2), subgrupo? varchar(2), procedencia varchar(10) | UK codigo_fonasa; CHECK procedencia FONASA o BIENESTAR (códigos propios) |
| catalogo.cobertura | prestacion_id →prestacion, beneficio_regla_id →beneficio_regla, codigo_contable_id →codigo_contable, tope_bono? numeric, porcentaje? numeric(5,2), tope_por_valor_pagado? boolean | UK (prestacion_id, beneficio_regla_id); FK (beneficio_regla_id, codigo_contable_id) →beneficio_regla_cuenta |
| catalogo.parametro | codigo varchar(40), valor numeric(14,4), vigente_desde date, vigente_hasta? date, definido_por? varchar(80), acuerdo_id? →acuerdo | UK (codigo, vigente_desde); CHECK codigo con mayúsculas, números y guion bajo; sin vigencias superpuestas por código. Sin lista fija de códigos (S-5 de P6B); acuerdo obligatorio en parámetros nuevos (D-P6B-3) |
| consejo.sesion | anio smallint, numero int, fecha date, tipo varchar(15), integrantes smallint, asistentes smallint, acta_documento_id? →documento, aprobada_en_sesion_id? →sesion | UK (anio, numero); CHECK asistentes <= integrantes; CHECK tipo ORDINARIA o EXTRAORDINARIA (D-P5-1); anio es el de la fecha. Integrantes y asistentes se calculan de sesion_integrante |
| consejo.sesion_integrante | sesion_id →sesion, orden int, nombre varchar(120), representacion? varchar(80), asistio boolean | PK (sesion_id, orden), sin id propio. Nombre y representación, sin RUT (D-P5-2) |
| consejo.acuerdo | sesion_id →sesion, numero smallint, materia varchar(30), texto text | UK (sesion_id, numero) |
| catalogo.proceso_anual | anio smallint, abierto_en? date, cerrado_en? date | UK anio. Puede haber dos años abiertos; un año cerrado no se reabre (S-4 de P6B) |

### Afiliado, beneficio y pago

| Tabla | Campos | Restricciones e índices |
| --- | --- | --- |
| afiliado.afiliado | persona_id →persona, rut varchar(12), nombres varchar(100), apellido_paterno? varchar(60), apellido_materno? varchar(60), nombre_busqueda text, region_id? →region, motivo_anulacion? varchar(300), institucion_id? →institucion, unidad_id? →unidad, rol_mineduc? varchar(15), sub_rol? varchar(10), programa_id? →programa, estado_afiliacion varchar(12), situacion_laboral? varchar(10), moroso boolean, habilitado boolean, calidad_juridica? varchar(10), escalafon? varchar(15), grado? smallint, asignacion_profesional? boolean, indicador_titulo? smallint, serbima? boolean, estado_civil? varchar(10), institucion_previsional_id? →institucion_previsional, institucion_salud_id? →institucion_salud, destacado_en? varchar(254), fecha_ingreso_institucion? date, fecha_afiliacion? date, fecha_continuidad? date, fecha_renuncia? date, afiliado_antes_de_jubilar? boolean (12-12-2026, RN-049: falso marca al jubilado que no estuvo afiliado antes de jubilar) | UK persona_id donde estado VIGENTE; CHECK calidad PLANTA o CONTRATA; índices por estado y unidad. Institución, situación laboral y fecha de afiliación son obligatorias en altas nuevas; pueden faltar en filas migradas. region_id es la región de la comuna de la unidad (D-E2-3); RUT y nombres son una copia de persona para buscar (A-5); el módulo mantiene ambas al día |
| afiliado.solicitud_incorporacion | folio_anio smallint, folio int, estado varchar(15), rut varchar(12), nombres varchar(100), apellido_paterno varchar(60), apellido_materno? varchar(60), datos jsonb, fecha_recepcion date, motivo? varchar(300), enviada_por? bigint, fecha_aprobacion? date, resuelta_por? bigint, fecha_primer_descuento? date, afiliado_id? →afiliado | UK (folio_anio, folio); CHECK estado EN_PREPARACION, EN_REVISION, APROBADA, REGISTRADA o RECHAZADA; CHECK fecha_aprobacion si y solo si Aprobada o Registrada; CHECK afiliado_id si y solo si Registrada; CHECK motivo si Rechazada; UK parcial por rut en los estados abiertos (una solicitud abierta por persona). La solicitud guarda su propia copia de los datos del formulario en datos (E2-P2); la persona y la ficha se crean al registrar la afiliación. La fecha de aprobación es la de afiliación (D-E2-P2-3). Reemplaza el diseño anterior, con fecha y acuerdo del Consejo: aprueba la Jefatura (RN-050). Los adjuntos están en documento.documento, con entidad solicitud_incorporacion |
| afiliado.desafiliacion | folio_anio smallint, folio int, afiliado_id →afiliado, motivo varchar(30), detalle? varchar(300), fecha_solicitud? date, documento_id? →documento, acuerdo_id? →acuerdo, resolucion? varchar(10), fecha? date | UK (folio_anio, folio); CHECK motivo RENUNCIA, FALLECIMIENTO, DESVINCULACION, NO_PAGO_APORTE, PERMISO_SIN_GOCE u OTRO; CHECK detalle obligatorio si motivo OTRO; CHECK resolucion ACEPTA o RECHAZA; CHECK fecha de baja solo con resolución ACEPTA en una renuncia; UK parcial por afiliado_id con motivo RENUNCIA y sin resolución (una renuncia pendiente por afiliado). fecha es la de la baja. La renuncia exige solicitud escrita, acuerdo del Consejo de una sesión posterior y resolución ACEPTA antes de fijar la fecha; los demás motivos no pasan por el Consejo. Una baja no se deshace: se anula el registro y se presenta otra solicitud (E2-P3) |
| afiliado.estado_historial | afiliado_id →afiliado, atributo varchar(20), valor_anterior? varchar(30), valor_nuevo varchar(30), cambiado_en timestamptz, cambiado_por? bigint, motivo? varchar(300) | Índice (afiliado_id, cambiado_en). atributo es ESTADO, MOROSIDAD o HABILITACION; cambiado_por es el id del usuario y la pantalla muestra solo su nombre (E2-P3) |
| afiliado.cuenta_bancaria | afiliado_id →afiliado, banco_id →catalogo.banco, tipo varchar(12), numero varchar(20), estado varchar(12), resuelta_por? bigint, resuelta_en? timestamptz, motivo? varchar(300) | CHECK tipo CORRIENTE, VISTA, AHORRO o CUENTA_RUT; CHECK numero de 6 a 20 dígitos; CHECK estado PENDIENTE, APROBADA, RECHAZADA o REEMPLAZADA; CHECK resuelta_en si y solo si no está pendiente; CHECK motivo si Rechazada; UK parcial por afiliado_id en PENDIENTE (una pendiente) y en APROBADA (una en uso). creado_por es quien la registró. Una cuenta aprobada pasa a REEMPLAZADA cuando se aprueba otra: es el historial (E2-P4) |
| catalogo.banco | codigo varchar(3), nombre varchar(80), activo boolean | UK codigo; UK nombre; CHECK codigo de tres dígitos. Semilla de los 18 bancos de la CMF con su código SBIF (consultada el 18-12-2026; copia en docs/fuentes) |
| afiliado.beneficiario | afiliado_id →afiliado, persona_id →persona, parentesco_id →parentesco, estado varchar(10), rex? varchar(60), fecha_inicio? date, fecha_termino? date, aprobado_por? bigint, aprobado_en? timestamptz | UK (afiliado_id, persona_id); CHECK termino >= inicio; índice por fecha_termino. El titular se registra con parentesco Afiliado |
| afiliado.prorroga | beneficiario_id →beneficiario, rex? varchar(30), fecha_termino date | - |
| beneficio.solicitud | anio smallint, correlativo int, numero_origen? varchar(12), afiliado_id →afiliado, institucion_salud_id? →institucion_salud, fecha_solicitud_afiliado? date, fecha_recepcion date, forma_pago varchar(8), estado varchar(12), monto_total numeric | UK (anio, correlativo), que es el folio anual; índices (afiliado_id, anio) y estado |
| beneficio.solicitud_detalle | solicitud_id →solicitud, beneficiario_id? →beneficiario, beneficiario_origen? varchar(100), beneficio_regla_id →beneficio_regla, cobertura_id? →cobertura, bonos smallint, monto_copago numeric, monto_solicitado numeric, monto_pagado? numeric, porcentaje_aplicado? numeric(5,2), tope_aplicado? numeric, codigo_contable_aplicado varchar(10), motivo_rechazo? varchar(300), fecha_documento? date, tipo_documento? varchar(20), numero_documento? varchar(30), rut_prestador? varchar(12). Los cuatro datos del documento de gasto son obligatorios en altas nuevas; índice (rut_prestador, tipo_documento, numero_documento) para detectar repetidos | CHECK bonos > 0 y montos >= 0; beneficiario_id obligatorio salvo en filas migradas, que conservan el nombre de origen |
| beneficio.solicitud_historial | solicitud_id →solicitud, estado_anterior? varchar(12), estado_nuevo varchar(12), usuario_id bigint, ocurrido_en timestamptz, motivo? varchar(300) | Base del SLA |
| pago.nomina | anio smallint, numero int, fecha date, estado varchar(12), autorizado_por? bigint, enviado_en? timestamptz, total numeric | UK (anio, numero) |
| pago.egreso | anio smallint, numero int, nomina_id →nomina, afiliado_id? →afiliado, destinatario varchar(150), tipo_documento varchar(8), cuenta? varchar(120), numero_cheque? varchar(20), fecha_egreso date, fecha_pago? date, fecha_cheque? date, estado varchar(12), monto numeric, motivo_fallo? varchar(300), origen_tipo varchar(20), origen_id bigint, observacion? varchar(200), preparado_por? varchar(60), firmante_contabilidad? varchar(100), firmante_servicio? varchar(100) | UK (anio, numero); UK (origen_tipo, origen_id) donde estado distinto de FALLIDO |
| pago.egreso_detalle | egreso_id →egreso, linea smallint, codigo_contable varchar(10), glosa varchar(150), numero_cheque? varchar(20), fecha? date, debe numeric, haber numeric | UK (egreso_id, linea); CHECK debe >= 0 y haber >= 0. Líneas del comprobante de egreso |
| pago.cartola | [SUGERIDO] nombre varchar(200), huella char(64), cargada_en timestamptz, cargada_por bigint | UK huella. Archivo de cartola usado para confirmar pagos |
| pago.cartola_movimiento | [SUGERIDO] cartola_id →cartola, fecha date, glosa varchar(200), referencia? varchar(40), monto numeric, egreso_id? →egreso, rut? varchar(12), tipo_movimiento varchar(40) (RN-048) | Índices (rut, tipo_movimiento), (fecha, monto) y egreso_id |

### Aportes y avisos

| Tabla | Campos | Restricciones e índices |
| --- | --- | --- |
| descuento.carga_archivo | tipo varchar(20), institucion_id? →institucion, periodo date, nombre varchar(200), huella char(64), estado varchar(12), filas_ok int, filas_error int | UK huella |
| descuento.aporte (MVP) | afiliado_id →afiliado, periodo date, monto_uf? numeric(12,2), monto? numeric, origen varchar(8), carga_archivo_id? →carga_archivo, medio_pago? varchar(15) [SUGERIDO] (manual o transferencia) | UK (afiliado_id, periodo) donde origen es carga; puede haber varios pagos manuales por período. CHECK monto o monto_uf |
| descuento.cargo (MVP) | afiliado_id →afiliado, periodo date, monto_uf numeric(12,2), estado varchar(12), carga_archivo_id? →carga_archivo | UK (afiliado_id, periodo). Cuota social esperada; los pagos parciales se imputan contra el cargo. Estado Pagado o Pendiente (confirmado el 10-12-2026) |
| notificacion.notificacion | tipo varchar(30), destinatario varchar(150), asunto varchar(200), entidad? varchar(60), entidad_id? bigint, estado varchar(12), intentos smallint, enviado_en? timestamptz | Índice estado |
| notificacion.alerta | tipo varchar(30), entidad varchar(60), entidad_id bigint, perfil_destino varchar(60), estado varchar(12) | UK (tipo, entidad, entidad_id) donde ABIERTA |

### Datos semilla y validaciones

| Catálogo | Valores | Origen |
| --- | --- | --- |
| Estado de solicitud | Recepcionado, En revisión, Aprobado, Rechazado, Enviado al banco, Pagado, Rechazado por el banco, Anulado | Validado el 12-12-2026 (PA-23) |
| Estado de afiliación | Vigente, Renunciado, Fallecido, Desafiliado | Validado el 12-12-2026 (PA-23); Desafiliado se agrega el 18-12-2026 (E2-P3) para las bajas que no son renuncia ni fallecimiento |
| Situación laboral | Activo, Jubilado (Pasivo es lo mismo que Jubilado y se unifica) | Validado el 12-12-2026 (PA-23) |
| Calidad jurídica | Planta, Contrata | Insumos y R7 |
| Escalafón | Directivo, Profesional, Técnico, Administrativo, Auxiliar | R4 |
| Estado civil | Soltero, Casado, Viudo, Otro | R4 |
| Motivo de baja | No pago de aporte, Renuncia, Desvinculación, Fallecimiento, Permiso sin goce de sueldo, Otro | R1 |
| Forma de pago | Depósito, Cheque | R4 |
| Instituciones | Las cinco de la sección 3.5 | R1 |
| Perfiles | Administrador, Jefatura de Bienestar, Beneficios, Finanzas, Jefe de Finanzas | R7; PA-03 y PA-32; definidos el 14-12-2026 |
| Territorio, AFP, Isapres, unidades, parentescos, beneficios | Se cargan desde la migración | R4, DBF |

Validaciones al guardar: sección 10.9 del DRS.

### Datos personales y sensibles

| Datos | Tablas | Protección |
|---|---|---|
| Identificación y contacto, incluidos menores | persona.*, afiliado.beneficiario | Acceso por perfil y región; auditoría de cambios |
| Salud | beneficio.solicitud, beneficio.solicitud_detalle, documento.documento, salud del afiliado | Acceso restringido y registro de consultas (RNF-007) |
| Remuneraciones y cuentas bancarias | afiliado.cuenta_bancaria, pago.*, descuento.aporte | Acceso restringido; auditoría de cambios |
| Credenciales | acceso.usuario | Contraseña solo como hash; nunca en logs |

Borrado lógico en tablas de negocio; auditoria.evento solo admite inserción. Plazos de conservación: pendientes de revisión legal (Ley 21.719).

## 6. Etapas de implementación

Cada etapa termina con pruebas y su aprobación. Las migraciones Flyway se escriben por módulo en la etapa que lo usa.

| Etapa | Contenido |
|---|---|
| E1 | Base del proyecto y pipeline, auditoria, documento, acceso, persona, catalogo y consejo (plan en docs/plan-E1.md) (sin doble factor en el MVP) |
| Siguientes | Según la sección 20 del DRS: afiliados y cargas, beneficios, pagos y aportes, reportes y migración |

## 7. Riesgos y operación

- Reglas de cálculo sin confirmar y calidad de los datos de origen (sección 17 del DRS).
- La aplicación corre con réplicas en Kubernetes: ninguna sesión ni contador puede quedar solo en la memoria de un pod.
- Actuator no se publica.
- Pruebas con Testcontainers y PostgreSQL 16, con datos inventados o anonimizados.
- Respaldo y recuperación de la base: requiere un responsable aparte; no está cubierto por este diseño.

## 8. Agregados aprobados el 10-12-2026

| N.º | Agregado | Motivo |
|---|---|---|
| A-1 | Fecha, tipo, número y prestador del documento de gasto en beneficio.solicitud_detalle, con índice para detectar repetidos | AUD-22 |
| A-2 | Tabla descuento.cargo de cuota social: se genera cada mes desde los archivos de remuneraciones (descontados y no descontados) y se regulariza con pagos manuales (RN-041, RN-042) | AUD-13 (incorporado en parte) |
| A-3 | Aprobación de la cuenta bancaria antes de pagar (RN-040) | AUD-19 (incorporado en parte) |
| A-4 | Sesiones web en PostgreSQL con Spring Session JDBC | Réplicas sin estado en memoria |
| A-5 | Claves foráneas entre esquemas solo para integridad, sin consultas ni relaciones JPA entre módulos | Límites de los módulos |

## 9. Pendientes

- PA-31 y PA-32 cerradas el 12-12-2026 (RN-053 a RN-055). Las tablas pago.cartola y pago.cartola_movimiento siguen [SUGERIDO] y sin aprobar.
- PA-06 (después del MVP): doble factor, canal y recuperación.
- Demás preguntas abiertas (sección 18) y condiciones del Anexo D.8 del DRS.

## 10. Fuera de alcance

- Afiliación de personas a honorarios.
- Altas y bajas en el seguro complementario: se ejecutan en el portal de la aseguradora.
- Emisión de resoluciones exentas (REX): solo se registran las totalmente tramitadas.
- Integraciones en línea en el MVP: el intercambio es por carga de archivos.
- Transferencias en línea con el banco en el MVP; el objetivo del RFI queda para una fase posterior.
- Respaldo y recuperación de la base de datos como desarrollo: requiere un responsable aparte (PA-17).
- El desarrollo detallado de finanzas, contabilidad y continuidad del negocio (Anexo E, sección E.1): queda para una segunda parte, con levantamiento propio.
- Los hallazgos de modelo de datos y reglas de proceso AUD-24 a AUD-27 (Anexo E): quedan para una segunda parte.
