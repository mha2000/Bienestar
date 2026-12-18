# DRS Sistema de Bienestar

Dec 10, 2026 · @Mauricio

## 1. Control del documento

| Campo | Valor |
| --- | --- |
| Documento | Documento de Requerimientos de Software (DRS) |
| Sistema | Sistema de Bienestar |
| Organización | Servicio de Bienestar, Ministerio de Educación |
| Versión | 0.2 (aprobada de forma provisional para generar el MVP) |
| Fecha | 10-12-2026 |
| Autor responsable | Mauricio, con asistencia de Claude |
| Aprobación | Provisional, 10-12-2026: se puede generar el MVP. Las condiciones del Anexo D.8 y las preguntas de la sección 18 siguen abiertas. Arquitectura (sección 9) y modelo de datos (sección 10) aprobados por Mauricio el 10-12-2026. En la etapa MVP todas las aprobaciones las realiza Mauricio |

| Versión | Fecha | Cambio |
| --- | --- | --- |
| 0.1 | 10-12-2026 | Primera versión a partir de los insumos de 2022, las maquetas y las respuestas del 10-12-2026 |
| 0.2 | 10-12-2026 | Campos DBF aclarados, desafiliación y módulo Consejo (AUD-03 y AUD-04), comprobante de egreso, auditoría (Anexo D), exclusiones para la segunda parte (Anexo E) y alineación con CLAUDE.md |
| 0.2 + cambios del 12-12-2026 | 12-12-2026 | Respuestas del 12-12-2026: preguntas de la sección 18 y condiciones del Anexo D.8; reglas de afiliación (RN-049 y RN-050) y nuevas RN-051 a RN-057; cambios en RN-009, RN-026, RN-033 y RN-043; flujos PR-02 y PR-03; catálogos de 10.8; campo nuevo en afiliado.afiliado; RF-AFI-001. Aprobado por Mauricio el 14-12-2026. Detalle en docs/decisiones-DRS-2026-12-12.md |
| 0.2 + cambios del 14-12-2026 | 14-12-2026 | Perfiles del MVP (sección 4): Supervisor pasa a Jefatura de Bienestar, Registro y validación a Beneficios y Contador a Finanzas; nuevo perfil Jefe de Finanzas; doble aprobación de pagos por la Jefatura de Bienestar y el Jefe de Finanzas (RN-054); objetivos de respaldo (RNF-015); los PDF del sistema se generan con la API PDF del Mineduc (INT-14). Aprobado por Mauricio el 14-12-2026. El .docx quedó al día con el .md el mismo día |
| 0.2 + P4 del 14-12-2026 | 14-12-2026 | Permisos con aprobar, exportar y alcance en acceso.perfil\_permiso (D-P4-1); la Jefatura de Bienestar aprueba el ingreso de los usuarios (D-P4-2); las jefaturas exportan (D-P4-5); el RUT del usuario se guarda en acceso.usuario.run. Aprobado por Mauricio |
| 0.2 + P5 del 14-12-2026 | 14-12-2026 | Consejo: sesión Ordinaria o Extraordinaria (D-P5-1); integrantes con nombre, representación y asistencia en consejo.sesion\_integrante (D-P5-2); materia del acuerdo en texto libre (D-P5-3); cambios auditados aun con el acta aprobada (D-P5-4); módulo compartido comun para exportar. Aprobado por Mauricio |
| 0.2 + P6A del 15-12-2026 | 15-12-2026 | Catálogos simples: columna activo en todos (D-P6-3), CUT en región, provincia y comuna (D-P6-6), semilla de fuentes oficiales con copia en docs/fuentes (D-P6-2), pantalla genérica (D-P6-4), perfil Coordinación regional y región del usuario (D-P6-5, D-P4-3). Aprobado por Mauricio |
| 0.2 + P6B del 15-12-2026 | 15-12-2026 | Nemónicos, beneficios y códigos contables con activo; reglas y topes con montos en pesos, versiones (S-2) y acuerdo obligatorio (D-P6B-3); parámetros sin lista fija (S-5); proceso anual con dos años abiertos (S-4) y folios por proceso; sin semilla de estas tablas (D-P6B-2); prestaciones y coberturas pasan a P6C (D-P6B-1). Aprobado por Mauricio |
| 0.2 + E2-P4 del 18-12-2026 | 18-12-2026 | Cuenta bancaria de transferencia (RF-AFI-006, RN-040, RN-046, RN-055): catálogo de bancos de la CMF; una cuenta aprobada en uso y las anteriores como historial; la registran Finanzas y la Jefatura y queda pendiente hasta que la apruebe el Jefe de Finanzas, que no es quien la registró; número enmascarado salvo para Finanzas y el Jefe de Finanzas; aviso por correo a la persona sin el número. Aprobado por Mauricio |
| 0.2 + E2-P3 del 18-12-2026 | 18-12-2026 | Estados, morosidad, habilitación y desafiliación (RF-AFI-003, RF-AFI-004): estado Desafiliado para las bajas que no son renuncia ni fallecimiento; la morosidad es una marca manual de la Jefatura, con motivo e historial, que recalcula la habilitación; Beneficios y la Jefatura registran la solicitud de renuncia, con respaldo obligatorio, y la Jefatura registra la resolución del Consejo y las demás bajas; una baja no se deshace; la baja no es futura ni anterior a la afiliación; la pantalla no muestra el aviso sobre la devolución de aportes (RN-035). Aprobado por Mauricio |
| 0.2 + E2-P2 del 18-12-2026 | 18-12-2026 | Solicitud de incorporación (RF-AFI-001, RN-050): estados en preparación, en revisión, aprobada, registrada y rechazada, con devolución para corregir; tres adjuntos obligatorios (D-E2-P2-2); la Jefatura de Bienestar aprueba y no aprueba quien la ingresó o la envió; la fecha de afiliación es la de la aprobación (D-E2-P2-3); una solicitud abierta por persona; la Coordinación regional no las ve. Aprobado por Mauricio |
| 0.2 + E2-P1 del 16-12-2026 | 16-12-2026 | Ficha y búsqueda de afiliados: alcance regional aplicado (D-E2-3, D-E2-P1-2); registro de afiliados existentes por la Jefatura de Bienestar (D-E2-P1-1); correo propio del usuario para recibir contraseñas temporales (D-E2-P1-3); aviso a la persona, en su primer correo registrado, cuando cambian sus datos personales (D-E2-P1-4). Aprobado por Mauricio |

**Marcas usadas.** \[SUPUESTO\]: se asume por falta de dato y se justifica. \[SUGERIDO\]: no está en los insumos y requiere validación. PA-nn: pregunta abierta de la sección 18.

## 2. Introducción

### 2.1 Propósito

Este documento define qué debe construir el equipo de desarrollo para reemplazar el sistema FileMaker 3.1 y las planillas Excel del Servicio de Bienestar.

### 2.2 Alcance incluido

| Código | Módulo | Entrega |
| --- | --- | --- |
| ACC | Accesos, usuarios y perfiles | MVP |
| CAT | Catálogos y parámetros | MVP |
| CSJ | Consejo Administrativo: sesiones, actas y acuerdos | MVP \[SUPUESTO\] |
| AFI | Afiliados | MVP |
| CAR | Cargas | MVP |
| BEN | Solicitud de beneficios y subsidios | MVP |
| PAG | Pagos | MVP |
| DES | Aportes y descuentos | MVP parcial (carga de aportes) y fase 2 |
| REP | Reportes, consultas y SLA | MVP parcial y fases siguientes |
| POR | Portal del afiliado | Fase 2 \[SUPUESTO\] |
| PRE | Préstamos | Fase 2 \[SUPUESTO\] |
| SEG | Seguro complementario | Fase 2 \[SUPUESTO\] |
| CER | Certificados y firma electrónica | Fase 2 \[SUPUESTO\] |
| CON | Convenios | Fase 3 \[SUPUESTO\] |
| CNB | Conciliación bancaria y contabilidad | Fase 3 \[SUPUESTO\] |
| SCJ | Sala cuna y jardín infantil | Fase 4 (posterior al MVP, confirmado) |

&#91;SUPUESTO\] El orden de las fases sigue las dependencias: préstamos y seguro usan descuentos; conciliación usa pagos y descuentos.

### 2.3 Alcance excluido

- Afiliación de personas a honorarios.
- Altas y bajas en el seguro complementario: se ejecutan en el portal de la aseguradora.
- Emisión de resoluciones exentas (REX): solo se registran las totalmente tramitadas.
- Integraciones en línea en el MVP: el intercambio es por carga de archivos.
- Transferencias en línea con el banco en el MVP; el objetivo del RFI queda para una fase posterior.
- Respaldo y recuperación de la base de datos como desarrollo: requiere un responsable aparte (PA-17).
- El desarrollo detallado de finanzas, contabilidad y continuidad del negocio (Anexo E, sección E.1): queda para una segunda parte, con levantamiento propio.
- Los hallazgos de modelo de datos y reglas de proceso AUD-24 a AUD-27 (Anexo E): quedan para una segunda parte.

### 2.4 Glosario

| Término | Definición |
| --- | --- |
| Afiliado | Persona incorporada al Servicio de Bienestar. \[SUPUESTO\] El insumo no la define (PA-08) |
| Carga | Beneficiario asociado a un afiliado, con parentesco y vigencia |
| Beneficiario | Afiliado o carga que recibe una prestación |
| Beneficio / Subsidio | Reembolso o aporte que otorga Bienestar. Definición formal pendiente (PA-08) |
| Nemónico | Sigla que identifica un grupo de beneficios o subsidios |
| Prestación | Atención de salud identificada por código Fonasa |
| Código contable | Código de imputación asociado a nemónico y sistema de salud |
| Cuota social | Aporte periódico del afiliado a Bienestar |
| REX | Resolución exenta |
| UNR | Área que aplica los descuentos por planilla. Significado de la sigla pendiente (PA-07) |
| PSGS / PCGS | Estados citados en el diagrama de procesos, sin definición (PA-07) |
| Alcance líquido | Capacidad de pago exigida para un préstamo; la define el Consejo (PA-13) |
| Habilitado | Condición que permite entregar beneficios a un afiliado |
| SLA | Tiempos de respuesta de las acciones del equipo de Bienestar |

### 2.5 Referencias

| Ref. | Documento |
| --- | --- |
| R1 | RFI sistema de bienestar, 30-06-2022 (consulta al mercado), anexos 4 y 5 |
| R2 | Consultas RFI MINEDUC y respuestas |
| R3 | Diagrama General.bpm, 22-07-2022 |
| R4 | Maquetas del sistema FileMaker (15 imágenes) |
| R5 | Sistema de bienestar 4 y borradores anteriores |
| R6 | Guía de arquitectura del equipo |
| R7 | Respuestas a hallazgos y preguntas, 10-12-2026 |

## 3. Contexto del negocio

### 3.1 Problema

Bienestar administra beneficios, subsidios, préstamos, atención social, salas cuna y jardines con FileMaker y Excel. Esto no garantiza la integridad ni la oportunidad de la información y dificulta la operación, el control de gestión y los reportes. Además, el sistema actual en FileMaker 3.1 solo puede contener un año de datos, y se requieren al menos 5. En 2022 había unos 2.942 afiliados y 1.870 cargas (4.812 beneficiarios).

### 3.2 Objetivos medibles

Los insumos declaran los objetivos sin metas. Las metas de esta tabla son \[SUGERIDO\].

| ID | Objetivo (insumo) | Indicador | Meta \[SUGERIDO\] |
| --- | --- | --- | --- |
| OBJ-01 | Información de afiliados centralizada y consistente | Registros operativos fuera del sistema (FileMaker, Excel) en módulos entregados | 0 desde el 01-01-2028 |
| OBJ-02 | SLA en actividades operativas | Solicitudes con fecha y responsable en cada cambio de estado | 100% |
| OBJ-03 | Comportamiento histórico de beneficios y pagos | Años de historial consultable al inicio | 5 años |
| OBJ-04 | Control de altas y bajas que asegure la entrega de beneficios | Solicitudes aprobadas a afiliados no habilitados | 0 |
| OBJ-05 | Información oportuna al afiliado | Pagos notificados por correo | 100% |
| OBJ-06 | Cumplimiento del tope de descuento | Descuentos voluntarios sobre 15% del total haber | 0 (desde fase 2) |
| OBJ-07 | Sistema integrado a nivel nacional | Coordinaciones regionales con consulta de su región | 100% |

### 3.3 Interesados

| Interesado | Interés |
| --- | --- |
| Jefatura principal de Bienestar | Gestión, aprobaciones y reportes |
| Jefatura de beneficios | Reglas de beneficios y SLA |
| Jefatura de finanzas | Pagos, descuentos y conciliación |
| Consejo Administrativo / directorio de Bienestar | Tasa de interés, montos máximos y alcance líquido (PA-13) |
| Afiliados activos, pasivos y jubilados | Solicitudes, pagos, saldos y certificados |
| Coordinaciones regionales | Consulta de su región y sala cuna |
| UNR y remuneraciones de cada institución | Descuentos por planilla |
| SUSESO y Contraloría | Cumplimiento normativo y contable |
| Equipo de desarrollo y DevOps | Construcción y operación |

### 3.4 Usuarios

El equipo usuario de Bienestar tiene 12 personas: jefatura principal, jefa de beneficios, 5 de registro y validación, jefe de finanzas, 2 colaboradores y 2 de apoyo.

### 3.5 Instituciones aportantes

Subsecretaría de Educación, Subsecretaría de Educación Parvularia, Subsecretaría de Educación Superior, Ministerio de la Cultura y Dirección de Educación Pública.

### 3.6 Normativa

SUSESO, Ley de Compras, dictámenes de Contraloría, protección a la maternidad y reglamento de Bienestar. \[SUGERIDO\] Ley 19.628 y Ley 21.719 de datos personales; esta última rige desde el 15-10-2027, antes del piloto.

## 4. Roles, perfiles y permisos

Los permisos se configuran en el sistema: cada perfil recibe Crear (C), Consultar (R), Modificar (U) y Eliminar (D) por módulo; las aprobaciones se indican en 4.2. Los perfiles internos del MVP, definidos el 14-12-2026 a partir de PA-03 y PA-32, son Administrador, Jefatura de Bienestar, Beneficios, Finanzas y Jefe de Finanzas.

| Perfil | Origen | Propósito |
| --- | --- | --- |
| Administrador | Confirmado | Usuarios, perfiles, catálogos y parámetros |
| Jefatura de Bienestar | 14-12-2026 (antes Supervisor; PA-03, PA-32) | Valida el proceso: aprueba la afiliación, aprueba, genera y anula beneficios, firma las resoluciones y da una de las dos aprobaciones de cada pago |
| Beneficios | 14-12-2026 (antes Registro y validación; PA-03, PA-32) | Las tres personas que ingresan información y el apoyo que cubre ausencias, corrige, busca, consulta y llama al afiliado: registra afiliados y cargas, y crea, modifica y aprueba solicitudes |
| Finanzas | 14-12-2026 (antes Contador; PA-32) | Genera los pagos, actualiza las cuentas de transferencia, aportes, descuentos y conciliación; no elimina registros (RN-057) |
| Jefe de Finanzas | 14-12-2026 (PA-32, RN-046) | Aprueba las cuentas bancarias, da la otra aprobación de cada pago y envía al banco el listado de transferencias |
| Coordinación regional | Insumos | Consulta de su región y gestión de sala cuna regional |
| Afiliado | Insumos (fase 2, PA-02) | Sus datos, solicitudes y certificados |

### 4.1 Matriz de permisos inicial

Valores por defecto, editables por el Administrador. Un guion indica sin acceso. Las columnas de Jefatura de Bienestar, Beneficios y Finanzas conservan los permisos sugeridos de los perfiles que reemplazan, con los cambios del 12-12-2026 y del 14-12-2026.

| Módulo | Administrador | Jefatura de Bienestar | Beneficios | Finanzas | Jefe de Finanzas | Coordinación regional | Afiliado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| ACC | CRUD | R | - | - | - | - | - |
| CAT | CRUD | R | R | R | - | R | - |
| CSJ | R | CRU | CR | R | - | - | - |
| AFI | CRUD | CRU | CRU | R; U solo cuenta de transferencia | R | R (región) | R (propio) |
| CAR | CRUD | CRU | CRU | R | - | R (región) | R (propias) |
| BEN | R | CRUD | CRU | R | - | R (región) | CR (propias) |
| PAG | R | R | R | CRU | R | - | R (propios) |
| DES | R | R | R | CRU | - | - | R (propios) |
| PRE | R | CRU | CR | RU | - | - | CR (propios) |
| SEG | R | R | R | CRU | - | - | - |
| CON | CRUD | CRU | CR | RU | - | R (región) | CR (propios) |
| CNB | - | R | - | CRU | - | - | - |
| SCJ | R | CRU | CR | RU | - | CRU (región) | CR (propias) |
| CER | CRUD | CR | CR | R | - | - | CR (propios) |
| REP | R | R | R | R | - | R (región) | - |

### 4.2 Reglas de acceso

- Un usuario puede ser a la vez afiliado y usuario interno, y tener además perfil de sala cuna. Si tiene varios perfiles, se suman sus permisos.
- El acceso exige usuario y contraseña propios del sistema (MVP), estar autorizado en el sistema y haber sido aprobado por Bienestar.
- Aprobaciones (14-12-2026):
  - La Jefatura de Bienestar aprueba la afiliación (RN-050), aprueba, genera y anula beneficios (PA-32) y firma las resoluciones con FirmaGob (PA-05).
  - Beneficios aprueba solicitudes; por el momento puede aprobar las que creó (excepción temporal a RN-033).
  - Cada pago requiere dos aprobaciones, de la Jefatura de Bienestar y del Jefe de Finanzas, que son personas distintas de quien generó la nómina; después el Jefe de Finanzas la envía al banco (RN-054).
  - El Jefe de Finanzas aprueba las cuentas bancarias (RN-046).
  - La Jefatura de Bienestar aprueba el ingreso de los usuarios nuevos que crea el Administrador (RN-001, D-P4-2).
  - La Jefatura de Bienestar aprueba las cargas (RN-012, RF-CAR-002).
- \[SUGERIDO\] El perfil Jefe de Finanzas solo agrega sus aprobaciones; para operar pagos, aportes y conciliación se le asigna también el perfil Finanzas.
- Exportan (RN-030) las jefaturas: la Jefatura de Bienestar en los módulos que ve y el Jefe de Finanzas en afiliados y pagos (D-P4-5).
- Nadie aprueba una solicitud en la que tenga interés, y Finanzas no elimina registros (RN-057).
- Fuera de la excepción temporal, quien registra no aprueba ni autoriza el pago de lo registrado (RN-033).

## 5. Procesos de negocio

Los procesos siguen los diagramas del 22-07-2022, ajustados con las respuestas del 10-12-2026.

### 5.1 PR-01 Ingreso al sistema

En el MVP los usuarios se autentican con usuario y contraseña propios del sistema, con reCAPTCHA v3 (CLAUDE.md). LDAP y ClaveÚnica quedan para una evolución posterior.

```mermaid
flowchart TD
  A[Usuario] --> B[Ingresar usuario y contraseña]
  B --> C{Credenciales válidas y cuenta sin bloqueo}
  C -->|No| F
  C -->|Sí| E{Autorizado y aprobado}
  E -->|No| F[Denegar y registrar intento]
  E -->|Sí| G{Contraseña temporal}
  G -->|Sí| H[Cambiar contraseña]
  G -->|No| I[Mostrar módulos según perfil]
  H --> I
```

### 5.2 PR-02 Incorporación y desafiliación

La incorporación se pide con el formulario de afiliación, la aprueba la jefa de Bienestar y la registra el perfil Beneficios (RN-049 y RN-050, 12-12-2026). El Consejo resuelve la renuncia, pedida por escrito; toda baja exige motivo.

```mermaid
flowchart TD
  A[Formulario de afiliación] --> B{Contrata, planta o jubilado que fue funcionario del Ministerio}
  B -->|No| C[Rechazar]
  B -->|Sí| D[Aprobación de la jefa de Bienestar]
  D --> E{Aprobada}
  E -->|No| C
  E -->|Sí| F[Beneficios registra al afiliado vigente e inicia el descuento]
  F --> G{Motivo de la baja}
  G -->|Renuncia| I[Solicitud escrita]
  I --> J[Sesión y resolución del Consejo]
  J --> K{Aceptada}
  K -->|No| F
  K -->|Sí| L[Registrar baja con fecha]
  G -->|Otro motivo| L
  L --> H[No habilitado para beneficios]
```

### 5.3 PR-03 Solicitud y pago de beneficios

La solicitud se valida, se calcula, se aprueba y se paga mediante una nómina al banco. Desde el 12-12-2026, Finanzas genera la nómina con doble aprobación y el jefe de Finanzas la envía al banco (RN-043 y RN-054).

```mermaid
flowchart TD
  A[Recepcionada] --> B[En revisión]
  B --> C{Antecedentes correctos}
  C -->|No| D[Rechazada y notificada]
  C -->|Sí| E[Cálculo del beneficio]
  E --> F[Aprobada]
  F --> G[Finanzas genera la nómina con doble aprobación]
  G --> H[Jefe de Finanzas la envía al banco: Enviado al banco]
  H --> I{Pago correcto según el archivo del banco}
  I -->|No| J[Rechazado por el banco: corregir cuenta]
  J --> G
  I -->|Sí| K[Pagada y notificada]
```

### 5.4 PR-04 Préstamos (fase 2)

```mermaid
flowchart TD
  A[Solicitud con dos avales y plazo] --> B{Cumple reglas}
  B -->|No| C[Rechazado]
  B -->|Sí| D[Tabla de amortización]
  D --> E[Aprobación y firma]
  E --> F[Pago]
  F --> G[Descuento mensual por planilla]
  G --> H{Saldo cero}
  H -->|No| G
  H -->|Sí| I[Liberar avales]
```

### 5.5 PR-05 Convenios y descuentos (fases 2 y 3)

```mermaid
flowchart TD
  A[Solicitud de uso de convenio] --> B{Cumple tope 15%}
  B -->|No| C[Rechazar y notificar]
  B -->|Sí| D[Aprobar y entregar convenio]
  D --> E[Factura de la empresa]
  E --> F[Desglose por afiliado]
  F --> G[Planilla de descuentos a UNR]
  G --> H[Carga de descuentos realizados]
  H --> I{Cuadra con lo solicitado}
  I -->|No| J[Alerta de diferencia]
  I -->|Sí| K[Registrar en cuenta del afiliado]
```

### 5.6 PR-06 Sala cuna y jardín (fase 4)

```mermaid
flowchart TD
  A[Notificar período de postulación] --> B[Postulación con antecedentes]
  B --> C{Antecedentes completos y correctos}
  C -->|No| D[Observar o rechazar]
  C -->|Sí| E[Selección: convenio o libre elección]
  E --> F[Asignar beneficio y notificar]
  F --> G[Contrato con prestador]
  G --> H[Pago central o regional]
```

### 5.7 PR-07 Conciliación bancaria (fase 3)

```mermaid
flowchart TD
  A[Saldo del mes anterior] --> B[Cargar cartola]
  B --> C[Cargar libro mayor]
  C --> D[Pareo automático]
  D --> E[Pareo manual 1 a N, N a 1, N a N]
  E --> F[Reporte de conciliados, pendientes y cheques no cobrados]
```

## 6. Requerimientos funcionales

Prioridad MoSCoW: **M** debe estar en el MVP; **S** debe entregarse en una fase posterior; **C** deseable; **W** no se hará en este proyecto. Todos los requerimientos que listan o buscan datos incluyen además las reglas generales RN-030 y RN-031.

### 6.1 Reglas de negocio

| ID | Regla | Origen |
| --- | --- | --- |
| RN-001 | El ingreso exige autenticación con usuario y contraseña propios (MVP), autorización en el sistema y aprobación de Bienestar | R1, R7 |
| RN-002 | Una persona a honorarios no puede ser afiliada | R7 |
| RN-003 | Solo un afiliado vigente y habilitado puede recibir beneficios | R1, R2 |
| RN-004 | Beneficios médicos y de catástrofe: desde el mes siguiente a la afiliación. Los demás: tras 6 meses | R1 |
| RN-005 | La cuota social impaga deja al afiliado No habilitado | R1 |
| RN-006 | La carga que recibe el beneficio debe estar vigente en la fecha del gasto \[SUPUESTO\] el insumo no fija la fecha de referencia | R1 |
| RN-007 | Toda desafiliación exige motivo y fecha | R2 |
| RN-008 | Reglas, porcentajes y topes se configuran por año y no se modifican los ya aplicados | R7 |
| RN-009 | Una boleta no puede estar en dos solicitudes: la misma boleta repetida es un beneficio duplicado y se bloquea (12-12-2026; reemplaza a «no se bloquea por beneficio duplicado mientras no exista criterio») | R7; respuesta del 12-12-2026 (PA-10) |
| RN-010 | Monto a reembolsar = mínimo entre (copago × porcentaje), tope de reembolso (tope del beneficio × bonos) y, si el beneficio tiene tope anual, el saldo anual del afiliado \[SUPUESTO\] deducido de las maquetas y de los DBF; el saldo anual solo se comprobó en ATODO (PA-09) | R4 |
| RN-011 | Los beneficios se entregan dentro de un proceso anual abierto | R1 |
| RN-012 | La carga requiere aprobación de Bienestar antes de usarse | R1 |
| RN-013 | Aviso de vencimiento de carga un mes antes y luego semanal | R1 |
| RN-014 | Los descuentos voluntarios no superan el 15% del total haber | R1, R7 |
| RN-015 | Un préstamo exige más de 6 meses de afiliación | R1 |
| RN-016 | Un préstamo exige cuota social al día al mes N-1 | R1 |
| RN-017 | Un segundo préstamo exige haber pagado al menos 50% del primero | R1, R2 |
| RN-018 | El préstamo exige dos avales con alcance líquido | R7 |
| RN-019 | El aval se libera cuando el préstamo está pagado | R1 |
| RN-020 | Los préstamos no superan el monto máximo anual del Consejo | R1 |
| RN-021 | Plazos de 6, 12, 18 o 24 meses | R7 |
| RN-022 | Tasa anual definida por el directorio de Bienestar y alcance líquido por el Consejo (PA-13) | R7 |
| RN-023 | La inclusión en el seguro procede al mes siguiente de la afiliación, una vez reflejado el descuento | R1 |
| RN-024 | Un pareo N a N solo se acepta con neto cero | R1 |
| RN-025 | Sala cuna cubre 100% hasta el arancel tope; límite de edad 24 meses | R1, R7 |
| RN-026 | Jardín: porcentaje del arancel según ingreso per cápita (cálculo abierto, PA-14). Choque abierto (12-12-2026): PA-14 dejó el aporte como un monto del documento del directorio de Bienestar; falta decidir si reemplaza este cálculo (fase 4) | R1 |
| RN-027 | Un niño es postulado por una sola persona: madre, padre o quien tenga el cuidado personal | R1 |
| RN-028 | Las coordinaciones regionales solo ven datos de su región y no pagan | R1 |
| RN-029 | Una postulación incompleta no se puede enviar | R1 |
| RN-030 | Toda búsqueda y reporte se exporta a Excel y CSV | R1 |
| RN-031 | Todo reporte filtra por sus campos y categoría; los temporales, por año o rango de fechas | R1 |
| RN-032 | \[SUGERIDO\] Ningún registro de negocio se elimina físicamente | Auditoría |
| RN-033 | \[SUGERIDO\] Quien registra no aprueba ni autoriza el pago de lo registrado. Excepción temporal (12-12-2026): por el momento, la misma persona del perfil Beneficios puede crear y aprobar una solicitud | Control interno; respuesta del 12-12-2026 |
| RN-034 | La renuncia es voluntaria, se pide por escrito y el Consejo la resuelve en su sesión siguiente | DS 28 (AUD-03) |
| RN-035 | Quien se desafilia no tiene derecho a la devolución de sus aportes | DS 28 (AUD-03) |
| RN-036 | El Consejo sesiona con mayoría absoluta de sus integrantes; el acta se firma y se aprueba en la sesión siguiente | DS 28 (AUD-04) |
| RN-037 | \[SUGERIDO\] Toda regla de beneficio, parámetro o resolución del Consejo que se registre desde el inicio de uso referencia el acuerdo que la aprueba; los datos migrados pueden no tenerlo | AUD-04 |
| RN-038 | \[SUPUESTO\] En el comprobante de egreso el total del debe es igual al total del haber, como en el ejemplo entregado | Comprobante de egreso (imagen) |
| RN-039 | Al tercer intento fallido de clave la cuenta se bloquea 15 minutos, con desbloqueo automático o anticipado por el Administrador; el contador se reinicia al ingresar correctamente | CLAUDE.md |
| RN-040 | Una cuenta bancaria sin aprobar no entra en una nómina de pago | AUD-19, aprobado el 10-12-2026 |
| RN-041 | Cada mes remuneraciones entrega un archivo con lo ya descontado del sueldo, que deja el cargo de cuota social pagado, y otro con quienes no se pudo descontar, que deja el cargo pendiente. El monto es variable y lo calcula remuneraciones | Respuesta del 10-12-2026 |
| RN-042 | Un cargo de cuota social se regulariza con pagos manuales registrados en el sistema | Respuesta del 10-12-2026 |
| RN-043 | Finanzas genera siempre el pago y el jefe de Finanzas envía al banco el listado de transferencias (12-12-2026; reemplaza a «el área de Beneficios genera el pago») | Respuesta del 10-12-2026; respuesta del 12-12-2026 (PA-32) |
| RN-044 | El aviso al afiliado se envía cuando el banco deposita, según la cartola cargada | Respuesta del 10-12-2026 |
| RN-045 | Los jubilados y pasivos pagan la cuota social con pago manual o por transferencia electrónica | Respuesta del 10-12-2026 |
| RN-046 | Las cuentas bancarias las aprueba el jefe de finanzas | Respuesta del 10-12-2026 |
| RN-047 | La contraseña tiene al menos 12 caracteres; el Administrador entrega una temporal que se cambia en el primer ingreso; no caduca periódicamente y se recupera con una nueva temporal | Aprobado el 10-12-2026 |
| RN-048 | Cada pago se identifica en la cartola del banco por el RUT y el tipo de movimiento | Respuesta del 10-12-2026 |
| RN-049 | Puede afiliarse un funcionario a contrata o de planta, o un jubilado que fue funcionario del Ministerio, haya estado afiliado a Bienestar antes de jubilar o no. El registro del jubilado lleva una marca cuando no estuvo afiliado antes de jubilar. Pasivo y Jubilado son la misma situación laboral | Respuesta del 12-12-2026 |
| RN-050 | Todo afiliado completa el formulario de afiliación; la jefa de Bienestar aprueba la afiliación y, con esa aprobación, el perfil Beneficios la registra. El Consejo ya no resuelve la incorporación \[VALIDAR\] con Jurídica, porque AUD-03 lo basaba en el DS 28 | Respuesta del 12-12-2026 |
| RN-051 | Un afiliado puede pedir N beneficios en el año, y el total no puede superar su tope anual | Respuesta del 12-12-2026 (PA-10) |
| RN-052 | Un ex afiliado no puede pedir beneficios, y el beneficio se pide hasta el 31 de diciembre de cada año | Respuesta del 12-12-2026 (D.8-2) |
| RN-053 | La cuota social se descuenta toda o nada, en pesos; si se acumulan varias, se pagan todas juntas; mientras esté impaga, el afiliado no recibe beneficios nuevos. El aporte institucional y el del afiliado se separan solo en la cuenta contable | Respuesta del 12-12-2026 (PA-31) |
| RN-054 | Los pagos requieren doble aprobación, de la Jefatura de Bienestar y del Jefe de Finanzas (14-12-2026). El listado de transferencias lleva al menos RUT del afiliado, cuenta, tipo de cuenta y monto | Respuesta del 12-12-2026 (PA-32) |
| RN-055 | La cuenta de transferencia está en el perfil del afiliado; en el MVP se cargan todas de una vez y Finanzas puede actualizarlas. Todo cambio se avisa al afiliado y, si lo hizo el propio afiliado, también a Finanzas | Respuesta del 12-12-2026 (PA-32) |
| RN-056 | Los plazos de atención son variables y se configuran en los parámetros que define el Consejo | Respuesta del 12-12-2026 (PA-15) |
| RN-057 | Nadie aprueba una solicitud en la que tenga interés, y el perfil Finanzas (antes Contador) no elimina registros | Respuesta del 12-12-2026 (D.8-4) |

### 6.2 ACC: accesos, usuarios y perfiles

#### RF-ACC-001 Autenticar usuario

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Usuario interno |
| Descripción | El sistema debe autenticar con usuario y contraseña propios, guardando la contraseña solo como hash, y verificar reCAPTCHA v3 |
| Precondiciones | Usuario registrado, activo y aprobado, con contraseña definida (RN-047) |
| Flujo principal | 1. Ingresar usuario y contraseña. 2. Verificar reCAPTCHA y credenciales. 3. Verificar autorización. 4. Mostrar menú según perfil |
| Alternativos y errores | Credenciales inválidas; tercer fallo: bloqueo; puntaje de reCAPTCHA bajo: rechazo y reintento; si Google no responde, se permite el ingreso y se genera una alerta; usuario sin autorización |
| Reglas | RN-001, RN-039, RN-047 |
| Validaciones y mensajes | \[SUGERIDO\] Ante un ingreso fallido: "No fue posible ingresar", sin revelar si el usuario existe (CLAUDE.md) |
| Aceptación | Dado un usuario autorizado, cuando ingresa con su contraseña correcta, entonces ve solo los módulos de su perfil |

#### RF-ACC-002 Validar segundo factor

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Usuario de Bienestar \[SUPUESTO\] perfiles internos (PA-06). Posterior al MVP: no se implementa en la primera entrega |
| Descripción | El sistema debe exigir un código de un solo uso por correo o celular |
| Precondiciones | RF-ACC-001 correcto; medio de contacto registrado |
| Flujo principal | 1. Enviar código. 2. Ingresar código. 3. Abrir sesión |
| Alternativos y errores | Código vencido o erróneo; límite de intentos; reenvío |
| Reglas | RN-001 |
| Validaciones y mensajes | \[SUGERIDO\] "Código incorrecto o vencido"; "Superó el número de intentos" |
| Aceptación | Dado un código vencido, cuando se ingresa, entonces no se abre sesión y se registra el intento |

#### RF-ACC-003 Administrar usuarios

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Administrador |
| Descripción | El sistema debe permitir crear, modificar, desactivar, listar y exportar usuarios |
| Precondiciones | La persona se identifica por RUT y recibe un nombre de usuario único |
| Flujo principal | 1. Buscar persona. 2. Registrar usuario. 3. Asignar perfiles y región. 4. Entregar contraseña temporal. 5. Aprobar ingreso |
| Alternativos y errores | Usuario ya registrado; nombre de usuario repetido; eliminar equivale a desactivar |
| Reglas | RN-001, RN-032, RN-047 |
| Validaciones y mensajes | RUT válido y único. \[SUGERIDO\] "El usuario ya está registrado" |
| Aceptación | Dado un usuario desactivado, cuando intenta ingresar, entonces se le deniega el acceso |

#### RF-ACC-004 Administrar perfiles y permisos

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Administrador |
| Descripción | El sistema debe permitir crear perfiles y asignar CRUD por cada módulo |
| Precondiciones | Permiso sobre el módulo ACC |
| Flujo principal | 1. Crear o elegir perfil. 2. Marcar permisos por módulo. 3. Guardar. 4. Asignar a usuarios |
| Alternativos y errores | Nombre repetido; intento de quitar el último administrador |
| Reglas | RN-032, RN-033 |
| Validaciones y mensajes | \[SUGERIDO\] "Debe existir al menos un usuario Administrador activo" |
| Aceptación | Dado un perfil sin permiso de eliminar en AFI, cuando intenta eliminar, entonces la interfaz no lo ofrece y la API responde 403 |

#### RF-ACC-005 Registrar auditoría

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M \[SUGERIDO\] / Sistema |
| Descripción | El sistema debe registrar quién, cuándo y qué cambió en datos de negocio, permisos y accesos |
| Precondiciones | Sesión activa o intento de acceso |
| Flujo principal | 1. Ocurre la operación. 2. Se guarda el evento con valores anterior y nuevo |
| Alternativos y errores | Si la auditoría no se puede guardar, la operación se revierte |
| Reglas | RN-032 |
| Validaciones y mensajes | Los eventos no se editan desde la aplicación |
| Aceptación | Dado un cambio de tope, cuando se consulta la auditoría, entonces aparecen usuario, fecha y ambos valores |

#### RF-ACC-006 Cambiar contraseña temporal

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Usuario interno |
| Descripción | El sistema debe exigir el cambio de la contraseña temporal antes de permitir cualquier otra operación |
| Precondiciones | Ingreso correcto con contraseña temporal |
| Flujo principal | 1. Ingresar. 2. Registrar la nueva contraseña. 3. Mostrar menú según perfil |
| Alternativos y errores | Contraseña nueva de menos de 12 caracteres; \[SUGERIDO\] igual a la temporal |
| Reglas | RN-047 |
| Validaciones y mensajes | \[SUGERIDO\] "La contraseña debe tener al menos 12 caracteres" |
| Aceptación | Dado un usuario con contraseña temporal, cuando ingresa, entonces no accede a ningún módulo hasta cambiarla |

### 6.3 CAT: catálogos y parámetros

#### RF-CAT-001 Mantener catálogos territoriales y previsionales

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Administrador |
| Descripción | El sistema debe mantener regiones, provincias, comunas, instituciones, códigos de unidad, programas presupuestarios (centros de costo), AFP o IPS, Fonasa o Isapre y parentescos |
| Precondiciones | Permiso sobre CAT |
| Flujo principal | 1. Elegir catálogo. 2. Crear, modificar o desactivar. 3. Guardar |
| Alternativos y errores | Código repetido; desactivar un valor en uso lo conserva en el historial |
| Reglas | RN-032 |
| Validaciones y mensajes | Código y nombre obligatorios. \[SUGERIDO\] "El código ya existe" |
| Aceptación | Dada una Isapre desactivada, cuando se registra un afiliado, entonces no se ofrece, pero se ve en registros anteriores |

#### RF-CAT-002 Mantener nemónicos, beneficios y códigos contables

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Administrador |
| Descripción | El sistema debe mantener nemónicos, los beneficios y subsidios que agrupan y uno o más códigos contables por sistema de salud, distintos para Fonasa e Isapre |
| Precondiciones | Tabla de nemónicos disponible (PA-09) |
| Flujo principal | 1. Crear nemónico. 2. Asociar beneficios. 3. Asignar código contable Fonasa e Isapre |
| Alternativos y errores | Nemónico repetido; beneficio sin código contable queda no solicitable |
| Reglas | RN-008, RN-032 |
| Validaciones y mensajes | Nemónico único sin distinguir mayúsculas. \[SUGERIDO\] "Falta el código contable para Isapre" |
| Aceptación | Dado el nemónico CMEDI, cuando se consulta, entonces lista sus beneficios y códigos contables |

#### RF-CAT-003 Mantener prestaciones Fonasa

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Administrador |
| Descripción | El sistema debe mantener código, nombre, grupo, subgrupo y tope por bono de cada prestación, e importarlos desde archivo |
| Precondiciones | Archivo con formato acordado (PA-11) |
| Flujo principal | 1. Cargar archivo o editar. 2. Validar. 3. Previsualizar. 4. Confirmar |
| Alternativos y errores | Filas inválidas se informan y no se cargan |
| Reglas | RN-008 |
| Validaciones y mensajes | Código único por vigencia; montos no negativos |
| Aceptación | Dado un archivo con un código repetido, cuando se carga, entonces se informa la fila y no se duplica |

#### RF-CAT-004 Configurar reglas y topes anuales

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Administrador |
| Descripción | El sistema debe registrar porcentaje, monto máximo, año de validez y carencia por beneficio y sistema de salud, y al abrir un año debe iniciar nuevamente los folios de todos los procesos, sin alterar los de años anteriores |
| Precondiciones | Beneficio existente |
| Flujo principal | 1. Elegir año. 2. Definir reglas o copiar las del año anterior. 3. Enlazar el acuerdo del Consejo que las aprueba. 4. Abrir el proceso anual |
| Alternativos y errores | Vigencias superpuestas; modificar una regla usada crea una nueva versión |
| Reglas | RN-004, RN-008, RN-011, RN-037 |
| Validaciones y mensajes | Porcentaje entre 0 y 100. \[SUGERIDO\] "La vigencia se superpone con otra regla" |
| Aceptación | Dado un tope modificado hoy, cuando se consulta una solicitud anterior, entonces conserva el valor aplicado |

### 6.4 AFI: afiliados

#### RF-AFI-001 Registrar solicitud de incorporación

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Beneficios |
| Descripción | El sistema debe registrar la solicitud de incorporación y su resolución |
| Precondiciones | Persona no afiliada vigente |
| Flujo principal | 1. Ingresar los antecedentes del formulario de afiliación. 2. Registrar fecha de recepción. 3. Registrar la aprobación o el rechazo de la jefa de Bienestar (12-12-2026; antes, el acuerdo del Consejo). 4. Si se aprueba, el perfil Beneficios crea la afiliación y la fecha del primer descuento |
| Alternativos y errores | Rechazo; calidad jurídica honorario; ya es afiliado; jubilado que no fue funcionario del Ministerio |
| Reglas | RN-002, RN-033, RN-037, RN-049, RN-050 |
| Validaciones y mensajes | RUT con dígito verificador. \[SUGERIDO\] "Las personas a honorarios no pueden afiliarse" |
| Aceptación | Dada una persona a honorarios, cuando se intenta incorporar, entonces se rechaza |

#### RF-AFI-002 Mantener antecedentes del afiliado

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Beneficios, Jefatura de Bienestar |
| Descripción | El sistema debe permitir crear y modificar datos personales, laborales, previsionales, de salud, contacto, direcciones, correos y cuenta bancaria |
| Precondiciones | Afiliación creada |
| Flujo principal | 1. Buscar por RUT o nombre. 2. Editar. 3. Guardar |
| Alternativos y errores | RUT duplicado; datos incompletos; eliminación lógica |
| Reglas | RN-032 |
| Validaciones y mensajes | Obligatorios: RUT, nombres, apellido paterno, fecha de nacimiento, sexo, institución, calidad jurídica \[SUGERIDO\]. "Ya existe una persona con ese RUT" |
| Aceptación | Dado un cambio de unidad, cuando se guarda, entonces la ficha muestra la nueva y la auditoría la anterior |

#### RF-AFI-003 Gestionar estados y habilitación

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Jefatura de Bienestar, Sistema |
| Descripción | El sistema debe mantener por separado estado de afiliación, situación laboral, morosidad y habilitación |
| Precondiciones | Afiliado existente |
| Flujo principal | 1. Cambia una condición. 2. El sistema recalcula la habilitación. 3. Guarda el historial |
| Alternativos y errores | Habilitación manual excepcional con motivo \[SUGERIDO\] |
| Reglas | RN-003, RN-005 |
| Validaciones y mensajes | \[SUGERIDO\] "Afiliado no habilitado: cuota social impaga" |
| Aceptación | Dado un afiliado marcado moroso, cuando se registra una solicitud, entonces se bloquea indicando la causa |

#### RF-AFI-004 Registrar desafiliación

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Beneficios (solicitud), Jefatura de Bienestar (resolución y baja) |
| Descripción | El sistema debe registrar la solicitud de desafiliación, la sesión del Consejo, su resolución y la baja con fecha y motivo: no pago de aporte, renuncia, desvinculación, fallecimiento, permiso sin goce de sueldo u otro |
| Precondiciones | Afiliación vigente |
| Flujo principal | Renuncia: 1. Registrar la solicitud escrita, su fecha y respaldo. 2. Enlazar el acuerdo de la sesión del Consejo. 3. Registrar la resolución. 4. Si se acepta, indicar la fecha de baja y confirmar. Otros motivos \[SUPUESTO\] no requieren solicitud: elegir motivo, indicar fecha y confirmar |
| Alternativos y errores | Solicitud pendiente de sesión: el afiliado sigue vigente; resolución de rechazo; motivo "otro" sin detalle; préstamos con saldo generan alerta |
| Reglas | RN-007, RN-032, RN-034, RN-035, RN-037 |
| Validaciones y mensajes | \[SUGERIDO\] "Debe detallar el motivo"; "La renuncia requiere la resolución del Consejo" |
| Aceptación | Dada una renuncia sin resolución del Consejo, cuando se intenta dar de baja, entonces se rechaza. Dada una baja confirmada, cuando se consulta, entonces conserva su historial |

#### RF-AFI-005 Consultar y exportar afiliados

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Perfiles internos, Coordinación regional |
| Descripción | El sistema debe buscar y exportar afiliados y mostrar una ficha resumen con cargas, beneficios y aportes |
| Precondiciones | Permiso de consulta |
| Flujo principal | 1. Filtrar. 2. Ver grilla. 3. Abrir ficha o exportar |
| Alternativos y errores | Sin resultados |
| Reglas | RN-028, RN-030 |
| Validaciones y mensajes | \[SUGERIDO\] "No hay resultados para los filtros" |
| Aceptación | Dado un coordinador regional, cuando busca, entonces solo ve afiliados de su región |

#### RF-AFI-006 Aprobar cuenta bancaria

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Jefe de Finanzas |
| Descripción | El sistema debe permitir que el jefe de finanzas apruebe cada cuenta bancaria antes de que se use en un pago, y registrar quién la aprobó y cuándo |
| Precondiciones | Cuenta registrada sin aprobar |
| Flujo principal | 1. Revisar la cuenta. 2. Aprobar |
| Alternativos y errores | \[SUGERIDO\] Rechazar con motivo; una cuenta modificada vuelve a quedar sin aprobar |
| Reglas | RN-040, RN-046 |
| Validaciones y mensajes | \[SUGERIDO\] "La cuenta bancaria está pendiente de aprobación" |
| Aceptación | Dada una cuenta sin aprobar, cuando se genera una nómina, entonces no se incluye; después de aprobada por el jefe de finanzas, se incluye |

### 6.5 CAR: cargas

#### RF-CAR-001 Registrar y modificar carga

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Beneficios |
| Descripción | El sistema debe registrar la carga con RUT, nombre, nacimiento, sexo, parentesco, número de resolución (REX), inicio, término, archivo y prórrogas |
| Precondiciones | Afiliado vigente |
| Flujo principal | 1. Elegir afiliado. 2. Ingresar datos. 3. Adjuntar respaldo. 4. Guardar como pendiente |
| Alternativos y errores | Sin RUT (recién nacido) \[SUPUESTO\] las maquetas muestran RUT vacíos; término sin fecha |
| Reglas | RN-012, RN-032 |
| Validaciones y mensajes | Término mayor o igual que inicio. \[SUGERIDO\] "La fecha de término es anterior al inicio" |
| Aceptación | Dada una carga recién ingresada, cuando se intenta usar en un beneficio, entonces no está disponible |

#### RF-CAR-002 Aprobar carga

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Jefatura de Bienestar |
| Descripción | El sistema debe permitir aprobar o rechazar una carga |
| Precondiciones | Carga pendiente con respaldo |
| Flujo principal | 1. Revisar. 2. Aprobar o rechazar con motivo |
| Alternativos y errores | Aprobador igual a quien registró |
| Reglas | RN-012, RN-033 |
| Validaciones y mensajes | \[SUGERIDO\] "No puede aprobar un registro propio" |
| Aceptación | Dada una carga aprobada y vigente, cuando se crea una solicitud, entonces aparece como beneficiaria |

#### RF-CAR-003 Avisar vencimiento de carga

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Sistema |
| Descripción | El sistema debe enviar correo un mes antes del vencimiento y luego semanalmente |
| Precondiciones | Carga con fecha de término y correo del afiliado |
| Flujo principal | 1. Proceso diario detecta vencimientos. 2. Envía. 3. Registra envío |
| Alternativos y errores | Sin correo: alerta a Bienestar; los avisos cesan al prorrogar o al vencer \[SUPUESTO\] |
| Reglas | RN-013 |
| Validaciones y mensajes | Asunto \[SUGERIDO\] "Vencimiento de carga familiar" |
| Aceptación | Dada una carga que vence en 30 días, cuando corre el proceso, entonces se envía un solo aviso ese día |

### 6.6 BEN: solicitud de beneficios y subsidios

#### RF-BEN-001 Registrar solicitud

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Beneficios |
| Descripción | El sistema debe registrar la solicitud con correlativo, fecha del afiliado, fecha de recepción, sistema de salud, forma de pago y una o más líneas |
| Precondiciones | Proceso anual abierto; afiliado vigente |
| Flujo principal | 1. Buscar afiliado. 2. Validar habilitación. 3. Agregar líneas: beneficiario, prestación o beneficio, bonos, copago. 4. Adjuntar respaldos. 5. Guardar como Recepcionado |
| Alternativos y errores | No habilitado; carga no vigente; carencia; beneficio sin regla vigente |
| Reglas | RN-003, RN-004, RN-006, RN-009, RN-011 |
| Validaciones y mensajes | Bonos y copago mayores que cero. \[SUGERIDO\] "La carga no está vigente"; "Aún no cumple el período de carencia" |
| Aceptación | Dado un afiliado de 2 meses de antigüedad, cuando pide un subsidio no médico, entonces se rechaza el ingreso por carencia |

#### RF-BEN-002 Calcular reembolso

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Sistema |
| Descripción | El sistema debe calcular cada línea y el total y guardar porcentaje, tope y código contable aplicados |
| Precondiciones | Regla y cobertura vigentes |
| Flujo principal | 1. Obtener regla del año. 2. Aplicar RN-010. 3. Descontar saldo anual disponible. 4. Totalizar |
| Alternativos y errores | Tope anual agotado: monto cero o parcial con aviso |
| Reglas | RN-008, RN-010 |
| Validaciones y mensajes | \[SUGERIDO\] "Se aplicó el tope: monto ajustado" |
| Aceptación | Dado copago 15.000, porcentaje 50, tope 5.000 y 1 bono, cuando se calcula, entonces el reembolso es 5.000 |

#### RF-BEN-003 Revisar, aprobar o rechazar

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Beneficios, Jefatura de Bienestar (RN-033, excepción temporal) |
| Descripción | El sistema debe cambiar el estado de la solicitud registrando fecha, responsable y motivo |
| Precondiciones | Solicitud Recepcionada o En revisión |
| Flujo principal | 1. Tomar solicitud (En revisión). 2. Verificar antecedentes. 3. Aprobar. 4. Quedar disponible para pago |
| Alternativos y errores | Rechazo total o por línea con motivo y notificación |
| Reglas | RN-033 |
| Validaciones y mensajes | \[SUGERIDO\] "Debe indicar el motivo del rechazo" |
| Aceptación | Dada una solicitud rechazada, cuando se confirma, entonces el afiliado recibe correo con el motivo |

#### RF-BEN-004 Anular solicitud

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Jefatura de Bienestar |
| Descripción | El sistema debe anular una solicitud no pagada conservando sus datos |
| Precondiciones | Estado distinto de Pagado |
| Flujo principal | 1. Anular. 2. Indicar motivo. 3. Liberar saldo reservado |
| Alternativos y errores | Solicitud en una nómina enviada no se puede anular |
| Reglas | RN-032 |
| Validaciones y mensajes | \[SUGERIDO\] "La solicitud está en una nómina enviada" |
| Aceptación | Dada una solicitud anulada, cuando se consulta el saldo, entonces no consume tope |

#### RF-BEN-005 Consultar beneficios y saldos

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Perfiles internos |
| Descripción | El sistema debe mostrar solicitudes ingresadas y pagadas, filtrando por afiliado, RUT, nombre, fechas y estado, y el saldo anual por ítem |
| Precondiciones | Permiso de consulta |
| Flujo principal | 1. Filtrar. 2. Ver grilla. 3. Ver detalle o exportar |
| Alternativos y errores | Sin resultados |
| Reglas | RN-028, RN-030, RN-031 |
| Validaciones y mensajes | Rango de fechas coherente |
| Aceptación | Dado un afiliado con pagos, cuando se consulta el año, entonces se ven usado, tope y saldo por ítem |

#### RF-BEN-006 Emitir comprobante y liquidación

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Beneficios |
| Descripción | El sistema debe emitir en PDF el comprobante de recepción y la liquidación de beneficios |
| Precondiciones | Solicitud registrada |
| Flujo principal | 1. Elegir documento. 2. Generar. 3. Descargar o imprimir |
| Alternativos y errores | Reimpresión marcada como copia \[SUGERIDO\] |
| Reglas | RN-031 |
| Validaciones y mensajes | La liquidación exige solicitud aprobada |
| Aceptación | Dada una solicitud registrada, cuando se emite el comprobante, entonces muestra correlativo, líneas y total |

### 6.7 PAG: pagos

#### RF-PAG-001 Generar nómina de pago

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Finanzas (genera); Jefatura de Bienestar y Jefe de Finanzas (aprueban, RN-054) |
| Descripción | El sistema debe agrupar solicitudes aprobadas en una nómina con egresos por depósito o cheque |
| Precondiciones | Solicitudes aprobadas sin pagar |
| Flujo principal | 1. Seleccionar. 2. Verificar cuentas. 3. Autorizar. 4. Numerar egresos |
| Alternativos y errores | Afiliado sin cuenta; solicitud ya incluida |
| Reglas | RN-033, RN-040, RN-043 |
| Validaciones y mensajes | \[SUGERIDO\] "Falta la cuenta bancaria del afiliado" |
| Aceptación | Dada una solicitud incluida en una nómina, cuando se crea otra, entonces no está disponible |

#### RF-PAG-002 Exportar archivo para el banco

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Finanzas (genera el archivo); Jefe de Finanzas (lo envía al banco, RN-043) |
| Descripción | El sistema debe generar el archivo de depósitos o cheques en el formato del banco |
| Precondiciones | Nómina autorizada; formato definido (PA-11) |
| Flujo principal | 1. Generar. 2. Descargar. 3. Marcar enviada |
| Alternativos y errores | Datos que no cumplen el formato impiden generar |
| Reglas | RN-032 |
| Validaciones y mensajes | El total del archivo coincide con la nómina |
| Aceptación | Dada una nómina de 10 egresos, cuando se exporta, entonces el archivo tiene 10 registros y la misma suma |

#### RF-PAG-003 Registrar resultado del pago

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Finanzas |
| Descripción | El sistema debe registrar, a partir de la cartola del banco cargada, los depósitos realizados y no realizados, con causa, y los cheques emitidos, y avisar al afiliado cuando el banco deposita |
| Precondiciones | Nómina enviada |
| Flujo principal | 1. Cargar la cartola. 2. Asociar movimientos con egresos por RUT y tipo de movimiento. 3. Marcar Pagado. 4. Avisar al afiliado |
| Alternativos y errores | Depósito rechazado: corregir cuenta y reincluir. \[SUGERIDO\] Si más de un egreso coincide con el mismo RUT y tipo de movimiento, el sistema no debe asociarlo en forma automática y Finanzas debe elegirlo |
| Reglas | RN-032, RN-043, RN-044, RN-048 |
| Validaciones y mensajes | Fecha de pago no anterior al egreso |
| Aceptación | Dado un depósito confirmado, cuando se registra, entonces la solicitud queda Pagada y se envía correo |

#### RF-PAG-004 Emitir comprobante de egreso

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Finanzas |
| Descripción | El sistema debe emitir en PDF el comprobante de egreso con el formato vigente, que por ahora se usa como comprobante de gasto o egreso |
| Precondiciones | Egreso numerado en una nómina |
| Flujo principal | 1. Seleccionar egreso. 2. Revisar las líneas contables. 3. Emitir PDF. 4. Firmar y recoger la recepción conforme |
| Contenido | Encabezado: logo, fecha y número de egreso. Beneficiario del pago: nombre, RUT, región, provincia, dependencia, rol Mineduc y observación. Líneas: cuenta, glosa, cheque, fecha, debe y haber. Total del comprobante. Responsables: preparado por, Jefe de Contabilidad y V°B° del Jefe del Servicio de Bienestar. Recibido conforme: nombre, firma, RUT y fecha |
| Alternativos y errores | Debe y haber distintos: no se emite |
| Reglas | RN-032, RN-038 |
| Validaciones y mensajes | "El comprobante no cuadra: el debe y el haber deben ser iguales" \[SUGERIDO\] |
| Aceptación | Dado un egreso con líneas cuadradas, cuando se emite, entonces el PDF muestra todos los campos del contenido y el mismo total en debe y haber |

#### RF-PAG-005 Reportar pagos por estado

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M / Beneficios y Finanzas |
| Descripción | El sistema debe generar un reporte de pagos que incluya todos los estados, con filtro por estado y período \[SUPUESTO\] "todos los estados" se refiere a los pagos |
| Precondiciones | Existen nóminas o egresos registrados |
| Flujo principal | 1. Elegir período y estado. 2. Ver. 3. Exportar |
| Alternativos y errores | Sin resultados |
| Reglas | RN-030 |
| Validaciones y mensajes | \[SUGERIDO\] "No hay pagos para el filtro elegido" |
| Aceptación | Dados egresos en distintos estados, cuando se genera el reporte sin filtro de estado, entonces aparecen todos con su estado |

### 6.8 DES: aportes y descuentos

#### RF-DES-001 Cargar aportes

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M \[SUPUESTO\] sin aportes no se puede aplicar RN-005 en el MVP / Finanzas |
| Descripción | El sistema debe cargar cada mes los archivos de remuneraciones de descontados y no descontados, generar los cargos de cuota social como pagados o pendientes según el archivo, y registrar los pagos manuales o por transferencia electrónica de jubilados y pasivos y los pagos manuales de regularización de cargos |
| Precondiciones | Formato definido (PA-11) |
| Flujo principal | 1. Elegir institución y período. 2. Cargar el archivo de descontados. 3. Cargar el de no descontados. 4. Validar. 5. Confirmar. 6. Actualizar morosidad |
| Alternativos y errores | RUT desconocido; archivo ya cargado |
| Reglas | RN-005, RN-041, RN-042, RN-045 |
| Validaciones y mensajes | \[SUGERIDO\] "El período ya fue cargado para esta institución" |
| Aceptación | Dado un afiliado incluido en el archivo de no descontados, cuando se confirma la carga, entonces su cargo queda pendiente y aparece en el reporte de no descontados |

#### RF-DES-002 Generar planilla de descuentos para UNR

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas |
| Descripción | El sistema debe generar en Excel, CSV o TXT la planilla con cuotas sociales, altas, bajas, préstamos, convenios y otros descuentos |
| Precondiciones | Período abierto |
| Flujo principal | 1. Calcular descuentos. 2. Revisar. 3. Exportar |
| Alternativos y errores | Descuentos que exceden el tope quedan observados |
| Reglas | RN-014, RN-030 |
| Validaciones y mensajes | \[SUGERIDO\] "El descuento supera el 15% del total haber" |
| Aceptación | Dado un afiliado sobre el tope, cuando se genera, entonces se informa antes de exportar |

#### RF-DES-003 Cuadrar descuentos realizados

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas |
| Descripción | El sistema debe cargar los descuentos realizados y compararlos con los solicitados por afiliado |
| Precondiciones | Planilla enviada |
| Flujo principal | 1. Cargar archivo. 2. Parear. 3. Imputar a la cuenta del afiliado |
| Alternativos y errores | Diferencias generan alerta |
| Reglas | RN-005 |
| Validaciones y mensajes | \[SUGERIDO\] "Descuento sin cuadrar" |
| Aceptación | Dado un descuento menor al solicitado, cuando se cuadra, entonces se genera una alerta con la diferencia |

#### RF-DES-004 Cargar liquidaciones de sueldo

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas |
| Descripción | El sistema debe cargar liquidaciones, masivas o una a una, para consultarlas y obtener el total haber |
| Precondiciones | Afiliado activo |
| Flujo principal | 1. Cargar. 2. Asociar por RUT y período. 3. Guardar haber |
| Alternativos y errores | RUT sin afiliado |
| Reglas | RN-014 |
| Validaciones y mensajes | Total haber mayor que cero |
| Aceptación | Dada una liquidación cargada, cuando se evalúa un descuento, entonces se usa el total haber más reciente |

### 6.9 PRE: préstamos

#### RF-PRE-001 Simular préstamo

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Beneficios, Afiliado |
| Descripción | El sistema debe simular cuota y tabla de amortización por monto y plazo |
| Precondiciones | Tasa anual vigente |
| Flujo principal | 1. Ingresar monto y plazo. 2. Calcular. 3. Mostrar tabla |
| Alternativos y errores | Sin tasa vigente |
| Reglas | RN-021, RN-022 |
| Validaciones y mensajes | Método de amortización pendiente (PA-13) |
| Aceptación | Dado un plazo de 9 meses, cuando se simula, entonces se rechaza |

#### RF-PRE-002 Registrar y evaluar solicitud

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Beneficios, Jefatura de Bienestar |
| Descripción | El sistema debe registrar monto, plazo, fecha y dos avales, y evaluar las reglas |
| Precondiciones | Afiliado vigente |
| Flujo principal | 1. Ingresar. 2. Evaluar afiliación, cuota, saldo previo, alcance líquido y tope anual. 3. Aceptar, rechazar o dejar pendiente |
| Alternativos y errores | Aval inválido o sin alcance líquido; tope anual agotado |
| Reglas | RN-015, RN-016, RN-017, RN-018, RN-020, RN-021 |
| Validaciones y mensajes | \[SUGERIDO\] "Debe haber pagado el 50% del préstamo vigente" |
| Aceptación | Dado un préstamo pagado en 40%, cuando se pide otro, entonces se rechaza |

#### RF-PRE-003 Otorgar, descontar y cerrar

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas |
| Descripción | El sistema debe pagar el préstamo, generar cuotas, imputar descuentos y liberar avales |
| Precondiciones | Préstamo aprobado |
| Flujo principal | 1. Pagar por PAG. 2. Incluir cuotas en planilla. 3. Imputar. 4. Cerrar con saldo cero |
| Alternativos y errores | Cuota no descontada; prepago \[SUGERIDO\] |
| Reglas | RN-019 |
| Validaciones y mensajes | El saldo no puede ser negativo |
| Aceptación | Dado el pago de la última cuota, cuando se imputa, entonces los avales quedan libres |

#### RF-PRE-004 Consultar saldos y certificado de deuda

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Perfiles internos, Afiliado |
| Descripción | El sistema debe mostrar capital, interés y saldo, individual o masivo, y emitir certificado de deuda vigente |
| Precondiciones | Préstamo otorgado |
| Flujo principal | 1. Consultar. 2. Exportar o certificar |
| Alternativos y errores | Sin deuda: certificado sin deuda \[SUGERIDO\] |
| Reglas | RN-030 |
| Validaciones y mensajes | Fecha de corte visible |
| Aceptación | Dado un préstamo con 3 cuotas pagadas, cuando se consulta, entonces el saldo refleja la tabla |

### 6.10 SEG: seguro complementario

#### RF-SEG-001 Administrar aseguradora y vigencia

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas |
| Descripción | El sistema debe registrar aseguradora, antecedentes, período de vigencia y prima |
| Precondiciones | Contrato vigente |
| Flujo principal | 1. Registrar. 2. Definir vigencia y prima |
| Alternativos y errores | Vigencias superpuestas |
| Reglas | RN-008 |
| Validaciones y mensajes | Término posterior al inicio |
| Aceptación | Dada una póliza vencida, cuando se generan primas, entonces no se usa |

#### RF-SEG-002 Gestionar primas

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas |
| Descripción | El sistema debe generar el archivo de descuento de primas, marcar mes pagado, registrar traspasos y reportar con y sin descuento \[SUPUESTO\] se mantiene en el sistema (PA-19) |
| Precondiciones | Afiliados incluidos |
| Flujo principal | 1. Generar archivo con mes de ingreso. 2. Cargar descuentos. 3. Marcar pago. 4. Cuadrar con afiliados vigentes |
| Alternativos y errores | Descuento sin pago o pago sin descuento |
| Reglas | RN-023 |
| Validaciones y mensajes | Las altas y bajas no se ejecutan desde el sistema |
| Aceptación | Dado un afiliado de este mes, cuando se genera el archivo, entonces no se incluye |

### 6.11 POR: portal del afiliado

#### RF-POR-001 Consultar información propia

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Afiliado |
| Descripción | El sistema debe mostrar datos personales, cargas vigentes y no vigentes, solicitudes, pagos (monto, fecha, banco, cuenta), saldos y alertas de beneficios detenidos |
| Precondiciones | Usuario autenticado (mecanismo del afiliado por definir antes de la fase 2) |
| Flujo principal | 1. Ingresar. 2. Elegir vista. 3. Filtrar por año, tipo y estado |
| Alternativos y errores | RUT autenticado sin afiliación |
| Reglas | RN-001, RN-030 |
| Validaciones y mensajes | \[SUGERIDO\] "No registra afiliación vigente" |
| Aceptación | Dado un afiliado, cuando consulta, entonces solo ve información asociada a su RUT |

#### RF-POR-002 Solicitar en línea

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Afiliado |
| Descripción | El sistema debe permitir solicitar beneficios, subsidios, préstamos y convenios con sus respaldos |
| Precondiciones | Habilitado |
| Flujo principal | 1. Elegir tipo. 2. Completar. 3. Adjuntar. 4. Enviar |
| Alternativos y errores | Cuota impaga; carencia; archivo no permitido |
| Reglas | RN-003, RN-004, RN-005 |
| Validaciones y mensajes | PDF o imagen; tamaño máximo \[SUGERIDO\] 10 MB |
| Aceptación | Dado un afiliado con cuota impaga, cuando intenta solicitar, entonces se muestra la alerta y no se envía |

### 6.12 CER: certificados y firma

#### RF-CER-001 Emitir certificados verificables

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Beneficios, Afiliado |
| Descripción | El sistema debe emitir certificados de afiliación y de deuda con código alfanumérico, QR y enlace de validación |
| Precondiciones | Datos vigentes |
| Flujo principal | 1. Solicitar. 2. Generar PDF. 3. Registrar código |
| Alternativos y errores | Código inexistente o anulado en la validación |
| Reglas | RN-032 |
| Validaciones y mensajes | \[SUGERIDO\] "Certificado no válido" |
| Aceptación | Dado un certificado emitido, cuando se abre el enlace, entonces confirma tipo, fecha y titular con datos mínimos |

#### RF-CER-002 Firmar con FirmaGob

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Firmante autorizado |
| Descripción | El sistema debe enviar documentos a FirmaGob y guardar la versión firmada con firma electrónica avanzada |
| Precondiciones | Documentos y firmantes definidos (PA-05) |
| Flujo principal | 1. Generar. 2. Enviar a firma. 3. Firmar. 4. Guardar firmado |
| Alternativos y errores | Servicio no disponible; firma rechazada |
| Reglas | RN-032 |
| Validaciones y mensajes | \[SUGERIDO\] "No se pudo firmar; reintente" |
| Aceptación | Dado un fallo del servicio, cuando se firma, entonces el documento queda pendiente sin perderse |

### 6.13 CON: convenios

#### RF-CON-001 Registrar convenios

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Jefatura de Bienestar |
| Descripción | El sistema debe mantener empresa, RUT, contacto, correo, teléfono, REX, tipo, estado y beneficios del convenio |
| Precondiciones | REX totalmente tramitada |
| Flujo principal | 1. Registrar empresa. 2. Registrar convenio. 3. Publicar |
| Alternativos y errores | Convenio vencido o deshabilitado |
| Reglas | RN-032 |
| Validaciones y mensajes | RUT de empresa válido |
| Aceptación | Dado un convenio vigente, cuando se lista, entonces muestra sus características |

#### RF-CON-002 Gestionar uso y descuento de convenio

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Jefatura de Bienestar, Finanzas |
| Descripción | El sistema debe registrar solicitudes de uso, aprobarlas, desglosar la factura por afiliado y generar el descuento |
| Precondiciones | Convenio vigente |
| Flujo principal | 1. Solicitar. 2. Validar tope. 3. Aprobar. 4. Registrar factura. 5. Desglosar. 6. Descontar |
| Alternativos y errores | Rechazo con notificación; desglose que no suma la factura |
| Reglas | RN-014 |
| Validaciones y mensajes | \[SUGERIDO\] "El desglose no coincide con la factura" |
| Aceptación | Dada una factura, cuando el desglose difiere del total, entonces no se genera descuento |

### 6.14 CNB: conciliación bancaria

#### RF-CNB-001 Cargar cartola y libro mayor

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas |
| Descripción | El sistema debe cargar cartola (TXT con separador o Excel con cabecera y totales) y libro mayor, partiendo del saldo anterior |
| Precondiciones | Período anterior registrado |
| Flujo principal | 1. Cargar. 2. Validar totales. 3. Generar registros |
| Alternativos y errores | Totales no cuadran; archivo repetido |
| Reglas | RN-032 |
| Validaciones y mensajes | \[SUGERIDO\] "El total del archivo no cuadra" |
| Aceptación | Dado un total erróneo, cuando se carga, entonces no se registra ningún movimiento |

#### RF-CNB-002 Parear movimientos

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas |
| Descripción | El sistema debe parear automáticamente valores coincidentes y permitir pareos manuales 1 a N, N a 1 y N a N |
| Precondiciones | Movimientos cargados |
| Flujo principal | 1. Ejecutar automático. 2. Seleccionar manual. 3. Confirmar |
| Alternativos y errores | Deshacer pareo |
| Reglas | RN-024 |
| Validaciones y mensajes | \[SUGERIDO\] "El neto debe ser cero" |
| Aceptación | Dada una selección con neto distinto de cero, cuando se confirma, entonces se rechaza |

#### RF-CNB-003 Reportar conciliación y cuentas contables

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas |
| Descripción | El sistema debe reportar conciliados, no conciliados, saldos y cheques no cobrados, y resúmenes por funcionario y código compatibles con SUSESO |
| Precondiciones | Pareo ejecutado; formato SUSESO (PA-11) |
| Flujo principal | 1. Elegir período. 2. Generar. 3. Exportar |
| Alternativos y errores | Período sin cierre |
| Reglas | RN-030, RN-031 |
| Validaciones y mensajes | Saldos cuadrados con banco |
| Aceptación | Dado un cheque girado sin cobro, cuando se reporta el mes, entonces aparece en la lista |

### 6.15 SCJ: sala cuna y jardín infantil

#### RF-SCJ-001 Registrar establecimientos y convenios

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Coordinación regional, Jefatura de Bienestar |
| Descripción | El sistema debe registrar establecimientos reconocidos (JUNJI), proveedor hábil, representante, REX con PDF, vigencia, cupos, región, comuna y habilitación |
| Precondiciones | REX tramitada |
| Flujo principal | 1. Registrar. 2. Adjuntar. 3. Definir cupos. 4. Habilitar |
| Alternativos y errores | Convenio por vencer o vencido |
| Reglas | RN-028, RN-032 |
| Validaciones y mensajes | RUT válidos; término posterior al inicio |
| Aceptación | Dado un establecimiento deshabilitado, cuando se postula, entonces no se ofrece |

#### RF-SCJ-002 Postular

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Afiliado o funcionario con derecho |
| Descripción | El sistema debe recibir postulaciones con datos del niño, certificado de nacimiento, parentesco, modalidad (convenio o libre elección), un establecimiento e ingresos familiares con liquidaciones |
| Precondiciones | Período informado |
| Flujo principal | 1. Completar. 2. Calcular ingreso total y per cápita. 3. Adjuntar. 4. Enviar |
| Alternativos y errores | Postulación incompleta; niño ya postulado; edad fuera de rango |
| Reglas | RN-025, RN-027, RN-029 |
| Validaciones y mensajes | Madre para sala cuna; padre solo jardín; cuidado personal con sentencia |
| Aceptación | Dado un niño ya postulado por la madre, cuando el padre postula, entonces se rechaza |

#### RF-SCJ-003 Aprobar y asignar

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Jefatura de Bienestar |
| Descripción | El sistema debe aprobar masivamente sala cuna de funcionarias e individualmente los demás casos y jardín, y permitir cambios de establecimiento |
| Precondiciones | Postulación completa |
| Flujo principal | 1. Analizar. 2. Aprobar o rechazar. 3. Ocupar cupo. 4. Notificar |
| Alternativos y errores | Sin cupos; solicitud de cambio |
| Reglas | RN-025, RN-026 |
| Validaciones y mensajes | \[SUGERIDO\] "No quedan cupos" |
| Aceptación | Dada una selección múltiple de funcionarias, cuando se aprueba, entonces cada una recibe notificación |

#### RF-SCJ-004 Controlar presupuesto y pagos

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Finanzas, Coordinación regional |
| Descripción | El sistema debe registrar asignación, distribución regional trimestral, arancel tope, pagos, órdenes de compra, compromisos y ejecución de la glosa 22.08.008, controlados a nivel de Bienestar |
| Precondiciones | Presupuesto anual |
| Flujo principal | 1. Cargar asignación. 2. Distribuir. 3. Registrar gasto. 4. Reportar saldos |
| Alternativos y errores | Gasto sobre saldo genera alerta |
| Reglas | RN-025, RN-028 |
| Validaciones y mensajes | SIGFE solo para consulta de ejecución |
| Aceptación | Dado un trimestre cerrado, cuando se reporta, entonces muestra ejecución y saldo por región |

### 6.16 REP: reportes, alertas y SLA

#### RF-REP-001 Generar reportes de gestión

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M para beneficios, pagos y cargas; S el resto / Perfiles internos |
| Descripción | El sistema debe generar los reportes de la sección 13 |
| Precondiciones | Permiso sobre REP |
| Flujo principal | 1. Elegir reporte. 2. Filtrar. 3. Ver. 4. Exportar |
| Alternativos y errores | Volumen alto: generación en segundo plano \[SUGERIDO\] |
| Reglas | RN-028, RN-030, RN-031 |
| Validaciones y mensajes | Rango de fechas coherente |
| Aceptación | Dado un filtro aplicado, cuando se exporta, entonces el archivo contiene las mismas filas |

#### RF-REP-002 Medir SLA y carga de trabajo

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Jefaturas |
| Descripción | El sistema debe medir tiempos por solicitud de beneficio, pago y préstamo, por funcionario y perfil |
| Precondiciones | Historial de estados (registrado desde el MVP) |
| Flujo principal | 1. Elegir período. 2. Calcular. 3. Exportar |
| Alternativos y errores | Sin meta definida: solo tiempos (PA-15) |
| Reglas | RN-031 |
| Validaciones y mensajes | Tiempos en días hábiles \[SUGERIDO\] |
| Aceptación | Dada una solicitud aprobada, cuando se consulta, entonces muestra el tiempo en cada estado |

#### RF-REP-003 Generar alertas

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | S / Sistema |
| Descripción | El sistema debe alertar a Bienestar o Recursos Humanos ante condiciones predefinidas: no pago de aporte, diferencia de descuentos, vencimientos |
| Precondiciones | Condiciones configuradas |
| Flujo principal | 1. Detectar. 2. Dirigir. 3. Marcar atendida |
| Alternativos y errores | Destinatario no configurado: Administrador |
| Reglas | RN-005, RN-013 |
| Validaciones y mensajes | Una alerta activa por condición y registro |
| Aceptación | Dada una diferencia de descuento, cuando se detecta, entonces el Finanzas ve la alerta |

### 6.17 CSJ: Consejo Administrativo

#### RF-CSJ-001 Registrar sesiones y actas

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M \[SUPUESTO\] / Jefatura de Bienestar, Beneficios |
| Descripción | El sistema debe registrar cada sesión del Consejo con número, año, fecha, tipo, integrantes, asistentes y el acta firmada adjunta, y la sesión en que el acta se aprobó |
| Precondiciones | Permiso sobre CSJ |
| Flujo principal | 1. Crear la sesión. 2. Registrar asistencia. 3. Adjuntar el acta firmada. 4. Registrar su aprobación en la sesión siguiente |
| Alternativos y errores | Sin quórum no admite acuerdos; acta pendiente de aprobación; número repetido |
| Reglas | RN-032, RN-036 |
| Validaciones y mensajes | Número único por año; asistentes no mayores que integrantes. \[SUGERIDO\] "La sesión no tiene quórum" |
| Aceptación | Dada una sesión sin mayoría absoluta, cuando se intenta registrar un acuerdo, entonces se rechaza |

#### RF-CSJ-002 Registrar y enlazar acuerdos

| Campo | Detalle |
| --- | --- |
| Prioridad / Actor | M \[SUPUESTO\] / Jefatura de Bienestar |
| Descripción | El sistema debe registrar los acuerdos de cada sesión y mostrar las reglas de beneficio, parámetros y resoluciones de incorporación y desafiliación enlazados a cada uno |
| Precondiciones | Sesión registrada con quórum |
| Flujo principal | 1. Elegir sesión. 2. Registrar número, materia y texto del acuerdo. 3. Enlazarlo desde la regla, parámetro o solicitud. 4. Consultar sus enlaces |
| Alternativos y errores | Un acuerdo enlazado no se elimina; se corrige con otro acuerdo |
| Reglas | RN-032, RN-036, RN-037 |
| Validaciones y mensajes | \[SUGERIDO\] "Debe indicar el acuerdo del Consejo" |
| Aceptación | Dado un tope aprobado por un acuerdo, cuando se consulta el acuerdo, entonces muestra el tope y su sesión |

## 7. Requerimientos no funcionales

Los insumos solo entregan el volumen. Las metas marcadas \[SUGERIDO\] deben validarse (PA-16).

| ID | Categoría | Requerimiento | Prioridad | Verificación |
| --- | --- | --- | --- | --- |
| RNF-001 | Rendimiento | \[SUGERIDO\] El 95% de las consultas y operaciones interactivas debe responder en 2 s o menos con 50 usuarios concurrentes | M | Prueba de carga |
| RNF-002 | Rendimiento | \[SUGERIDO\] Una carga de 10.000 filas debe terminar en 5 minutos o menos | S | Prueba de carga |
| RNF-003 | Capacidad | Debe soportar al menos 4.812 beneficiarios y mantener en línea, para consulta y reportes, al menos 5 años de historial sin cierre ni separación anual de la base; \[SUGERIDO\] con holgura de 3 veces | M | Prueba con datos migrados |
| RNF-004 | Seguridad | Autenticación con usuario y contraseña propios, reCAPTCHA v3 y bloqueo por intentos; sin doble factor en el MVP; autorización por perfil en cada operación | M | Pruebas de acceso |
| RNF-005 | Seguridad | Tráfico cifrado con TLS; la configuración y los datos de la base de datos se leen de un archivo .env que no se sube al repositorio. \[SUPUESTO\] En pruebas y producción Vault entrega las mismas variables (CLAUDE.md) | M | Revisión y escaneo |
| RNF-006 | Seguridad | Dependencias analizadas con Dependency-Check e imágenes con Trivy; las vulnerabilidades altas y críticas bloquean (CLAUDE.md) | M | Pipeline |
| RNF-007 | Datos personales | \[SUGERIDO\] Minimización, control de acceso a datos de salud, registro de consultas sensibles y plazos de conservación conforme a la Ley 21.719 | M | Revisión jurídica y pruebas |
| RNF-008 | Auditoría | Toda creación, cambio, baja y aprobación registra usuario, fecha y valores | M | Pruebas de integración |
| RNF-009 | Disponibilidad | \[SUGERIDO\] 99,5% mensual en horario hábil | S | Monitoreo |
| RNF-010 | Usabilidad | \[SUGERIDO\] Un usuario capacitado registra una solicitud de una línea en 3 minutos o menos; validado en el piloto | M | Prueba con usuarios |
| RNF-011 | Accesibilidad | \[SUGERIDO\] WCAG 2.1 nivel AA | S | Auditoría automática y manual |
| RNF-012 | Compatibilidad | \[SUGERIDO\] Dos últimas versiones de Chrome y Edge; portal usable desde 360 px | M | Pruebas |
| RNF-013 | Mantenibilidad | Monolito modular con Spring Modulith; los límites entre módulos se verifican en las pruebas | M | Prueba de arquitectura |
| RNF-014 | Mantenibilidad | Cobertura mínima de 80% en Sonar; API documentada con OpenAPI; migraciones con Flyway | M | Pipeline |
| RNF-015 | Respaldo y recuperación | Respaldo diario de la base de datos y recuperación en 24 horas laborales (PA-17, 12-12-2026); la infraestructura la provee TI del Ministerio. Falta nombrar un responsable | M | Prueba de restauración |
| RNF-016 | Interoperabilidad | Intercambio por archivos TXT, CSV y Excel; exportaciones a Excel y CSV | M | Pruebas de archivos |
| RNF-017 | Idioma y formato | Español de Chile; RUT con dígito verificador; fechas dd-mm-aaaa; pesos sin decimales y UF con dos \[SUGERIDO\]; UTF-8 | M | Pruebas |
| RNF-018 | Observabilidad | Métricas en Prometheus, logs en Loki y tableros en Grafana, sin datos personales en los logs | M | Revisión |

## 8. Casos de uso

```mermaid
flowchart LR
  ADM([Administrador])
  REG([Beneficios])
  SUP([Jefatura de Bienestar])
  CON([Finanzas])
  AFI([Afiliado])
  COO([Coordinación regional])
  ADM --> U1(Administrar usuarios y perfiles)
  ADM --> U2(Mantener catálogos y topes)
  REG --> U3(Registrar afiliados y cargas)
  REG --> U4(Registrar solicitud de beneficio)
  SUP --> U5(Aprobar cargas y solicitudes)
  CON --> U6(Pagar beneficios)
  CON --> U7(Cargar aportes y descuentos)
  CON --> U8(Conciliar banco)
  AFI --> U9(Consultar y solicitar en línea)
  COO --> U10(Consultar región y gestionar sala cuna)
```

| ID | Historia de usuario | Requerimientos |
| --- | --- | --- |
| CU-01 | Como Administrador, quiero definir perfiles con CRUD por módulo, para dar acceso sin programar | RF-ACC-003, RF-ACC-004 |
| CU-02 | Como Administrador, quiero configurar beneficios y topes por año, para aplicar el reglamento vigente | RF-CAT-002, RF-CAT-004 |
| CU-03 | Como Registro, quiero incorporar un afiliado, para que acceda a beneficios | RF-AFI-001, RF-AFI-002 |
| CU-04 | Como Registro, quiero ingresar cargas con su respaldo, para que puedan ser beneficiarias | RF-CAR-001 |
| CU-05 | Como Jefatura de Bienestar, quiero aprobar cargas, para asegurar su validez | RF-CAR-002 |
| CU-06 | Como Registro, quiero ingresar una solicitud y ver el cálculo, para informar el monto | RF-BEN-001, RF-BEN-002 |
| CU-07 | Como Jefatura de Bienestar, quiero aprobar o rechazar con motivo, para dar trazabilidad | RF-BEN-003 |
| CU-08 | Como Finanzas, quiero generar la nómina y el archivo del banco, para pagar sin digitar de nuevo | RF-PAG-001, RF-PAG-002 |
| CU-09 | Como Finanzas, quiero cargar aportes, para detectar morosidad | RF-DES-001 |
| CU-10 | Como jefatura, quiero reportes y tiempos de respuesta, para gestionar la carga | RF-REP-001, RF-REP-002 |
| CU-11 | Como Afiliado, quiero ver mis saldos y solicitar en línea, para no depender de la oficina | RF-POR-001, RF-POR-002 |
| CU-12 | Como Afiliado, quiero un certificado verificable, para presentarlo a terceros | RF-CER-001 |
| CU-13 | Como Afiliado, quiero simular y pedir un préstamo, para conocer mi cuota | RF-PRE-001, RF-PRE-002 |
| CU-14 | Como Finanzas, quiero conciliar cartola y libro mayor, para cerrar el mes | RF-CNB-001, RF-CNB-002 |
| CU-15 | Como funcionaria, quiero postular a sala cuna, para ejercer mi derecho | RF-SCJ-002, RF-SCJ-003 |
| CU-16 | Como Jefatura de Bienestar, quiero registrar sesiones, actas y acuerdos del Consejo, para respaldar reglas y resoluciones | RF-CSJ-001, RF-CSJ-002 |

### 8.1 Secuencia de CU-06 a CU-08

```mermaid
sequenceDiagram
  actor R as Registro
  actor S as Jefatura de Bienestar
  actor C as Finanzas
  participant Sis as Sistema
  R->>Sis: Registrar solicitud
  Sis-->>R: Cálculo y comprobante
  S->>Sis: Aprobar
  C->>Sis: Generar nómina
  Sis-->>C: Archivo para el banco
  C->>Sis: Registrar resultado
  Sis-->>R: Solicitud pagada
```

## 9. Arquitectura propuesta

Se propone un monolito modular en Java 21, Spring Boot 4.1 y Spring Modulith, con PostgreSQL 16 y migraciones Flyway.

### 9.1 Diagrama de contexto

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

### 9.2 Diagrama de componentes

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

### 9.3 Módulos, dependencias y eventos

Cada módulo expone solo su interfaz pública. Las dependencias de esta tabla no forman ciclos y se verifican con la prueba de Spring Modulith.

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
| prestamo | Préstamos, avales y cuotas | afiliado, catalogo, pago, descuento, documento, auditoria | PrestamoPagado |
| seguro | Aseguradora y primas | afiliado, catalogo, descuento, auditoria | - |
| convenio | Convenios y facturas | afiliado, catalogo, descuento, documento, auditoria | - |
| salacuna | Establecimientos, postulaciones y presupuesto | persona, afiliado, catalogo, pago, documento, auditoria | PostulacionResuelta |
| conciliacion | Cartola, mayor y pareo | pago, descuento, catalogo, documento, auditoria | - |
| notificacion | Correos y alertas, escuchando eventos | documento y módulos que publican | - |
| reporte | Reportes y SLA, solo lectura | interfaces de consulta de todos | - |

Para evitar ciclos: beneficio y prestamo llaman a pago y escuchan sus eventos; pago no los conoce. descuento actualiza la morosidad llamando a la interfaz de afiliado. El portal del afiliado es una vista sobre la API, no un módulo.

### 9.4 API REST

- Recursos en plural bajo `/api/v1`, JSON, documentados con OpenAPI.
- &#91;SUGERIDO\] Errores con formato Problem Details, paginación y orden en toda lista.
- &#91;SUGERIDO\] Las cargas de archivos son idempotentes por huella del archivo.
- &#91;SUGERIDO\] Bloqueo optimista por campo `version`.

### 9.5 Autenticación y autorización

- Spring Security con usuario y contraseña propios (PasswordEncoder), reCAPTCHA v3 y bloqueo según RN-039; LDAP cifrado como evolución y ClaveÚnica en fase posterior.
- Posterior al MVP: segundo factor propio como starter de Spring Boot en repositorio separado: códigos de un solo uso por celular o correo, caducidad corta, límite de intentos y librerías probadas.
- Autorización por módulo y acción CRUD, más filtro por región o por titular, aplicada en el servidor.
- FirmaGob solo para firma de documentos. Las sesiones web se comparten entre réplicas en PostgreSQL con Spring Session JDBC.

La interfaz web usa Thymeleaf con Bootstrap, según CLAUDE.md. El MVP no usa doble factor; su canal y su recuperación se definen después (PA-06). Las reglas de contraseña están en RN-047.

## 10. Modelo de datos

El modelo cubre todos los módulos; las tablas del MVP deben aprobarse antes de escribir las migraciones.

### 10.1 Convenciones

- Base 3FN. Se copian a propósito porcentaje, tope y código contable aplicados, para conservar la historia (RN-008).
- &#91;SUGERIDO\] Un esquema PostgreSQL por módulo, con el nombre del módulo.
- Toda tabla tiene `id bigint` identidad como PK, salvo indicación.
- Auditoría en tablas de negocio: `creado_en timestamptz`, `creado_por bigint`, `actualizado_en?`, `actualizado_por?`, `version int`.
- Borrado lógico con `eliminado_en?` y `eliminado_por?`; los índices únicos excluyen eliminados.
- Montos en pesos `numeric(12,0)`, UF `numeric(12,2)`, porcentajes `numeric(5,2)`. Período mensual: `date` con día 1.
- Toda FK lleva índice. Las FK entre esquemas se usan solo para integridad: no hay consultas ni relaciones JPA entre módulos.
- Notación del diccionario: `?` permite nulo (sin `?` es NOT NULL); `→t` es FK a la tabla t; UK es único.

**Folios.** Todos los procesos llevan un folio secuencial y anual, que parte nuevamente al abrir el año. Los contadores de cada proceso son independientes.

- `catalogo.folio_secuencia`: proceso varchar(30), anio smallint →proceso\_anual(anio), ultimo int (parte en 0); PK (proceso, anio); CHECK de los ocho procesos de la interfaz `ProcesoFolio` (P6B).
- Las tablas `solicitud_incorporacion`, `desafiliacion`, `prestamo`, `convenio_solicitud` y `postulacion` agregan folio\_anio smallint y folio int, con UK (folio\_anio, folio); en filas migradas pueden quedar vacíos.
- En `solicitud`, `nomina` y `egreso` el folio es su número anual.
- El folio se asigna al guardar, dentro de la misma transacción, con `Folios.siguiente` (P6B); si la transacción se revierte, el número no se consume. Un registro anulado conserva el suyo. Sin año abierto no hay folio (RN-011).

### 10.2 Diagrama entidad-relación del MVP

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

### 10.3 Diagrama de las fases siguientes

```mermaid
erDiagram
  AFILIADO ||--o{ PRESTAMO : pide
  PRESTAMO ||--|{ PRESTAMO_AVAL : respalda
  PRESTAMO ||--|{ CUOTA : genera
  AFILIADO ||--o{ DESCUENTO : sufre
  ASEGURADORA ||--o{ POLIZA : emite
  POLIZA ||--o{ PRIMA : cobra
  EMPRESA ||--o{ CONVENIO : suscribe
  CONVENIO ||--o{ CONVENIO_SOLICITUD : recibe
  CONVENIO ||--o{ FACTURA : factura
  FACTURA ||--|{ FACTURA_DETALLE : desglosa
  ESTABLECIMIENTO ||--o{ POSTULACION : recibe
  POSTULACION ||--o{ POSTULACION_INGRESO : declara
  PRESUPUESTO ||--o{ GASTO : ejecuta
  PAREO ||--o{ MOVIMIENTO : concilia
```

### 10.4 Diccionario: acceso, persona, auditoría y documento

| Tabla | Campos | Restricciones e índices |
| --- | --- | --- |
| persona.persona | rut? varchar(12), nombres varchar(100), apellido\_paterno? varchar(60), apellido\_materno? varchar(60), nombre\_origen? varchar(254), fecha\_nacimiento? date, sexo? char(1), correo\_personal? varchar(150), correo\_institucional? varchar(150), primer\_correo? varchar(150) | UK rut; CHECK sexo F o M; índice por apellidos y nombres. primer\_correo se fija con el primer correo de la persona y no cambia: ahí se avisan los cambios de sus datos (D-E2-P1-4) |
| persona.direccion | persona\_id →persona, tipo varchar(10), calle? varchar(254), comuna\_id? →comuna, telefono? varchar(140) | CHECK tipo PARTICULAR o LABORAL |
| persona.contacto | persona\_id →persona, nombre varchar(150), correo? varchar(150), telefono? varchar(20) | - |
| acceso.usuario | persona\_id? →persona, login varchar(60), clave\_hash? varchar(100), intentos\_fallidos smallint, bloqueado\_hasta? timestamptz, debe\_cambiar\_clave boolean, run? varchar(12), nombre varchar(150), cargo? varchar(100), region\_id? →region, correo\_acceso? varchar(150), activo boolean, aprobado\_en? timestamptz, aprobado\_por? →usuario | UK login; UK run; CHECK intentos\_fallidos >= 0. clave\_hash nulo hasta que se define la contraseña. run guarda el RUT de la persona del usuario, para listar sin consultar persona (A-5) |
| acceso.perfil | nombre varchar(60), descripcion? varchar(200) | UK nombre |
| acceso.modulo | codigo varchar(3) PK, nombre varchar(80) | Semilla |
| acceso.perfil\_permiso | perfil\_id →perfil, modulo\_codigo →modulo, crear, consultar, modificar, eliminar, aprobar, exportar boolean, alcance char(1) (T, R o P; D-P4-1) | PK (perfil\_id, modulo\_codigo) |
| acceso.usuario\_perfil | usuario\_id →usuario, perfil\_id →perfil | PK (usuario\_id, perfil\_id) |
| auditoria.evento | ocurrido\_en timestamptz, usuario\_id? bigint, modulo varchar(20), entidad varchar(60), entidad\_id? bigint, accion varchar(20), antes? jsonb, despues? jsonb | Solo inserción; índices (entidad, entidad\_id) y ocurrido\_en |
| documento.documento | tipo varchar(30), nombre varchar(200), mime varchar(80), tamano bigint, huella char(64), ruta varchar(300), entidad varchar(60), entidad\_id bigint | Índice (entidad, entidad\_id) |
| documento.certificado | tipo varchar(20), persona\_ref bigint, codigo varchar(20), documento\_id →documento, emitido\_en timestamptz, anulado\_en? timestamptz, estado\_firma? varchar(15) | UK codigo; persona\_ref sin FK para no depender de afiliado |

### 10.5 Diccionario: catálogos

| Tabla | Campos | Restricciones e índices |
| --- | --- | --- |
| catalogo.region | codigo varchar(3), nombre varchar(80), activo boolean | UK codigo; UK nombre. Código CUT de dos dígitos (S-1 de P6A) |
| catalogo.provincia | region\_id →region, codigo varchar(3), nombre varchar(80), activo boolean | UK (region\_id, codigo). Código CUT de tres dígitos |
| catalogo.comuna | provincia\_id →provincia, codigo varchar(5), nombre varchar(80), activo boolean | UK codigo (CUT, D-P6-6); UK (provincia\_id, nombre) |
| catalogo.institucion | nombre varchar(120), activo boolean | UK nombre |
| catalogo.unidad | codigo varchar(10), institucion\_id? →institucion, comuna\_id? →comuna, nombre varchar(150), direccion? varchar(200), telefono? varchar(20), activo boolean | UK codigo |
| catalogo.institucion\_previsional | regimen varchar(3), nombre varchar(80), activo boolean | CHECK AFP o IPS; UK (regimen, nombre) |
| catalogo.institucion\_salud | sistema varchar(6), nombre varchar(80), activo boolean | CHECK FONASA o ISAPRE; UK nombre |
| catalogo.parentesco | nombre varchar(40), activo boolean | UK nombre |
| catalogo.programa | codigo varchar(5), nombre? varchar(100), activo boolean | UK codigo. Programa presupuestario o centro de costo |
| catalogo.nemonico | codigo varchar(12), nombre varchar(150), activo boolean | UK lower(codigo); CHECK codigo en mayúsculas (S-1 de P6B) |
| catalogo.beneficio | nemonico\_id →nemonico, nombre varchar(200), tipo varchar(10), es\_catastrofe boolean, carencia\_meses smallint, activo boolean | CHECK tipo MEDICO o SUBSIDIO; carencia >= 0; UK (nemonico\_id, lower(nombre)). Carencia propuesta por RN-004: 1 mes si es médico o de catástrofe, 6 en los demás casos |
| catalogo.codigo\_contable | codigo varchar(10), descripcion varchar(150), activo boolean | UK codigo |
| catalogo.beneficio\_regla | beneficio\_id →beneficio, sistema\_salud? varchar(6), anio smallint, porcentaje? numeric(5,2), tope\_beneficio? numeric(12,0), tope\_anual? numeric(12,0), tope\_por\_valor\_pagado boolean, vigente\_desde date, vigente\_hasta? date, acuerdo\_id? →acuerdo | CHECK porcentaje 0 a 100, montos >= 0, sistema FONASA o ISAPRE y vigencia dentro de anio; sin vigencias superpuestas por (beneficio, sistema), validado por el servicio (S-6 de P6B). Sistema nulo: subsidio que no depende de salud; un beneficio médico exige sistema. Lo vigente se cambia con una nueva versión (S-2 de P6B); acuerdo obligatorio en reglas nuevas (D-P6B-3) |
| catalogo.beneficio\_regla\_cuenta | beneficio\_regla\_id →beneficio\_regla, codigo\_contable\_id →codigo\_contable, predeterminada boolean | PK (beneficio\_regla\_id, codigo\_contable\_id); una sola predeterminada por regla. Admite varios códigos por nemónico y sistema |
| catalogo.prestacion | codigo\_fonasa varchar(10), nombre text, grupo? varchar(2), subgrupo? varchar(2), procedencia varchar(10) | UK codigo\_fonasa; CHECK procedencia FONASA o BIENESTAR (códigos propios) |
| catalogo.cobertura | prestacion\_id →prestacion, beneficio\_regla\_id →beneficio\_regla, codigo\_contable\_id →codigo\_contable, tope\_bono? numeric, porcentaje? numeric(5,2), tope\_por\_valor\_pagado? boolean | UK (prestacion\_id, beneficio\_regla\_id); FK (beneficio\_regla\_id, codigo\_contable\_id) →beneficio\_regla\_cuenta |
| catalogo.parametro | codigo varchar(40), valor numeric(14,4), vigente\_desde date, vigente\_hasta? date, definido\_por? varchar(80), acuerdo\_id? →acuerdo | UK (codigo, vigente\_desde); CHECK codigo con mayúsculas, números y guion bajo; sin vigencias superpuestas por código. Sin lista fija de códigos (S-5 de P6B); acuerdo obligatorio en parámetros nuevos (D-P6B-3) |
| consejo.sesion | anio smallint, numero int, fecha date, tipo varchar(15), integrantes smallint, asistentes smallint, acta\_documento\_id? →documento, aprobada\_en\_sesion\_id? →sesion | UK (anio, numero); CHECK asistentes <= integrantes; CHECK tipo ORDINARIA o EXTRAORDINARIA (D-P5-1); anio es el de la fecha. Integrantes y asistentes se calculan de sesion\_integrante |
| consejo.sesion\_integrante | sesion\_id →sesion, orden int, nombre varchar(120), representacion? varchar(80), asistio boolean | PK (sesion\_id, orden), sin id propio. Nombre y representación, sin RUT (D-P5-2) |
| consejo.acuerdo | sesion\_id →sesion, numero smallint, materia varchar(30), texto text | UK (sesion\_id, numero) |
| catalogo.proceso\_anual | anio smallint, abierto\_en? date, cerrado\_en? date | UK anio. Puede haber dos años abiertos; un año cerrado no se reabre (S-4 de P6B) |

### 10.6 Diccionario: afiliado, beneficio y pago

| Tabla | Campos | Restricciones e índices |
| --- | --- | --- |
| afiliado.afiliado | persona\_id →persona, rut varchar(12), nombres varchar(100), apellido\_paterno? varchar(60), apellido\_materno? varchar(60), nombre\_busqueda text, region\_id? →region, motivo\_anulacion? varchar(300), institucion\_id? →institucion, unidad\_id? →unidad, rol\_mineduc? varchar(15), sub\_rol? varchar(10), programa\_id? →programa, estado\_afiliacion varchar(12), situacion\_laboral? varchar(10), moroso boolean, habilitado boolean, calidad\_juridica? varchar(10), escalafon? varchar(15), grado? smallint, asignacion\_profesional? boolean, indicador\_titulo? smallint, serbima? boolean, estado\_civil? varchar(10), institucion\_previsional\_id? →institucion\_previsional, institucion\_salud\_id? →institucion\_salud, destacado\_en? varchar(254), fecha\_ingreso\_institucion? date, fecha\_afiliacion? date, fecha\_continuidad? date, fecha\_renuncia? date, afiliado\_antes\_de\_jubilar? boolean (12-12-2026, RN-049: falso marca al jubilado que no estuvo afiliado antes de jubilar) | UK persona\_id donde estado VIGENTE; CHECK calidad PLANTA o CONTRATA; índices por estado y unidad. Institución, situación laboral y fecha de afiliación son obligatorias en altas nuevas; pueden faltar en filas migradas. region\_id es la región de la comuna de la unidad (D-E2-3); RUT y nombres son una copia de persona para buscar (A-5); el módulo mantiene ambas al día |
| afiliado.solicitud\_incorporacion | folio\_anio smallint, folio int, estado varchar(15), rut varchar(12), nombres varchar(100), apellido\_paterno varchar(60), apellido\_materno? varchar(60), datos jsonb, fecha\_recepcion date, motivo? varchar(300), enviada\_por? bigint, fecha\_aprobacion? date, resuelta\_por? bigint, fecha\_primer\_descuento? date, afiliado\_id? →afiliado | UK (folio\_anio, folio); CHECK estado EN\_PREPARACION, EN\_REVISION, APROBADA, REGISTRADA o RECHAZADA; CHECK fecha\_aprobacion si y solo si Aprobada o Registrada; CHECK afiliado\_id si y solo si Registrada; CHECK motivo si Rechazada; UK parcial por rut en los estados abiertos (una solicitud abierta por persona). La solicitud guarda su propia copia de los datos del formulario en datos (E2-P2); la persona y la ficha se crean al registrar la afiliación. La fecha de aprobación es la de afiliación (D-E2-P2-3). Reemplaza el diseño anterior, con fecha y acuerdo del Consejo: aprueba la Jefatura (RN-050). Los adjuntos están en documento.documento, con entidad solicitud\_incorporacion |
| afiliado.desafiliacion | folio\_anio smallint, folio int, afiliado\_id →afiliado, motivo varchar(30), detalle? varchar(300), fecha\_solicitud? date, documento\_id? →documento, acuerdo\_id? →acuerdo, resolucion? varchar(10), fecha? date | UK (folio\_anio, folio); CHECK motivo RENUNCIA, FALLECIMIENTO, DESVINCULACION, NO\_PAGO\_APORTE, PERMISO\_SIN\_GOCE u OTRO; CHECK detalle obligatorio si motivo OTRO; CHECK resolucion ACEPTA o RECHAZA; CHECK fecha de baja solo con resolución ACEPTA en una renuncia; UK parcial por afiliado\_id con motivo RENUNCIA y sin resolución (una renuncia pendiente por afiliado). fecha es la de la baja. La renuncia exige solicitud escrita, acuerdo del Consejo de una sesión posterior y resolución ACEPTA antes de fijar la fecha; los demás motivos no pasan por el Consejo. Una baja no se deshace: se anula el registro y se presenta otra solicitud (E2-P3) |
| afiliado.estado\_historial | afiliado\_id →afiliado, atributo varchar(20), valor\_anterior? varchar(30), valor\_nuevo varchar(30), cambiado\_en timestamptz, cambiado\_por? bigint, motivo? varchar(300) | Índice (afiliado\_id, cambiado\_en). atributo es ESTADO, MOROSIDAD o HABILITACION; cambiado\_por es el id del usuario y la pantalla muestra solo su nombre (E2-P3) |
| afiliado.cuenta\_bancaria | afiliado\_id →afiliado, banco\_id →catalogo.banco, tipo varchar(12), numero varchar(20), estado varchar(12), resuelta\_por? bigint, resuelta\_en? timestamptz, motivo? varchar(300) | CHECK tipo CORRIENTE, VISTA, AHORRO o CUENTA\_RUT; CHECK numero de 6 a 20 dígitos; CHECK estado PENDIENTE, APROBADA, RECHAZADA o REEMPLAZADA; CHECK resuelta\_en si y solo si no está pendiente; CHECK motivo si Rechazada; UK parcial por afiliado\_id en PENDIENTE (una pendiente) y en APROBADA (una en uso). creado\_por es quien la registró. Una cuenta aprobada pasa a REEMPLAZADA cuando se aprueba otra: es el historial (E2-P4) |
| catalogo.banco | codigo varchar(3), nombre varchar(80), activo boolean | UK codigo; UK nombre; CHECK codigo de tres dígitos. Semilla de los 18 bancos de la CMF con su código SBIF (consultada el 18-12-2026; copia en docs/fuentes) |
| afiliado.beneficiario | afiliado\_id →afiliado, persona\_id →persona, parentesco\_id →parentesco, estado varchar(10), rex? varchar(60), fecha\_inicio? date, fecha\_termino? date, aprobado\_por? bigint, aprobado\_en? timestamptz | UK (afiliado\_id, persona\_id); CHECK termino >= inicio; índice por fecha\_termino. El titular se registra con parentesco Afiliado |
| afiliado.prorroga | beneficiario\_id →beneficiario, rex? varchar(30), fecha\_termino date | - |
| beneficio.solicitud | anio smallint, correlativo int, numero\_origen? varchar(12), afiliado\_id →afiliado, institucion\_salud\_id? →institucion\_salud, fecha\_solicitud\_afiliado? date, fecha\_recepcion date, forma\_pago varchar(8), estado varchar(12), monto\_total numeric | UK (anio, correlativo), que es el folio anual; índices (afiliado\_id, anio) y estado |
| beneficio.solicitud\_detalle | solicitud\_id →solicitud, beneficiario\_id? →beneficiario, beneficiario\_origen? varchar(100), beneficio\_regla\_id →beneficio\_regla, cobertura\_id? →cobertura, bonos smallint, monto\_copago numeric, monto\_solicitado numeric, monto\_pagado? numeric, porcentaje\_aplicado? numeric(5,2), tope\_aplicado? numeric, codigo\_contable\_aplicado varchar(10), motivo\_rechazo? varchar(300), fecha\_documento? date, tipo\_documento? varchar(20), numero\_documento? varchar(30), rut\_prestador? varchar(12). Los cuatro datos del documento de gasto son obligatorios en altas nuevas; índice (rut\_prestador, tipo\_documento, numero\_documento) para detectar repetidos | CHECK bonos > 0 y montos >= 0; beneficiario\_id obligatorio salvo en filas migradas, que conservan el nombre de origen |
| beneficio.solicitud\_historial | solicitud\_id →solicitud, estado\_anterior? varchar(12), estado\_nuevo varchar(12), usuario\_id bigint, ocurrido\_en timestamptz, motivo? varchar(300) | Base del SLA |
| pago.nomina | anio smallint, numero int, fecha date, estado varchar(12), autorizado\_por? bigint, enviado\_en? timestamptz, total numeric | UK (anio, numero) |
| pago.egreso | anio smallint, numero int, nomina\_id →nomina, afiliado\_id? →afiliado, destinatario varchar(150), tipo\_documento varchar(8), cuenta? varchar(120), numero\_cheque? varchar(20), fecha\_egreso date, fecha\_pago? date, fecha\_cheque? date, estado varchar(12), monto numeric, motivo\_fallo? varchar(300), origen\_tipo varchar(20), origen\_id bigint, observacion? varchar(200), preparado\_por? varchar(60), firmante\_contabilidad? varchar(100), firmante\_servicio? varchar(100) | UK (anio, numero); UK (origen\_tipo, origen\_id) donde estado distinto de FALLIDO |
| pago.egreso\_detalle | egreso\_id →egreso, linea smallint, codigo\_contable varchar(10), glosa varchar(150), numero\_cheque? varchar(20), fecha? date, debe numeric, haber numeric | UK (egreso\_id, linea); CHECK debe >= 0 y haber >= 0. Líneas del comprobante de egreso |
| pago.cartola | \[SUGERIDO\] nombre varchar(200), huella char(64), cargada\_en timestamptz, cargada\_por bigint | UK huella. Archivo de cartola usado para confirmar pagos |
| pago.cartola\_movimiento | \[SUGERIDO\] cartola\_id →cartola, fecha date, glosa varchar(200), referencia? varchar(40), monto numeric, egreso\_id? →egreso, rut? varchar(12), tipo\_movimiento varchar(40) (RN-048) | Índices (rut, tipo\_movimiento), (fecha, monto) y egreso\_id |

### 10.7 Diccionario: fases siguientes

| Tabla | Campos | Restricciones e índices |
| --- | --- | --- |
| descuento.carga\_archivo | tipo varchar(20), institucion\_id? →institucion, periodo date, nombre varchar(200), huella char(64), estado varchar(12), filas\_ok int, filas\_error int | UK huella |
| descuento.aporte (MVP) | afiliado\_id →afiliado, periodo date, monto\_uf? numeric(12,2), monto? numeric, origen varchar(8), carga\_archivo\_id? →carga\_archivo, medio\_pago? varchar(15) \[SUGERIDO\] (manual o transferencia) | UK (afiliado\_id, periodo) donde origen es carga; puede haber varios pagos manuales por período. CHECK monto o monto\_uf |
| descuento.cargo (MVP) | afiliado\_id →afiliado, periodo date, monto\_uf numeric(12,2), estado varchar(12), carga\_archivo\_id? →carga\_archivo | UK (afiliado\_id, periodo). Cuota social esperada; los pagos parciales se imputan contra el cargo. Estado Pagado o Pendiente (confirmado el 10-12-2026) |
| descuento.descuento | afiliado\_id →afiliado, periodo date, concepto varchar(30), monto\_solicitado numeric, monto\_realizado? numeric, estado varchar(12), origen\_tipo varchar(20), origen\_id? bigint | Índice (periodo, estado) |
| descuento.liquidacion | afiliado\_id →afiliado, periodo date, total\_haber numeric, imponible? numeric, cotizacion? numeric, cantidad\_cargas? smallint, cargas\_sin? smallint, carga\_archivo\_id? →carga\_archivo, documento\_id? →documento | UK (afiliado\_id, periodo) |
| prestamo.prestamo | afiliado\_id →afiliado, monto numeric, plazo\_meses smallint, tasa\_anual numeric(5,2), fecha\_solicitud date, estado varchar(12), saldo numeric | CHECK plazo 6, 12, 18 o 24; saldo >= 0 |
| prestamo.prestamo\_aval | prestamo\_id →prestamo, afiliado\_id →afiliado, orden smallint, liberado\_en? date | UK (prestamo\_id, orden); CHECK orden 1 o 2. \[SUPUESTO\] el aval es afiliado |
| prestamo.cuota | prestamo\_id →prestamo, numero smallint, vencimiento date, capital numeric, interes numeric, saldo numeric, pagada\_en? date | UK (prestamo\_id, numero) |
| seguro.aseguradora | rut varchar(12), nombre varchar(150), contacto? varchar(150) | UK rut |
| seguro.poliza | aseguradora\_id →aseguradora, desde date, hasta date, prima\_uf numeric(12,2) | CHECK hasta > desde |
| seguro.prima | afiliado\_id →afiliado, poliza\_id →poliza, periodo date, descontada boolean, pagada boolean | UK (afiliado\_id, periodo) |
| convenio.empresa | rut varchar(12), razon\_social varchar(150), contacto? varchar(150), correo? varchar(150), telefono? varchar(20) | UK rut |
| convenio.convenio | empresa\_id →empresa, rex varchar(30), tipo varchar(30), estado varchar(12), beneficios text, desde? date, hasta? date | - |
| convenio.convenio\_solicitud | convenio\_id →convenio, afiliado\_id →afiliado, fecha date, estado varchar(12) | Índice (afiliado\_id, estado) |
| convenio.factura | convenio\_id →convenio, numero varchar(30), periodo date, total numeric | UK (convenio\_id, numero) |
| convenio.factura\_detalle | factura\_id →factura, afiliado\_id →afiliado, monto numeric | CHECK monto > 0 |
| salacuna.establecimiento | razon\_social varchar(150), rut varchar(12), correo? varchar(150), fono1? varchar(20), fono2? varchar(20), comuna\_id →comuna, direccion varchar(200), representante varchar(150), representante\_rut varchar(12), representante\_correo? varchar(150), representante\_fono1? varchar(20), representante\_fono2? varchar(20), habilitado boolean | UK (rut, direccion) |
| salacuna.convenio | establecimiento\_id →establecimiento, numero varchar(30), rex varchar(30), fecha\_rex date, documento\_id? →documento, desde date, hasta date | CHECK hasta > desde |
| salacuna.cupo | establecimiento\_id →establecimiento, anio smallint, cantidad int | UK (establecimiento\_id, anio) |
| salacuna.postulacion | afiliado\_id →afiliado, nino\_persona\_id →persona, parentesco\_id →parentesco, establecimiento\_id →establecimiento, tipo varchar(10), modalidad varchar(15), estado varchar(12), integrantes smallint, ingreso\_total numeric, ingreso\_per\_capita numeric, fecha\_ingreso? date, desde? date, hasta? date | UK (nino\_persona\_id, tipo) en estados activos |
| salacuna.postulacion\_ingreso | postulacion\_id →postulacion, integrante varchar(80), monto numeric, documento\_id →documento | - |
| salacuna.presupuesto | anio smallint, region\_id →region, trimestre smallint, asignado numeric, oficio? varchar(30) | UK (anio, region\_id, trimestre) |
| salacuna.gasto | presupuesto\_id →presupuesto, postulacion\_id? →postulacion, monto numeric, orden\_compra? varchar(30), fecha date | - |
| conciliacion.saldo\_periodo | periodo date, saldo\_banco numeric, saldo\_contable numeric | UK periodo |
| conciliacion.pareo | periodo date, tipo varchar(6) | CHECK AUTO o MANUAL |
| conciliacion.movimiento | origen varchar(5), fecha date, glosa varchar(200), referencia? varchar(40), monto numeric, pareo\_id? →pareo | CHECK origen BANCO o MAYOR; índice (fecha, monto) |
| notificacion.notificacion | tipo varchar(30), destinatario varchar(150), asunto varchar(200), entidad? varchar(60), entidad\_id? bigint, estado varchar(12), intentos smallint, enviado\_en? timestamptz | Índice estado |
| notificacion.alerta | tipo varchar(30), entidad varchar(60), entidad\_id bigint, perfil\_destino varchar(60), estado varchar(12) | UK (tipo, entidad, entidad\_id) donde ABIERTA |

### 10.8 Catálogos y datos semilla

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
| Perfiles | Administrador, Jefatura de Bienestar, Beneficios, Finanzas, Jefe de Finanzas, Coordinación regional (P6A, D-P6-5) | R7; PA-03 y PA-32; definidos el 14-12-2026 |
| Territorio, AFP, Isapres, unidades, parentescos, beneficios | Se cargan desde la migración | R4, DBF |
| Nemónicos, beneficios, códigos contables, reglas y topes, parámetros | Sin semilla: se cargan por pantalla o con la migración (D-P6B-2) | Reglamento de Bienestar, PA-09, PA-28 |

### 10.9 Validaciones de datos

FileMaker tiene muy pocas validaciones y los datos de origen son inconsistentes. El sistema nuevo debe impedir esos errores al registrar o modificar; los datos migrados se corrigen a medida que se identifican. Las reglas de esta tabla son \[SUGERIDO\] y se aplican a RF-AFI-001, RF-AFI-002 y RF-CAR-001.

| Dato | Validación al guardar | Problema observado |
| --- | --- | --- |
| RUT | Formato y dígito verificador; único por persona | Inválidos, repetidos y con formatos distintos |
| Fechas | Campo de tipo fecha y rango posible; término no anterior al inicio | Años 0199 o 2997 y fechas escritas como texto |
| Estado, calidad jurídica, escalafón, sexo, estado civil, parentesco | Selección desde catálogo | Variantes, errores de escritura y números |
| Salud, previsión, comuna, unidad | Selección desde catálogo vigente | Nombres repetidos y valores de otro campo |
| Nombres | Nombres y apellidos en campos separados | Todo en un solo campo |
| Carga | Exige un afiliado existente; no se repite por titular | Cargas sin afiliado y repetidas |

## 11. Interfaces y diseño

Las pantallas reproducen el trabajo que hoy se hace en FileMaker y se validan en el piloto de 2027.

### 11.1 Navegación

```mermaid
flowchart TD
  I[Ingreso] --> P[Inicio: tareas y alertas]
  P --> A[Afiliados]
  A --> F[Ficha: datos, cargas, aportes, beneficios]
  P --> S[Solicitudes]
  S --> N[Nueva solicitud]
  P --> G[Pagos: nóminas y egresos]
  P --> R[Reportes]
  P --> C[Administración: catálogos, usuarios, perfiles]
```

### 11.2 Pantallas del MVP

| ID | Pantalla | Contenido (wireframe descrito) | Maqueta de origen | RF |
| --- | --- | --- | --- | --- |
| PT-01 | Ingreso | Usuario y contraseña con reCAPTCHA v3; cambio obligatorio de la contraseña temporal | - | RF-ACC-001, 006 |
| PT-02 | Inicio | Solicitudes por estado, cargas por vencer, alertas | - | RF-CAR-003; RF-REP-003 desde R2 |
| PT-03 | Usuarios | Grilla y formulario; perfiles y región | usuarios | RF-ACC-003 |
| PT-04 | Perfiles | Matriz módulo por CRUD con casillas | - | RF-ACC-004 |
| PT-05 | Catálogos | Lista de catálogos, grilla y edición | codigos contables, codigos fonasa, Prestaciones | RF-CAT-001 a 004 |
| PT-06 | Búsqueda de afiliados | Filtros arriba, grilla, exportar | - | RF-AFI-005 |
| PT-07 | Ficha de afiliado | Cabecera con RUT, estado y habilitación; pestañas personal, laboral, previsión y salud, cargas, aportes, historial | antecedente de afiliados y cargas | RF-AFI-001 a 004, RF-CAR-001, 002 |
| PT-08 | Cargas | Grilla con vigencia y estado | Listado de cargas | RF-CAR-001 a 003 |
| PT-09 | Solicitud de beneficio | Afiliado; datos de la solicitud; líneas con beneficiario, prestación, bonos y copago; cálculo y total | Solicitud de beneficio | RF-BEN-001, 002 |
| PT-10 | Bandeja de revisión | Solicitudes por estado y antigüedad; aprobar, rechazar, anular | control de beneficios | RF-BEN-003, 004 |
| PT-11 | Beneficios entregados | Filtros, totales y saldo por ítem | beneficios entregados, detalle, hoja de cálculo | RF-BEN-005 |
| PT-12 | Nóminas y egresos | Selección, autorización, archivo y resultado | egresos | RF-PAG-001 a 005 |
| PT-13 | Documentos | Comprobante y liquidación en PDF | comprobante, listado liquidación | RF-BEN-006 |
| PT-14 | Carga de archivos | Subir, validar, previsualizar errores, confirmar | - | RF-DES-001, RF-CAT-003 |
| PT-15 | Reportes | Selector, filtros, vista y exportación | Listados | RF-REP-001 |
| PT-16 | Consejo | Sesiones, asistencia, acta adjunta, acuerdos y sus enlaces | - | RF-CSJ-001, 002 |

Pantallas de fases siguientes \[SUGERIDO\]: portal del afiliado, préstamos y simulador, seguro, convenios, sala cuna y conciliación con dos grillas pareables. No hay maquetas de estas.

### 11.3 Reglas de interfaz \[SUGERIDO\]

- RUT con formato y validación del dígito al salir del campo.
- Campos obligatorios marcados y error junto al campo.
- Confirmación antes de anular, dar de baja, aprobar o enviar a pago.
- Estado visible con texto, no solo color.
- Toda grilla pagina, ordena, filtra y exporta.
- Operación completa con teclado en las pantallas de digitación.
- Solo se muestran acciones permitidas por el perfil.

## 12. Integraciones

En el MVP todo intercambio de datos de negocio es por archivos; los formatos exactos están pendientes (PA-11).

| ID | Contraparte | Sentido | Protocolo y formato | Datos mínimos | Fase |
| --- | --- | --- | --- | --- | --- |
| INT-01 | LDAP del Ministerio | Consulta | LDAPS \[SUGERIDO\] | Usuario y atributos de identidad | Posterior al MVP |
| INT-02 | ClaveÚnica | Autenticación | OpenID Connect sobre HTTPS | RUN y nombre | Posterior al MVP |
| INT-03 | Correo | Salida | SMTP con TLS \[SUGERIDO\] | Destinatario, asunto, cuerpo | MVP |
| INT-04 | Remuneraciones (descontados y no descontados) | Entrada | TXT o CSV | RUT, período, monto en UF | MVP |
| INT-05 | Banco (pagos) | Salida y entrada de resultado | Archivo en formato del banco | RUT, banco, cuenta, monto, referencia | MVP |
| INT-06 | UNR (descuentos) | Salida y entrada | Excel, CSV o TXT | RUT, concepto, monto, período | Fase 2 |
| INT-07 | Liquidaciones de sueldo | Entrada | Carga masiva o una a una | RUT, período, total haber, documento | Fase 2 |
| INT-08 | FirmaGob | Salida y retorno | API HTTPS del servicio | Documento y firmante | Fase 2 |
| INT-09 | Aseguradora | Salida | Archivo de primas | RUT, mes de ingreso, prima | Fase 2 |
| INT-10 | Banco (cartola) | Entrada | TXT con separador o Excel con totales | Fecha, glosa, monto, saldo | MVP para confirmar pagos; conciliación en fase 3 |
| INT-11 | Contabilidad SUSESO | Salida y carga de mayor | Por definir | Código contable, monto, fecha | Fase 3 |
| INT-12 | SIGFE | Consulta de ejecución | Archivo \[SUPUESTO\] por la regla de archivos | Compromisos y órdenes de compra | Fase 4 |
| INT-13 | Google reCAPTCHA v3 | Consulta | API HTTPS del servicio | Token de verificación y puntaje | MVP |
| INT-14 | API PDF del Mineduc (api-pdf) | Consulta | API REST HTTPS con JSON; plantillas HTML registradas por sistema y nombre | Sistema, nombre y versión de la plantilla y parámetros; devuelve el PDF | MVP (14-12-2026) |

Reglas comunes \[SUGERIDO\]: validar estructura antes de procesar, rechazar archivos repetidos, informar errores por fila, conservar el archivo original y registrar usuario y fecha. SIGPER no se integra: los datos de afiliados y cargas son independientes.

## 13. Reportes, consultas y exportaciones

Todos se exportan a Excel y CSV (RN-030) y se filtran según RN-031.

| ID | Reporte | Filtros principales | Fase |
| --- | --- | --- | --- |
| RP-01 | Beneficios entregados: detalle y planilla | Año, afiliado, región, nemónico, estado | MVP |
| RP-02 | Gasto, saldo y tope por beneficio y subsidio | Año, tipo, región | MVP |
| RP-03 | Subsidios por tipo: nacimiento, adopción, matrimonio, unión civil, educación, desgravamen, fallecimiento, ayudas médica, catastrófica y social, otros (PA-20) | Año, tipo | MVP |
| RP-04 | Liquidación y comprobante de beneficios | Solicitud, fecha | MVP |
| RP-05 | Egresos y depósitos no realizados | Fecha, estado | MVP |
| RP-06 | Afiliados y altas y bajas por motivo | Estado, institución, región, período | MVP |
| RP-07 | Cargas y su vigencia | Estado, vencimiento | MVP |
| RP-08 | Afiliados sin descuento de aporte | Período, institución | MVP |
| RP-09 | Gasto por dependencia | Año, unidad | MVP |
| RP-10 | Uso por tramo de edad y por sexo | Año, período | Fase 2 |
| RP-11 | Uso de beneficios, subsidios, préstamos y convenios: cantidad y monto | Período | Fase 2 y 3 |
| RP-12 | Préstamos vigentes, saldos y avales | Afiliado, estado | Fase 2 |
| RP-13 | Primas: con y sin descuento, con y sin pago | Mes, año | Fase 2 |
| RP-14 | SLA y carga de trabajo por funcionario y perfil | Período, tipo | Fase 2 |
| RP-15 | Convenios: evaluación y frecuencia de uso | Empresa, período | Fase 3 |
| RP-16 | Conciliados, no conciliados, saldos y cheques no cobrados | Año, mes, día | Fase 3 |
| RP-17 | Sala cuna: establecimientos, vencimientos a 1, 2 y 6 meses, postulaciones, rechazos y cupos | Región, comuna, fechas | Fase 4 |
| RP-18 | Ejecución presupuestaria y glosa 22.08.008 | Trimestre, región | Fase 4 |

&#91;SUGERIDO\] RP-19, MVP: inconsistencias de datos según las validaciones de la sección 10.9, con filtro por tipo y afiliado, para que Bienestar las corrija a medida que se identifican.

## 14. Migración y carga inicial

Se importan desde FileMaker 3.1 en formato DBF 5 años de historial, más las planillas Excel vigentes. Como cada base FileMaker contiene un solo año, se requiere una exportación por año, con sus catálogos y topes de ese año (PA-27).

&#91;SUPUESTO\] Los 5 años son 2023 a 2027. Los datos maestros, catálogos y saldos abiertos se migran aunque sean anteriores.

### 14.1 Orden de carga

1. Catálogos: territorio, unidades, AFP o IPS, salud, parentescos.
2. Nemónicos, beneficios, códigos contables, prestaciones y reglas.
3. Personas y afiliados.
4. Cargas.
5. Solicitudes, detalles y egresos.
6. Aportes y saldos abiertos (préstamos en la fase 2).

### 14.2 Tratamiento

| Problema | Tratamiento \[SUGERIDO\] |
| --- | --- |
| Nombres de campo limitados a 10 caracteres en DBF, con columnas repetidas | Diccionario de equivalencias por posición, aprobado |
| Textos limitados a 254 caracteres | Detectar truncamientos contra la pantalla de origen |
| Dos codificaciones: fonasa en Windows-1252 y otros archivos en CP850 | Declarar la codificación por archivo y convertir a UTF-8 |
| Filas vacías en afiliados y cargas | Excluir y contar en la cuadratura |
| RUT vacíos, inválidos o repetidos | Informe de excepciones para corrección por Bienestar |
| Cargas cuyo titular no existe | Informar; no se cargan sin resolver |
| Nombre completo en un solo campo | Separar con regla, conservar el original y revisar casos dudosos |
| La línea de beneficio identifica a la carga solo por nombre | Cruzar por RUT del titular y nombre; revisar los no encontrados |
| Fecha de nacimiento del afiliado como texto, años imposibles y "S/F/T" | Normalizar; lo no interpretable queda nulo y se informa |
| Calidad jurídica "Contrato", escalafón mal escrito y números en campos de texto | Tabla de equivalencias; "Contrato" pasa a Contrata |
| Parentesco vacío o escrito de varias formas | Unificar; vacío pasa a "Sin informar" |
| Sistema de salud y nemónicos escritos de varias formas | Unificar mayúsculas y errores de digitación |
| Catálogos de AFP y salud con valores vacíos o repetidos | Depurar con Bienestar y marcar inactivos |
| Coberturas repetidas para igual prestación y sistema | Resolver antes de cargar |
| Estados antiguos | Activo, Pasivo y Jubilado: afiliación Vigente. Renunciado y Fallecido: sin situación laboral |
| Afiliados a honorarios en el origen | Informar a Bienestar; no se cargan como vigentes (PA-21) |

### 14.3 Proceso y aceptación

- Carga a tablas temporales, validación, transformación y carga final, mediante procesos repetibles.
- Al menos dos ensayos antes del piloto con datos enmascarados.
- Cuadratura por año: cantidad de afiliados, cargas, solicitudes y suma de montos pagados.
- &#91;SUGERIDO\] Corte el 31-12-2027, FileMaker queda en solo lectura y plan de reversa documentado.
- Bienestar aprueba la cuadratura antes del 01-01-2028.

## 15. Plan de pruebas

Cada requerimiento funcional tiene una prueba de aceptación que ejecuta sus criterios Dado/Cuando/Entonces de la sección 6; su identificador es `PRB` seguido del código del requerimiento (por ejemplo, PRB-BEN-002 prueba RF-BEN-002).

### 15.1 Estrategia

| Nivel | Alcance | Herramienta o responsable | Criterio de salida |
| --- | --- | --- | --- |
| Unitarias | Reglas de negocio y cálculos | JUnit \[SUGERIDO\] | Cobertura de 80% en Sonar |
| Integración | Repositorios, migraciones e interfaces de módulos | Testcontainers con PostgreSQL 16 | Todas aprobadas en Jenkins |
| Arquitectura | Límites entre módulos | Verificación de Spring Modulith | Sin violaciones |
| Aceptación | Un caso por requerimiento | Equipo de Bienestar | Todos los M aprobados |
| Seguridad | Acceso por perfil y región, dependencias e imágenes | Dependency-Check, Trivy y revisión | Sin hallazgos bloqueantes (PA-26) |
| Rendimiento | RNF-001 a RNF-003 | \[SUGERIDO\] herramienta de carga | Metas cumplidas |
| Migración | Cuadratura de la sección 14.3 | Desarrollo y Bienestar | Cuadratura firmada |
| Piloto | UX/UI, funcionalidades y reglas, fines de 2027 | Equipo usuario | Sin defectos críticos abiertos \[SUGERIDO\] |

### 15.2 Casos clave

| ID | Caso | Resultado esperado | Requerimiento y regla |
| --- | --- | --- | --- |
| CP-01 | Persona a honorarios solicita afiliación | Rechazo del registro | RF-AFI-001, RN-002 |
| CP-02 | Beneficio médico en el mes de afiliación | No permitido | RF-BEN-001, RN-004 |
| CP-03 | Beneficio no médico antes de 6 meses | No permitido | RF-BEN-001, RN-004 |
| CP-04 | Afiliado con cuota impaga | No habilitado y sin beneficio | RF-AFI-003, RN-005 |
| CP-05 | Carga vencida a la fecha del gasto | Línea rechazada | RF-BEN-001, RN-006 |
| CP-06 | Copago 15.000, tope 5.000, 1 bono, 100% | Reembolso 5.000 | RF-BEN-002, RN-010 |
| CP-07 | Cambio de tope para el año siguiente | Solicitudes anteriores sin cambio | RF-CAT-004, RN-008 |
| CP-08 | Usuario aprueba su propio registro | Acción denegada | RF-BEN-003, RN-033 |
| CP-09 | Coordinación regional consulta otra región | Sin datos | RF-AFI-005, RN-028 |
| CP-10 | Egreso rechazado por el banco | Egreso fallido y solicitud pendiente de pago | RF-PAG-003 |
| CP-11 | Carga repetida del mismo archivo de aportes | Rechazo sin duplicar | RF-DES-001 |
| CP-12 | Segundo préstamo con 49% pagado | Rechazado | RF-PRE-002, RN-017 |
| CP-13 | Pareo N a N con neto distinto de cero | Rechazado | RF-CNB-002, RN-024 |
| CP-14 | Dos postulantes para el mismo niño | Segunda postulación rechazada | RF-SCJ-002, RN-027 |
| CP-15 | Tope anual 340.000, usados 300.000, copago 200.000 al 50% | Reembolso 40.000 | RF-BEN-002, RN-010 |
| CP-16 | Baja por renuncia sin resolución del Consejo | Rechazada; el afiliado sigue vigente | RF-AFI-004, RN-034 |
| CP-17 | Comprobante de egreso con debe distinto del haber | No se emite | RF-PAG-004, RN-038 |

## 16. Despliegue y operación

El despliegue usa imágenes de contenedor y Jenkins Freestyle, con aprobación de DevOps para producción. Producción corre en Kubernetes con Portainer (CLAUDE.md).

| Ambiente | Uso | Datos |
| --- | --- | --- |
| Desarrollo | Construcción | Ficticios |
| Pruebas | Integración, aceptación y ensayos de migración | Enmascarados |
| Piloto \[SUGERIDO\] | Validación de fines de 2027 | Copia migrada con acceso restringido |
| Producción | Operación desde el 01-01-2028 | Reales |

```mermaid
flowchart LR
  P[Probar] --> A[Analizar en Sonar] --> E[Escanear dependencias e imagen] --> T[Desplegar en pruebas] --> D{Aprobación DevOps} --> PR[Desplegar en producción]
```

- Reversa: volver a la imagen anterior; los cambios de base de datos deben ser compatibles con la versión previa.
- Migraciones de esquema solo con Flyway.
- Configuración y datos de la base de datos en un archivo .env que no se sube al repositorio. \[SUPUESTO\] En pruebas y producción los entrega Vault.
- Métricas en Prometheus; logs enviados por Grafana Alloy a Loki; tableros y alertas en Grafana.
- &#91;SUGERIDO\] Alertas por caída del servicio, errores 5xx, latencia, fallas de carga de archivos y de envío de correo.
- Los logs no contienen datos personales.

No cubierto: respaldo y recuperación (PA-17), proveedor de la infraestructura (PA-24), repositorio de artefactos y retención de logs (PA-26).

## 17. Riesgos, supuestos, restricciones y dependencias

Los mayores riesgos son las reglas de cálculo sin confirmar y la calidad de los datos de origen.

### 17.1 Riesgos

| ID | Riesgo | Prob. | Impacto | Mitigación \[SUGERIDO\] |
| --- | --- | --- | --- | --- |
| RG-01 | Reglamento, topes y tabla de nemónicos no entregados a tiempo | Alta | Alto | Pedirlos antes de construir CAT y BEN |
| RG-02 | Datos DBF incompletos, truncados o mal codificados | Alta | Alto | Perfilamiento temprano y dos ensayos |
| RG-03 | Formatos de archivos de banco y remuneraciones desconocidos | Media | Alto | Obtener muestras antes de PAG y DES |
| RG-04 | Tamaño del equipo de desarrollo sin definir (PA-01) | Media | Alto | Confirmar y ajustar el MVP |
| RG-05 | Ley 21.719 vigente desde el 15-10-2027, antes del piloto | Alta | Alto | Revisión jurídica en 2027 |
| RG-06 | Respaldo sin responsable | Media | Alto | Nombrarlo antes del piloto |
| RG-07 | Requerimientos de 2022 con cambios no registrados | Media | Medio | Validar por módulo con el equipo usuario |
| RG-08 | Alta de FirmaGob y, en fase posterior, de ClaveÚnica con plazos externos | Media | Medio | Iniciar trámites al comenzar el proyecto |
| RG-09 | Resistencia al cambio desde FileMaker | Media | Medio | Piloto y capacitación |

### 17.2 Supuestos principales

- El MVP incluye accesos, catálogos, afiliados, cargas, beneficios, pagos y carga de aportes.
- La fórmula de reembolso es la de RN-010.
- Cada proceso tiene su propia secuencia anual de folios.
- Los demás supuestos están marcados \[SUPUESTO\] donde se aplican.

### 17.3 Restricciones

- Java 21, Spring Boot 4.1, monolito modular y PostgreSQL 16.
- Inicio de uso el 01-01-2028, con piloto a fines de 2027.
- Integraciones por archivo en el MVP.
- Normativa de SUSESO, Contraloría, protección de datos y reglamento de Bienestar.

### 17.4 Dependencias

- Google reCAPTCHA, FirmaGob y servidor de correo; en fase posterior, directorio LDAP y ClaveÚnica.
- Archivos de remuneraciones de las cinco instituciones y del banco.
- Exportación DBF desde FileMaker.
- Definiciones del Consejo y del directorio de Bienestar.

## 18. Preguntas abiertas y decisiones pendientes

Al 12-12-2026 hay 22 asuntos resueltos (PA-04, PA-06, PA-18 y PA-30, y 18 el 12-12-2026). PA-26 y PA-28 están respondidas y esperan datos; siguen abiertas PA-07, PA-11, PA-12, PA-20 y PA-22, antes del MVP, y PA-13, PA-19 y PA-25, en la fase 2. Los asuntos abiertos marcados «Antes del MVP» impiden construir o aceptar parte de la primera entrega. La columna «Responde» es \[SUGERIDO\].

| ID | Pregunta | Responde | Plazo |
| --- | --- | --- | --- |
| PA-01 | ¿Cuál es el tamaño y la composición del equipo de desarrollo? **Estado:** Cerrada el 12-12-2026: dos desarrolladores, uno senior y uno junior | Jefatura del proyecto | Resuelta |
| PA-02 | ¿Los afiliados acceden en el MVP? Se asume portal en fase 2. **Estado:** Cerrada el 12-12-2026: el acceso de afiliados queda para la segunda fase | Jefatura de Bienestar | Resuelta |
| PA-03 | ¿Qué perfil corresponde a cada cargo, en especial a registro y validación? **Estado:** Cerrada el 12-12-2026: una jefatura valida el proceso, tres personas ingresan información y un apoyo asiste al equipo (cubre ausencias, corrige, busca, consulta y llama al afiliado). Perfiles definidos el 14-12-2026 en la sección 4: la jefatura es Jefatura de Bienestar, y las tres personas y el apoyo usan Beneficios | Jefatura de Bienestar | Resuelta |
| PA-04 | Resuelta: Thymeleaf con Bootstrap, según CLAUDE.md del proyecto | Arquitectura | Antes del MVP |
| PA-05 | ¿Qué documentos se firman con FirmaGob y quién firma cada uno? **Estado:** Cerrada el 12-12-2026: las resoluciones se firman con FirmaGob, la firma electrónica del Estado, y las firma la jefa de Bienestar | Jefatura de Bienestar | Resuelta |
| PA-06 | Resuelta para el MVP (10-12-2026): sin doble factor. Después del MVP: ¿qué perfiles lo usan, por qué canal y cómo se recupera el acceso? | Seguridad TI | Posterior al MVP |
| PA-07 | ¿Qué significan UNR, PSGS, PCGS, SERBIMA, el parentesco "Duplo" y los códigos 0, 1, 2, 3 y 5 de IND\_TIT, y dónde se registran? **Estado:** Revisada el 12-12-2026: UNR es la Unidad Nacional de Remuneraciones, que paga las remuneraciones, envía las planillas de descuento de los afiliados y recibe la nómina de afiliados a descontar. SERBIMA es el servicio de bienestar del magisterio (docentes), de los años 2000; probablemente ya no funciona. PSGS, PCGS, el parentesco «Duplo» y los códigos 0, 1, 2, 3 y 5 de IND\_TIT quedan pendientes: Mauricio subirá los códigos más adelante | Jefatura de Bienestar | Antes del MVP |
| PA-08 | ¿Cuáles son las definiciones formales de afiliado, beneficio y subsidio? **Estado:** Cerrada el 12-12-2026: las definiciones formales de afiliado, beneficio y subsidio están en el Documento de beneficios de afiliados, que se convertirá en una tabla paramétrica donde esos datos se registran cada año | Jefatura de Bienestar | Resuelta |
| PA-09 | Reglamento y topes vigentes; exportación completa de nemónicos (llegó 1 registro); confirmar el tope anual por afiliado; revisar coberturas con el código contable del otro sistema de salud. **Estado:** Cerrada el 12-12-2026: Mauricio tiene el reglamento con los topes vigentes; el único registro de la exportación de nemónicos fue un error en la carga de datos; el tope anual por afiliado se mantiene, es variable y lo define el consejo o el directorio de Bienestar; y se mantiene la codificación contable del otro sistema de salud para revisar coberturas | Jefatura de beneficios | Resuelta |
| PA-10 | ¿Cuándo un beneficio es duplicado? Los DBF muestran 19 casos de igual gasto en solicitudes distintas. **Estado:** Cerrada el 12-12-2026: un afiliado puede pedir N beneficios, el total no puede superar el tope anual, y no se pueden repetir las boletas (la misma boleta en dos solicitudes es duplicado) | Jefatura de beneficios | Resuelta |
| PA-11 | Formatos y muestras de UNR, banco, cartola, aportes, prestaciones, SIGFE y SUSESO. **Estado:** Revisada el 12-12-2026: Mauricio conseguirá el formato y una muestra de los archivos de banco, aportes y prestaciones. Queda pendiente de esa entrega. Lo que ya se sabe: el listado de transferencias al banco lleva al menos el RUT del afiliado, la cuenta corriente, el tipo de cuenta y el monto a transferir | Jefatura de finanzas | Antes del MVP (banco, aportes, prestaciones) |
| PA-12 | ¿Cuáles son los montos de aportes en UF y prima? (La cuota social es variable y la calcula remuneraciones, RN-041). **Estado:** El 12-12-2026 Mauricio la dejó para revisarla el lunes 14-12-2026 | Jefatura de finanzas | Antes del MVP |
| PA-13 | Valores de alcance líquido, método de amortización y si Consejo y directorio son el mismo órgano. **Estado:** El 12-12-2026 quedó marcada para la fase 2 | Consejo | Fase 2 |
| PA-14 | ¿Cómo se calcula el aporte de jardín infantil? **Estado:** Cerrada el 12-12-2026: el aporte de jardín infantil es un monto definido en el documento del directorio de Bienestar (el mismo de PA-08), que pasará a la tabla paramétrica anual | Jefatura de Bienestar | Resuelta |
| PA-15 | ¿Cuáles son las metas de SLA por actividad? **Estado:** Cerrada el 12-12-2026: los plazos de atención son variables y quedan en el módulo de configuración de parámetros que define el Consejo, que administra todos esos valores | Jefatura de beneficios | Resuelta |
| PA-16 | ¿Se aceptan las metas no funcionales \[SUGERIDO\]? **Estado:** Cerrada el 12-12-2026: se aceptan las metas sugeridas | Jefatura del proyecto | Resuelta |
| PA-17 | ¿Quién responde por respaldo y recuperación y con qué objetivos? **Estado:** Cerrada el 12-12-2026: la base de datos se respalda todos los días y el sistema se debe recuperar en 24 horas laborales. No se nombró un responsable; la infraestructura la provee TI del Ministerio (PA-24) | TI | Resuelta |
| PA-18 | Resuelta: folios secuenciales y anuales, con un contador independiente por proceso | Jefatura de finanzas | Cerrada |
| PA-19 | ¿Primas, traspasos y reportes del seguro siguen en este sistema? **Estado:** El 12-12-2026 quedó marcada para la fase 2 | Jefatura de finanzas | Fase 2 |
| PA-20 | ¿Cuáles beneficios son médicos y qué código tiene cada subsidio, incluido nacimiento? **Estado:** Revisada el 12-12-2026: qué beneficios son médicos y el código de cada subsidio, incluido nacimiento, están en una tabla que Mauricio va a entregar. Queda pendiente de esa entrega | Jefatura de beneficios | Antes del MVP |
| PA-21 | ¿Qué se hace con afiliados a honorarios presentes en los datos de origen y sus saldos? **Estado:** Cerrada el 12-12-2026: los afiliados a honorarios y sus saldos no se migran | Jefatura de Bienestar | Resuelta |
| PA-22 | ¿Se valida la institución como agrupación de unidades? El archivo de afiliados no la trae: ¿cómo se deduce y cuál de sus dos códigos de dependencia es la unidad? **Estado:** Revisada el 12-12-2026: la institución de los afiliados se agregará en la tabla de instituciones de beneficios. Cuál de los dos códigos de dependencia es la unidad queda pendiente: Mauricio subirá los códigos más adelante | Jefatura de Bienestar | Antes del MVP |
| PA-23 | ¿Se validan los catálogos de estados propuestos? **Estado:** Cerrada el 12-12-2026. Solicitud: Recepcionado, En revisión, Aprobado, Rechazado, Enviado al banco (nuevo, antes de Pagado), Pagado, Rechazado por el banco (nuevo, alternativa a Pagado cuando el archivo de confirmación del banco no trae el RUT y la cuenta de transferencia) y Anulado. Sin cambios: estado de afiliación (Vigente, Renunciado, Fallecido), situación laboral (Activo, Pasivo, Jubilado; el 12-12 quedó que Pasivo y Jubilado son lo mismo y se unifican), marcas moroso y habilitado, y motivos de baja. Cargas: Pendiente de certificado, Aprobada y Rechazada, más la vigencia; se exige subir un certificado o documento que acredite que la persona es carga | Jefatura de Bienestar | Resuelta |
| PA-24 | ¿Quién provee la infraestructura? El despliegue es en Kubernetes con Portainer (CLAUDE.md). **Estado:** Cerrada el 12-12-2026: hay tres ambientes, desarrollo, QA y operaciones, y los provee TI del Ministerio en su propio data center | TI | Resuelta |
| PA-25 | Los montos vienen de cargas de remuneraciones: ¿con qué frecuencia y formato, de qué instituciones, a qué mes corresponden los actuales y se necesita la carga en el MVP? **Estado:** El 12-12-2026 quedó marcada para la fase 2 | Jefatura de finanzas | Fase 2 |
| PA-26 | Repositorio de artefactos y retención de logs. **Estado:** Respondida el 12-12-2026: el despliegue se hace con Jenkins, el pipeline pasa por Sonar, validación de código y análisis de vulnerabilidades, y la imagen queda en un registro de imágenes para el despliegue; los logs se conservan un mes. Solo falta que Mauricio confirme el nombre del registro de imágenes y suba el log de Jenkins con los pasos del pipeline | DevOps | Antes del MVP |
| PA-27 | ¿Existen copias de la base FileMaker o planillas de cada año anterior (2023 a 2025) para migrar el historial? **Estado:** Cerrada el 12-12-2026: los datos de FileMaker y de las planillas 2023 a 2025 sí se migran al sistema nuevo | Jefatura de Bienestar | Resuelta |
| PA-28 | En el comprobante de egreso: ¿cuándo se usa la cuenta 11010201 (banco, cheque) y cuándo la 21090001 (valores por depositar)? ¿La observación bajo el nombre es propia de cada beneficio o un texto fijo? ¿La recepción conforme se exige también en los depósitos? **Estado:** Respondida el 12-12-2026: las cuentas contables se dividen en dos grupos, un código para afiliados de Isapre y otro para FONASA, y ya están asociadas a los nemónicos, que las clasifican según Isapre o FONASA; la observación bajo el nombre es un texto fijo; en los depósitos no se exige recepción conforme, basta con el archivo del banco que confirma la transferencia. Pendiente: que Mauricio cargue las cuentas contables con los datos exactos | Contabilidad | Antes de construir PAG |
| PA-29 | El ingreso quedó resuelto el 10-12-2026: usuario y contraseña propios en el MVP. Falta decidir: CLAUDE.md propone WCAG 2.2 AA y Google Analytics; este DRS indica WCAG 2.1 AA y no incluye analítica. ¿Cuál rige? **Estado:** Cerrada el 12-12-2026: rige lo decidido en D-4, WCAG 2.2 AA y sin Google Analytics | Arquitectura y Seguridad TI | Resuelta |
| PA-30 | Resuelta el 10-12-2026: contraseñas del MVP según RN-047 | Seguridad TI y Jefatura de Bienestar | Resuelta |
| PA-31 | Cargos de cuota social (origen, frecuencia, monto y regularización resueltos en RN-041 y RN-042): ¿el archivo de no descontados informa el monto?, ¿existen descuentos parciales?, ¿el monto viene en UF o en pesos?, ¿cómo se generan los cargos de jubilados y pasivos?, ¿cómo se separa el aporte institucional del aporte del afiliado? **Estado:** Cerrada el 12-12-2026: el archivo de no descontados no informa el monto; no hay descuentos parciales, la cuota social se descuenta toda o nada, y si se acumulan varias cuotas deben pagarse todas juntas; la cuota es en pesos; si el afiliado no paga, no se le pueden dar nuevos beneficios hasta que pague; los jubilados y pasivos pagan la cuota con una transferencia al banco o con un pago manual directo en la oficina de Finanzas; el aporte institucional y el del afiliado se separan solo a nivel de cuenta contable | Jefatura de Bienestar y Contabilidad | Resuelta |
| PA-32 | Pagos: ¿qué perfiles del sistema usan Beneficios, Finanzas y el jefe de finanzas?, ¿se exige doble aprobación y aviso al afiliado cuando cambia su cuenta? **Estado:** Cerrada el 12-12-2026: la jefa de Bienestar puede aprobar y generar beneficios, y cancelarlos o eliminarlos; el perfil Finanzas puede generar pagos; el jefe de Finanzas puede enviar al banco el listado de transferencias electrónicas, que lleva al menos el RUT del afiliado, la cuenta corriente, el tipo de cuenta y el monto a transferir; el perfil Beneficios puede crear, modificar y aprobar solicitudes; los pagos requieren doble aprobación. La cuenta de transferencia queda en el perfil del afiliado: en el MVP se hace una carga masiva de las cuentas, la unidad de Finanzas puede actualizarlas, y el registro por el propio afiliado queda para cuando los afiliados entren al sistema (fase 2). Debe existir un log de todas las modificaciones que hace cualquier perfil, incluido el afiliado; el DRS ya lo cubre con RF-ACC-005, RNF-008 y la tabla auditoria.evento. Todo cambio de la cuenta de transferencia se notifica al afiliado, también cuando lo hace el propio afiliado (para que se entere a tiempo si no fue él), y en ese caso se avisa además a Finanzas | Jefatura de Bienestar y Jefatura de finanzas | Resuelta |

## 19. Matriz de trazabilidad

Los 58 requerimientos funcionales tienen módulo, tablas, prueba y release (R1 es el MVP; ver sección 20).

| Requerimiento | Módulo | Tablas principales | Prueba | Release |
| --- | --- | --- | --- | --- |
| RF-ACC-001 | acceso | usuario, usuario\_perfil | PRB-ACC-001 | R1 |
| RF-ACC-002 | acceso (starter 2FA) | usuario | PRB-ACC-002 | Posterior al MVP |
| RF-ACC-003 | acceso | usuario, usuario\_perfil | PRB-ACC-003 | R1 |
| RF-ACC-004 | acceso | perfil, modulo, perfil\_permiso | PRB-ACC-004 | R1 |
| RF-ACC-005 | auditoria | evento | PRB-ACC-005 | R1 |
| RF-ACC-006 | acceso | usuario | PRB-ACC-006 | R1 |
| RF-CAT-001 | catalogo | region, provincia, comuna, institucion, unidad, programa, institucion\_previsional, institucion\_salud, parentesco | PRB-CAT-001 | R1 |
| RF-CAT-002 | catalogo | nemonico, beneficio, codigo\_contable, beneficio\_regla\_cuenta | PRB-CAT-002 | R1 |
| RF-CAT-003 | catalogo | prestacion, cobertura | PRB-CAT-003 | R1 |
| RF-CAT-004 | catalogo | beneficio\_regla, parametro, proceso\_anual, folio\_secuencia | PRB-CAT-004 | R1 |
| RF-CSJ-001 | consejo | sesion, documento | PRB-CSJ-001 | R1 |
| RF-CSJ-002 | consejo | acuerdo, beneficio\_regla, parametro, solicitud\_incorporacion, desafiliacion | PRB-CSJ-002 | R1 |
| RF-AFI-001 | afiliado | solicitud\_incorporacion, persona | PRB-AFI-001 | R1 |
| RF-AFI-002 | afiliado | afiliado, persona, direccion, contacto, cuenta\_bancaria | PRB-AFI-002 | R1 |
| RF-AFI-003 | afiliado | afiliado, estado\_historial | PRB-AFI-003 | R1 |
| RF-AFI-004 | afiliado | desafiliacion, estado\_historial, documento | PRB-AFI-004 | R1 |
| RF-AFI-005 | afiliado | afiliado, persona, unidad | PRB-AFI-005 | R1 |
| RF-AFI-006 | afiliado | cuenta\_bancaria | PRB-AFI-006 | R1 |
| RF-CAR-001 | afiliado | beneficiario, prorroga, persona, documento | PRB-CAR-001 | R1 |
| RF-CAR-002 | afiliado | beneficiario | PRB-CAR-002 | R1 |
| RF-CAR-003 | afiliado, notificacion | beneficiario, notificacion | PRB-CAR-003 | R1 |
| RF-BEN-001 | beneficio | solicitud, solicitud\_detalle, documento | PRB-BEN-001 | R1 |
| RF-BEN-002 | beneficio | solicitud\_detalle, beneficio\_regla, cobertura | PRB-BEN-002 | R1 |
| RF-BEN-003 | beneficio | solicitud, solicitud\_historial | PRB-BEN-003 | R1 |
| RF-BEN-004 | beneficio | solicitud, solicitud\_historial | PRB-BEN-004 | R1 |
| RF-BEN-005 | beneficio | solicitud, solicitud\_detalle | PRB-BEN-005 | R1 |
| RF-BEN-006 | beneficio, documento | solicitud, documento | PRB-BEN-006 | R1 |
| RF-PAG-001 | pago | nomina, egreso | PRB-PAG-001 | R1 |
| RF-PAG-002 | pago | nomina, egreso, cuenta\_bancaria | PRB-PAG-002 | R1 |
| RF-PAG-003 | pago | egreso | PRB-PAG-003 | R1 |
| RF-PAG-004 | pago | egreso, egreso\_detalle | PRB-PAG-004 | R1 |
| RF-PAG-005 | pago | nomina, egreso | PRB-PAG-005 | R1 |
| RF-DES-001 | descuento | carga\_archivo, aporte | PRB-DES-001 | R1 |
| RF-DES-002 | descuento | descuento | PRB-DES-002 | R2 |
| RF-DES-003 | descuento | descuento, carga\_archivo | PRB-DES-003 | R2 |
| RF-DES-004 | descuento | liquidacion, carga\_archivo | PRB-DES-004 | R2 |
| RF-PRE-001 | prestamo | parametro | PRB-PRE-001 | R2 |
| RF-PRE-002 | prestamo | prestamo, prestamo\_aval, liquidacion | PRB-PRE-002 | R2 |
| RF-PRE-003 | prestamo | prestamo, cuota, egreso, descuento | PRB-PRE-003 | R2 |
| RF-PRE-004 | prestamo, documento | prestamo, cuota, certificado | PRB-PRE-004 | R2 |
| RF-SEG-001 | seguro | aseguradora, poliza | PRB-SEG-001 | R2 |
| RF-SEG-002 | seguro | prima | PRB-SEG-002 | R2 |
| RF-POR-001 | API del portal | afiliado, beneficiario, solicitud, aporte | PRB-POR-001 | R2 |
| RF-POR-002 | API del portal | solicitud, documento | PRB-POR-002 | R2 |
| RF-CER-001 | documento | certificado, documento | PRB-CER-001 | R2 |
| RF-CER-002 | documento | certificado | PRB-CER-002 | R2 |
| RF-CON-001 | convenio | empresa, convenio | PRB-CON-001 | R3 |
| RF-CON-002 | convenio | convenio\_solicitud, factura, factura\_detalle, descuento | PRB-CON-002 | R3 |
| RF-CNB-001 | conciliacion | movimiento, saldo\_periodo | PRB-CNB-001 | R3 |
| RF-CNB-002 | conciliacion | movimiento, pareo | PRB-CNB-002 | R3 |
| RF-CNB-003 | conciliacion | pareo, movimiento, codigo\_contable | PRB-CNB-003 | R3 |
| RF-SCJ-001 | salacuna | establecimiento, convenio, cupo | PRB-SCJ-001 | R4 |
| RF-SCJ-002 | salacuna | postulacion, postulacion\_ingreso | PRB-SCJ-002 | R4 |
| RF-SCJ-003 | salacuna | postulacion, cupo | PRB-SCJ-003 | R4 |
| RF-SCJ-004 | salacuna | presupuesto, gasto, egreso | PRB-SCJ-004 | R4 |
| RF-REP-001 | reporte | consultas de solo lectura | PRB-REP-001 | R1 parcial, R2 a R4 |
| RF-REP-002 | reporte | solicitud\_historial | PRB-REP-002 | R2 |
| RF-REP-003 | reporte, notificacion | alerta, notificacion | PRB-REP-003 | R2 |

## 20. Plan de entrega por fases

El MVP (R1) se pilotea a fines de 2027 y entra en uso el 01-01-2028. El contenido de R2 a R4 es \[SUPUESTO\] y sus fechas no están definidas.

| Release | Contenido | Hito |
| --- | --- | --- |
| R1 (MVP) | ACC, CAT, CSJ, AFI, CAR, BEN, PAG, carga de aportes, reportes básicos y migración | Piloto fines de 2027; producción 01-01-2028 |
| R2 | Descuentos completos, préstamos, seguro, portal, certificados y firma, SLA y alertas | Por definir |
| R3 | Convenios, conciliación y contabilidad | Por definir |
| R4 | Sala cuna y jardín infantil | Por definir |
| Segunda parte | Finanzas, contabilidad y continuidad del negocio en detalle (AUD-10 a AUD-17); modelo de datos y reglas de proceso (AUD-24 a AUD-27, Anexo E) | Por definir |

### 20.1 Etapas del MVP \[SUGERIDO\]

| Etapa | Período | Entregable |
| --- | --- | --- |
| E0 Definiciones | enero a febrero 2027 | Preguntas «Antes del MVP» resueltas y modelo de datos aprobado |
| E1 Base | marzo a abril 2027 | Pipeline (sin doble factor en el MVP), ACC, CAT y CSJ |
| E2 Afiliados | mayo a junio 2027 | AFI, CAR y primer ensayo de migración |
| E3 Beneficios | julio a agosto 2027 | BEN |
| E4 Pagos y aportes | septiembre a octubre 2027 | PAG, carga de aportes, reportes y segundo ensayo |
| E5 Piloto | noviembre a diciembre 2027 | Validación, capacitación y corte |

Estas fechas deben revisarse cuando se conozca el equipo de desarrollo (PA-01).

## Anexo A. Hallazgos sobre los insumos

Las 13 contradicciones detectadas fueron respondidas el 10-12-2026; quedan vacíos de información que se siguen en la sección 18.

### A.1 Contradicciones y resolución

| ID | Contradicción | Resolución |
| --- | --- | --- |
| H-01 | El Anexo 6 del RFI indica JDK 1.8 y Spring Boot 2.3.3 | Java 21 y Spring Boot 4.1 lo reemplazan |
| H-02 | Logstash y Kibana frente a Prometheus, Loki y Grafana | Prometheus, Loki y Grafana |
| H-03 | Mecanismos de autenticación distintos | Usuario y contraseña en el MVP; LDAP y ClaveÚnica después; doble factor posterior al MVP; FirmaGob para firmar |
| H-04 | Altas y bajas del seguro | Se hacen en el portal del seguro |
| H-05 | Estados de solicitud distintos | Catálogo único (valores por validar, PA-23) |
| H-06 | Estados del afiliado mezclados | Separados en atributos (PA-23, PA-07) |
| H-07 | Honorarios incluidos y excluidos | Excluidos |
| H-08 | «Dependencia» como institución o unidad | Se registran códigos de unidad (PA-22) |
| H-09 | Previsión y salud mezcladas | Separadas |
| H-10 | Dos o tres avales | Dos |
| H-11 | 24 meses frente a 25 meses y un día | 24 meses |
| H-12 | CMEDI 50% con filas al 100% | CMEDI es un nemónico que agrupa beneficios; falta la tabla (PA-09) |
| H-13 | Sistema actual descrito de dos formas | FileMaker 3.1 y Excel |

### A.2 Duplicados

- Sistema de bienestar 4 y Anexo 4; versión 3 y lluvia de ideas.
- Diagrama General.docx, subido dos veces, y Anexo 5.
- Reglas y reportes repetidos dentro de los requerimientos.

### A.3 Insumos no recibidos

Reglamento de Bienestar, estructura de la base FileMaker, formatos de intercambio y modelos de certificados. De los archivos .bpm se leyeron actividades, carriles y fases, no la disposición gráfica.

### A.4 Archivos DBF recibidos el 10-12-2026

| Archivo | Registros | Observación |
| --- | --- | --- |
| Afiliados | 6.951 | 167 filas sin nombre ni RUT. 2.725 vigentes (Activo, Pasivo o Jubilado), 3.846 renunciados, 203 fallecidos y 177 sin estado. 13 RUT inválidos y 2 repetidos. Sin columna de institución identificable |
| cargas | 11.363 | 10.842 con datos; incluye al titular como carga. 174 RUT de titular con dígito inválido, 286 con formato erróneo y 118 filas sin afiliado |
| Beneficios\_todos | 2.568 | Coberturas por prestación y sistema de salud |
| fonasa | 1.050 | Prestaciones: 1.010 Fonasa y 40 propias de Bienestar |
| codigos\_contables | 88 | 52 nemónicos con porcentaje, tope y código contable |
| Prestaciones | 1.147 | No es un catálogo: son líneas de beneficios solicitados, casi todas de 2026 y de ATODO y EDUCA |
| isapre | 34 | Incluye Fonasa, vacíos y nombres repetidos |
| AFP | 12 | Sin códigos; incluye cajas que en los afiliados figuran mayormente como régimen INP |
| nemonicos | 1 | Exportación incompleta |

En las líneas con regla identificable (1.109), la fórmula sin saldo anual reproduce 1.095 montos. Otros 11 casos de ATODO completan exactamente 340.000 en el año por afiliado, y 3 quedan sin explicar.

De 1.113 líneas de beneficios con RUT, 1.067 coinciden por nombre exacto con una carga del titular y 24 con el propio titular.

Faltan: egresos, aportes y el historial completo de beneficios de 5 años.

## Anexo B. Autorrevisión

El documento tiene las 20 secciones pedidas y la trazabilidad funcional cierra, pero todavía no permite construir todo sin más reuniones: faltan definiciones de negocio.

### B.1 Comprobaciones

| Comprobación | Resultado |
| --- | --- |
| Requerimientos de la sección 6 presentes en la matriz | 58 de 58 |
| Reglas RN citadas por algún requerimiento | 48 de 48 |
| Preguntas PA citadas y definidas en la sección 18 | Sin referencias huérfanas |
| Claves foráneas del diccionario apuntan a tablas definidas | Sin faltantes |
| Tablas de la matriz definidas en el diccionario | Sin faltantes |

Corregido durante la revisión: dependencia del módulo conciliacion hacia catalogo, requerimiento de la pantalla de inicio, identificador de las pruebas y trazado de la tabla prorroga.

No se probaron las migraciones ni las restricciones del modelo en una base de datos, porque el SQL se generará una vez aprobado el modelo.

### B.2 Brechas restantes

| Brecha | Efecto | Seguimiento |
| --- | --- | --- |
| Sin reglamento, topes ni tabla de nemónicos | Reglas deducidas de datos parciales; falta confirmarlas | PA-09, PA-20 |
| Sin formatos de banco, aportes y prestaciones | Pagos y cargas sin especificación completa | PA-11 |
| Metas no funcionales y de objetivos propuestas, no validadas | Sin criterio de aceptación firme | PA-16 |
| Equipo de desarrollo e infraestructura sin definir | El calendario es tentativo | PA-01, PA-24 |
| Gestión de contraseñas, accesibilidad y analítica sin definir | El diseño de ingreso puede cambiar | PA-29 |
| Requerimientos no funcionales fuera de la matriz | Se verifican con el método indicado en la sección 7 | Agregar casos al plan de pruebas |
| Reportes RP-06 y RP-08 marcados MVP, fuera del texto de prioridad M de RF-REP-001 | Posible diferencia de alcance | Validar en el MVP |
| Fases 2 a 4 con menor detalle y sin maquetas | Requieren levantamiento antes de construir | Antes de cada release |
| Respaldo y recuperación sin responsable | Riesgo para producción | PA-17 |

## Anexo C. Correspondencia de campos DBF

Los nombres de origen aparecen truncados a 10 caracteres, como los entrega el formato DBF. Las equivalencias deducidas del nombre y del contenido son \[SUPUESTO\].

### C.1 Afiliados

| Campo de origen | Destino |
| --- | --- |
| NOMBRE, RUT, SEXO, FECHA\_DE\_N | persona: nombre\_origen, nombres, apellidos, rut, sexo, fecha\_nacimiento |
| DOMICILIO\_, COMUNA\_PAR, TELEFONO\_P | persona.direccion PARTICULAR |
| DIRECCION\_, TELEFONO\_L (con datos) | persona.direccion LABORAL |
| ESTDO\_DE\_A | estado\_afiliacion y situacion\_laboral |
| TIPO\_CONTR, ESCALAFON, GRADO, ASIGNACION, DESATACADO, ESATDO\_CIV | calidad\_juridica, escalafon, grado, asignacion\_profesional, destacado\_en, estado\_civil |
| ROL\_MINEDU | rol\_mineduc; también contiene textos como CULTURA o JUBILADO |
| CODIGO\_DEP, DEPENDENCI | unidad\_id; falta definir cuál prevalece (PA-22) |
| REGIMEN\_PR, NOMBRE\_PRE, COD\_AFP | institucion\_previsional |
| SISTEMA\_DE, NOMBRE\_SAL, COD\_ISAPRE | institucion\_salud |
| FECHA\_INGR | fecha\_ingreso\_institucion |
| FECHA\_RECE, FECHA\_DEL\_, RESOLUCION, FECHA\_ACEP, FECHA\_PRIM | solicitud\_incorporacion; FECHA\_DEL\_ es la fecha del consejo (fecha\_consejo); fecha\_afiliacion desde FECHA\_ACEP |
| COTIZACION, IMPONIBLE, TOTAL\_HABE | descuento.liquidacion: cotizacion, imponible, total\_haber. Provienen de cargas de remuneraciones; falta el mes (PA-25) |
| SUB\_ROL | sub\_rol: identificador de remuneraciones |
| IND\_TIT | indicador\_titulo: título profesional. Trae los códigos 0, 1, 2, 3 y 5 (PA-07) |
| PROGRAMA | programa\_id: programa presupuestario o centro de costo |
| GARGAS, GARGAS\_SIN (son «cargas») | descuento.liquidacion: cantidad\_cargas y cargas\_sin (sin cargas). Un valor no numérico queda nulo y se informa |
| SERBIMA | serbima: Sí o No, en 303 filas. Se conserva; falta su significado (PA-07) |
| FOLIO | fecha\_renuncia: en FileMaker este campo se usó para la fecha de renuncia, no como folio. Se normalizan los distintos formatos de fecha; lo no interpretable queda nulo y se informa, igual que las fechas en afiliados vigentes |
| ULTIMA\_FEC | actualizado\_en |
| REGION, PROVINCIA | Se derivan de la comuna |

### C.2 Cargas

| Campo de origen | Destino |
| --- | --- |
| RUT | beneficiario.afiliado\_id |
| RUT\_CARGA, NOMBRE, FECHA\_NACI, SEXO | persona |
| PARENTESCO, REX, FECHA\_INIC, FECHA\_TERM | beneficiario: parentesco\_id, rex, fecha\_inicio, fecha\_termino |
| AFILIADO\_\* | No se migran: copian datos del titular |

### C.3 No se migran

No se migran las columnas vacías, calculadas o de uso interno de FileMaker: APELLIDO\_P, APELLIDO\_M, NOMBRE\_COR, COMUNA\_LAB, SALDO, TOTAL\_SOLI, SUMA\_DE\_PR, DEPOSITOS\_, ALERTA\_200, ALERTA\_EST, TOTAL\_AFIL, ENLACE, ACTUALIZAD y TELEFONO\_L sin datos.

## Anexo D. Auditoría del DRS: elementos no considerados

**Dictamen:** el DRS no está en condiciones de aprobarse como línea base, y el modelo de datos de la sección 10 requiere ajustes antes de generar el SQL. La trazabilidad interna es correcta, pero faltan obligaciones del reglamento general de los Servicios de Bienestar, controles sobre el dinero y la operación contable posterior al 01-01-2028.

### D.1 Alcance y método

Revisión con criterio de auditor especialista, realizada por Claude, sobre la revisión del documento del 10-12-2026, contrastada con las fuentes de D.9. No es una auditoría independiente (el revisor también redactó el DRS) ni un informe jurídico. No se probó software ni base de datos, ni se revisó el reglamento particular de este Servicio, que no se ha recibido. Las recomendaciones son \[SUGERIDO\]; solo las marcadas como «Incorporado» se han llevado a las secciones 1 a 20.

Prioridad: **Crítica**, resolver antes de aprobar el modelo; **Alta**, antes de construir el módulo afectado; **Media**, antes del piloto.

### D.2 Cumplimiento del reglamento de Bienestar (DS 28 y Compendio SUSESO)

| ID | Elemento no considerado | Riesgo | Recomendación | Prioridad |
| --- | --- | --- | --- | --- |
| AUD-01 | Caducidad del derecho a pedir un beneficio: 10 meses desde el hecho, o un plazo menor del reglamento particular, no inferior a 6 | Pagos improcedentes y observaciones del fiscalizador | Regla nueva, plazo parametrizado y bloqueo al registrar | Crítica |
| AUD-02 | El ex afiliado puede cobrar hechos ocurridos durante su afiliación. RN-003 y RF-BEN-001 lo impiden | Denegación de un derecho | Evaluar vigencia y habilitación a la fecha del hecho, no a la del registro | Crítica |
| AUD-03 | Incorporación y desafiliación voluntarias se piden por escrito y las resuelve el Consejo. La baja no tiene resolución; tampoco hay regla de no devolución de aportes | Bajas sin acto que las respalde | Incorporado: RF-AFI-004, RN-034, RN-035, tabla desafiliacion y CP-16 | Alta |
| AUD-04 | Consejo Administrativo: sesiones, quórum, acuerdos y actas | Topes, tasas y rechazos sin respaldo trazable | Incorporado: módulo CSJ, RF-CSJ-001 y 002, RN-036, RN-037 y tablas sesion y acuerdo | Alta |
| AUD-05 | Sanciones: suspensión de beneficios hasta 6 meses, expulsión con descargos y devolución reajustada de lo obtenido con documentos falsos | Beneficios a personas sancionadas y dineros no recuperados | Estado de suspensión, proceso sancionatorio y cuenta por cobrar | Alta |
| AUD-06 | Reclamación del afiliado ante un rechazo | Reclamos fuera del sistema y sin plazo | Estado de reclamación, plazos, resolutor y respuesta | Alta |
| AUD-07 | Subsidios con cupos: publicación 30 días antes, asignación por el Consejo, reclamos en 6 días hábiles y resolución en 10 | Proceso no soportado | Confirmar si este Servicio los otorga y, si es así, modelar postulación y selección | Media |
| AUD-08 | Derecho del afiliado a pedir copia de sus documentos y resoluciones; en el MVP no hay portal | Incumplimiento y carga manual | Reporte de expediente completo por afiliado en el MVP | Media |
| AUD-09 | Quienes manejan fondos deben rendir caución; las cuentas bancarias y sus giradores se fijan en el reglamento | Autorizaciones por personas no habilitadas | Registrar giradores, vigencia de caución y bloquear la autorización si venció | Alta |

### D.3 Finanzas, contabilidad y continuidad del negocio

**Exclusión:** los hallazgos AUD-10 a AUD-17 quedan para una segunda parte. Su detalle está en el Anexo E, sección E.1.

### D.4 Control interno y riesgo de fraude

| ID | Elemento no considerado | Riesgo | Recomendación | Prioridad |
| --- | --- | --- | --- | --- |
| AUD-18 | Conflicto de interés: un usuario interno puede aprobar o pagar su propio beneficio o el de sus cargas si otro lo registró | Autobeneficio | Prohibir actuar sobre registros propios o de parientes declarados | Crítica |
| AUD-19 | Cambio de cuenta bancaria sin verificación | Desvío de pagos | Parcial (10-12-2026): la cuenta la aprueba el jefe de finanzas antes de pagar (RN-040, RN-046) y se avisa el depósito (RN-044). Faltan la doble aprobación, el aviso al cambiar la cuenta y el reporte de cambios previos a cada nómina (PA-32) | Crítica |
| AUD-20 | Segregación solo \[SUGERIDO\]. El Administrador crea usuarios y perfiles y modifica afiliados; el Contador tiene Eliminar pese a RN-032 | Un solo usuario puede completar una operación indebida | Hacer obligatoria RN-033, matriz de incompatibilidades y quitar Eliminar en pagos y descuentos | Crítica |
| AUD-21 | Integridad del archivo bancario después de generado | Alteración de montos o cuentas | Huella del archivo, registro de descargas y cuadratura con el banco | Alta |
| AUD-22 | Documento de gasto: fecha, número, tipo y prestador. La sección 10 no los tiene, aunque RN-006 y CP-05 usan la fecha del gasto | No se puede validar vigencia ni caducidad, ni detectar cobros duplicados | Incorporado al modelo el 10-12-2026: campos en la solicitud de detalle e índice para detectar repetidos | Crítica |
| AUD-23 | Revisión periódica de accesos, baja de usuarios desvinculados y cuentas privilegiadas de base de datos | Accesos indebidos; la auditoría puede alterarse fuera de la aplicación | Recertificación semestral, mínimo privilegio y copia inalterable de la auditoría | Alta |

### D.5 Modelo de datos y reglas de proceso

**Exclusión:** los hallazgos AUD-24 a AUD-27 quedan para una segunda parte. Su detalle está en el Anexo E, sección E.2.

### D.6 Datos personales, ciberseguridad y transformación digital

| ID | Elemento no considerado | Riesgo | Recomendación | Prioridad |
| --- | --- | --- | --- | --- |
| AUD-28 | Ley 21.719: base de licitud, registro de tratamientos, evaluación de impacto, derechos de los titulares, datos de salud y de menores, terceros que reciben datos | Infracción desde su vigencia | Evaluación de impacto en la etapa E0 y requerimientos funcionales para atender derechos | Crítica |
| AUD-29 | Plazos de conservación y eliminación o anonimización. RN-032 impide borrar para siempre | Retención sin fundamento | Política de retención por tipo de dato y proceso de anonimización | Alta |
| AUD-30 | Datos reales de los DBF, con RUT, menores y prestaciones, se entregaron a un asistente de IA durante el análisis | Tratamiento no registrado ni autorizado | Informar al responsable de datos, registrar el uso, eliminar las copias y trabajar en adelante con datos enmascarados | Crítica |
| AUD-31 | Ley 21.663: reporte de incidentes significativos, con alerta en 3 horas, actualización en 72 horas e informe en 15 días | Incumplimiento ante un incidente | Plan de respuesta, responsables y registro de incidentes | Alta |
| AUD-32 | Normas técnicas de la Ley 21.180: expediente y documentos electrónicos, notificaciones y seguridad | Expedientes y avisos por correo sin validez suficiente | Que Jurídica defina qué trámites quedan sujetos | Alta |
| AUD-33 | Pruebas de intrusión, análisis del código propio, cifrado en reposo, sesiones, antivirus de adjuntos e inyección de fórmulas en exportaciones | Vulnerabilidades no detectadas | Requerimientos no funcionales con criterio de aceptación y prueba de intrusión antes del piloto | Alta |

### D.7 Operación, proyecto y gestión documental

| ID | Elemento no considerado | Riesgo | Recomendación | Prioridad |
| --- | --- | --- | --- | --- |
| AUD-34 | Contingencia si el sistema no está disponible, además del respaldo ya registrado en PA-17 | Pagos detenidos | Plan de continuidad y procedimiento manual probado | Alta |
| AUD-35 | Soporte posterior a la entrada en producción: niveles, responsables, corrección de errores y actualización de versiones | Sistema sin dueño operativo | Modelo de soporte y mantenimiento acordado | Alta |
| AUD-36 | Capacitación, manuales y gestión del cambio solo se mencionan | Rechazo del sistema y errores de digitación | Plan con responsables, materiales y criterio de salida | Media |
| AUD-37 | Costos, dotación y criterio de continuar o postergar. La etapa E0 parte en enero de 2027 y el equipo no está definido | Fecha 01-01-2028 sin respaldo | Presupuesto, equipo y punto de decisión con criterios medibles | Alta |
| AUD-38 | Dueño por proceso, aprobadores, control de cambios e historial de versiones. El documento sigue en 0.1 pese a los cambios posteriores | No se sabe qué versión se aprobó | Registrar versión, cambios y firmas | Media |
| AUD-39 | Requerimientos no funcionales y objetivos sin trazado a pruebas; la autorrevisión del Anexo B no se repitió tras los últimos cambios | Brechas sin detectar | Completar la matriz y repetir las comprobaciones | Media |

### D.8 Condiciones para aprobar

- Incorporados al modelo del MVP el 10-12-2026: documento de gasto y fecha (AUD-22), cargos de cuota social (AUD-13, a resolver aunque D.3 pase a la segunda parte) y aprobación de cuentas bancarias (AUD-19). AUD-24 y AUD-26 quedan para la segunda parte (Anexo E). **Estado:** Revisada el 12-12-2026: lista para completar AUD-13 y AUD-19 con las respuestas de PA-31 y PA-32, ambas cerradas; no requiere nada nuevo de Mauricio.
- Corregir las reglas de elegibilidad y caducidad (AUD-01 y AUD-02). **Estado:** Cerrada el 12-12-2026: un ex afiliado no puede pedir beneficios, y el beneficio se puede pedir hasta el 31 de diciembre de cada año.
- Decidir cómo se operará desde el 01-01-2028 mientras no exista la segunda parte (AUD-10 a AUD-12). **Estado:** Cerrada el 12-12-2026: mientras no estén en el sistema, el presupuesto, los estados financieros, los préstamos, la planilla de descuentos, el seguro, los convenios, la contabilidad y la conciliación bancaria se siguen llevando como hoy, en planillas. Mauricio indicó que esos procesos entrarían al sistema en dos o tres meses.
- Hacer obligatorios los controles de AUD-18 y AUD-20. **Estado:** Cerrada el 12-12-2026: se aceptan los dos controles obligatorios (nadie aprueba una solicitud en la que tenga interés y el perfil Contador no elimina registros); entran en los perfiles de E1.
- Iniciar la evaluación de datos personales y regularizar AUD-30. **Estado:** El 12-12-2026 Mauricio la dejó para la fase 2, junto con la revisión de la Ley 21.719.
- Obtener el reglamento particular y validar con Jurídica D.2 y D.6. **Estado:** El 12-12-2026 quedó pendiente para la fase 2, cuando los afiliados empiecen a usar el sistema, junto con la validación de DS 28 y el Compendio SUSESO.

### D.9 Fuentes

- [DS 28 de 1994, reglamento general de los Servicios de Bienestar](https://bienestar.pjud.cl/docs/quienes-somos/DS-28-REGLAMENTO-GENERAL-PARA-LOS-SERVICIOS-DE-BIENESTAR.pdf)
- [SUSESO, Compendio de Normas de los Servicios de Bienestar](https://www.suseso.gob.cl/621/w3-propertyvalue-584725.html)
- [SUSESO, Compendio: estados financieros y plazo del 15 de marzo](https://www.suseso.cl/621/alt-propertyvalue-754061.pdf)
- [SUSESO, Compendio: anteproyecto de presupuesto](https://www.suseso.gob.cl/621/alt-propertyvalue-754044.pdf)
- [SUSESO, aporte mensual fuera del límite del 15%](https://www.suseso.gob.cl/612/w3-article-644543.html)
- [BCN, ciberseguridad: plazos de reporte](https://www.bcn.cl/portal/leyfacil/recurso/ciberseguridad-de-los-organismos-del-estado-e-infraestructura-critica-de-la-informacion)
- [Norma técnica de documentos y expedientes electrónicos](https://www.bcn.cl/leychile/navegar?idNorma=1195123)
- [Ley 21.719, fecha de vigencia modificada por la Ley 21.855](https://alayiatrust.com/blog/guia-definitiva-ley-21719) (fuente secundaria)

## Anexo E. Exclusiones de esta versión (segunda parte)

Los elementos de este anexo no se eliminan: quedan excluidos de esta versión y se abordarán en una segunda parte. Comprende finanzas, contabilidad y continuidad del negocio (E.1) y modelo de datos y reglas de proceso (E.2).

### E.1 Finanzas, contabilidad y continuidad del negocio (antes en D.3)

Este desarrollo es casi otro sistema, por lo que se detallará en la segunda parte. Antes del 01-01-2028 igual se debe resolver cómo se operará mientras tanto: presupuesto, estados financieros, préstamos vigentes y descuentos (AUD-10 a AUD-12). Además, la morosidad de RN-005, que está en el MVP, depende de los cargos de cuota social (AUD-13).

| ID | Elemento no considerado | Riesgo | Recomendación | Prioridad |
| --- | --- | --- | --- | --- |
| AUD-10 | Presupuesto anual del Servicio y su ejecución. Solo existe el de sala cuna | Gasto sin disponibilidad. SUSESO aprueba el presupuesto y pide el anteproyecto el 15 de noviembre | Módulo o proceso externo definido, con control de saldo por ítem | Crítica |
| AUD-11 | Estados financieros e informes por SISBI, incluido el cierre anual a más tardar el 15 de marzo. La contabilidad queda en fase 3, sin fecha | El primer cierre bajo el sistema nuevo sin herramienta definida | Definir cuál es el sistema contable oficial y la interfaz de asientos desde el MVP | Crítica |
| AUD-12 | Operación entre el 01-01-2028 y las fases 2 y 3: préstamos vigentes, planilla de descuentos, seguro y convenios | Cuotas no cobradas. OBJ-01 es incompatible con apagar FileMaker sin reemplazo | Plan de transición por proceso, o adelantar al MVP saldos de préstamos y planilla de descuentos | Crítica |
| AUD-13 | Cargo esperado de cuota social. Solo se registra lo pagado y RN-005 exige saber lo adeudado | Morosidad mal calculada y beneficios bloqueados o pagados por error | Parcial (10-12-2026): tabla de cargos en el MVP, con generación mensual desde remuneraciones y regularización por pagos manuales (RN-041, RN-042). Lo descontado y lo no descontado llegan en archivos separados. Faltan la moneda, los descuentos parciales, los cargos de jubilados y pasivos y separar el aporte institucional del aporte del afiliado (PA-31) | Crítica |
| AUD-14 | Tope del 15%: faltan la base de cálculo y los otros descuentos voluntarios del funcionario. El aporte mensual no está afecto | Descuentos sobre el límite legal | Cargar descuentos legales y voluntarios de terceros; definir la fórmula con Jurídica | Alta |
| AUD-15 | Cheques caducados o anulados, reverso de pagos y reintegro de pagos indebidos | Saldos y conciliación incorrectos | Estados de anulación y reintegro; nunca editar un egreso pagado | Alta |
| AUD-16 | Préstamos: mora, repactación, desvinculación o fallecimiento del deudor, cobro a avales y castigo | Pérdida de fondos | Definir el ciclo completo antes de la fase 2; las condiciones pactadas no cambian al desafiliarse | Alta |
| AUD-17 | Límite reglamentario de excedente anual, inferior al 20% de los ingresos | Incumplimiento no detectado | Indicador anual en reportes financieros | Media |

### E.2 Modelo de datos y reglas de proceso (antes en D.5)

Mientras no se resuelva AUD-24 (Crítica), los topes anuales del MVP no tienen definido qué fecha determina el año al que se imputa un gasto.

| ID | Elemento no considerado | Riesgo | Recomendación | Prioridad |
| --- | --- | --- | --- | --- |
| AUD-24 | Imputación anual: gasto de diciembre presentado el año siguiente | Tope y presupuesto del año equivocado | Definir si rige la fecha del gasto, de recepción o de pago | Crítica |
| AUD-25 | Reserva de saldo anual y solicitudes simultáneas. RF-BEN-004 menciona un saldo reservado sin definirlo | Tope anual excedido | Definir cuándo consume saldo y bloquear por afiliado, beneficio y año | Alta |
| AUD-26 | Rechazo por línea sin estado por línea; no hay estados de devuelta por antecedentes ni en nómina | Estados ambiguos y SLA mal medido | Estado en el detalle y diagrama de transiciones completo | Alta |
| AUD-27 | Pago a una persona distinta del afiliado, como herederos en el subsidio por fallecimiento | Pagos mal dirigidos o imposibles | Destinatario con RUT, calidad y respaldo | Alta |
