# Matriz de permisos · Sistema de Bienestar

Estado: Aprobada de forma provisional para el MVP · Versión: 0.4 · Fecha: 14-12-2026 · Aprueba: Mauricio (etapa MVP)

Origen: sección 4 del DRS. Perfiles definidos el 14-12-2026 a partir de PA-03 y PA-32 (decisiones del 12-12-2026); en la versión 0.4, la aprobación de ingreso de la Jefatura (D-P4-2) y la exportación de las jefaturas (D-P4-5). Se guardan en acceso.perfil_permiso y se editan en PT-04. Los permisos son valores por defecto, editables por el Administrador; los de los perfiles renombrados conservan los sugeridos de la versión 0.2, con los cambios del 12-12 y del 14-12-2026.

## Reglas

- Lo que no está permitido aquí, está denegado.
- El permiso se valida en el servidor; ocultar un botón no basta.
- Si un usuario tiene varios roles, suma los permisos, cada uno solo dentro de su alcance.
- Nada se borra físicamente: se anula con motivo.
- No inventes permisos. Lo que falte queda como pendiente.

## 1. Roles

| Código | Rol | Qué hace | Quién lo asigna |
|---|---|---|---|
| ADM | Administrador | Usuarios, perfiles, catálogos y parámetros · Origen: Confirmado | Administrador (RF-ACC-003) |
| JBI | Jefatura de Bienestar | Valida el proceso: aprueba la afiliación, aprueba, genera y anula beneficios, firma resoluciones y da una de las dos aprobaciones de cada pago · Origen: 14-12-2026, antes Supervisor (PA-03, PA-32) | Administrador (RF-ACC-003) |
| BNF | Beneficios | Las tres personas que ingresan información y el apoyo que cubre ausencias, corrige, busca, consulta y llama al afiliado: registra afiliados y cargas, y crea, modifica y aprueba solicitudes · Origen: 14-12-2026, antes Registro y validación (PA-03, PA-32) | Administrador (RF-ACC-003) |
| FIN | Finanzas | Genera los pagos, actualiza las cuentas de transferencia, aportes, descuentos y conciliación; no elimina registros · Origen: 14-12-2026, antes Contador (PA-32, RN-057) | Administrador (RF-ACC-003) |
| JFI | Jefe de Finanzas | Aprueba las cuentas bancarias, da la otra aprobación de cada pago y envía al banco el listado de transferencias · Origen: 14-12-2026 (PA-32, RN-046) | Administrador (RF-ACC-003) |
| COO | Coordinación regional | Consulta de su región y gestión de sala cuna regional · Origen: Insumos | Administrador (RF-ACC-003) |
| AFI | Afiliado | Sus datos, solicitudes y certificados · Origen: Insumos (fase 2, PA-02) | Administrador (RF-ACC-003) |

## 2. Alcances

| Código | Alcance | Qué registros incluye |
|---|---|---|
| T | Total | Todos |
| R | Región | Los de su región (RN-028) |
| P | Propio | Solo los suyos |

## 3. Acciones

| Código | Acción |
|---|---|
| V | Ver (R del DRS) |
| C | Crear (C del DRS) |
| M | Modificar (U del DRS) |
| N | Anular o desactivar (D del DRS) |
| E | Exportar con los filtros aplicados (RN-030). Lo tienen las jefaturas: JBI donde ve y JFI en P-04 y P-07 (D-P4-5) |
| X | Aprobar o ejecutar un proceso. Asignado solo donde el DRS define quién aprueba |

## 4. Matriz

Cada celda: acciones y alcance, separados por «:». Sin acceso: «—».

| ID | Módulo o recurso | ADM | JBI | BNF | FIN | JFI | COO | AFI |
|---|---|---|---|---|---|---|---|---|
| P-01 | ACC: Accesos, usuarios y perfiles | VCMN:T | VXE:T | — | — | — | — | — |
| P-02 | CAT: Catálogos y parámetros | VCMN:T | VE:T | V:T | V:T | — | V:T | — |
| P-03 | CSJ: Consejo Administrativo: sesiones, actas y acuerdos | V:T | VCME:T | VC:T | V:T | — | — | — |
| P-04 | AFI: Afiliados | VCMN:T | VCMXE:T | VCM:T | V:T, M:T (C-07) | VXE:T | V:R | V:P |
| P-05 | CAR: Cargas | VCMN:T | VCMXE:T | VCM:T | V:T | — | V:R | V:P |
| P-06 | BEN: Solicitud de beneficios y subsidios | V:T | VCMNXE:T | VCMX:T | V:T | — | V:R | VC:P |
| P-07 | PAG: Pagos | V:T | VXE:T | V:T | VCM:T | VXE:T | — | V:P |
| P-08 | DES: Aportes y descuentos | V:T | VE:T | V:T | VCM:T | — | — | V:P |
| P-09 | PRE: Préstamos | V:T | VCME:T | VC:T | VM:T | — | — | VC:P |
| P-10 | SEG: Seguro complementario | V:T | VE:T | V:T | VCM:T | — | — | — |
| P-11 | CON: Convenios | VCMN:T | VCME:T | VC:T | VM:T | — | V:R | VC:P |
| P-12 | CNB: Conciliación bancaria y contabilidad | — | VE:T | — | VCM:T | — | — | — |
| P-13 | SCJ: Sala cuna y jardín infantil | V:T | VCME:T | VC:T | VM:T | — | VCM:R | VC:P |
| P-14 | CER: Certificados y firma electrónica | VCMN:T | VCXE:T | VC:T | V:T | — | — | VC:P |
| P-15 | REP: Reportes, consultas y SLA | V:T | VE:T | V:T | V:T | — | V:R | — |

Qué aprueba cada X:

- P-01: JBI aprueba el ingreso de los usuarios nuevos (RN-001, D-P4-2).
- P-03: no hay X. BNF crea sesiones y acuerdos; JBI además los modifica, adjunta el acta, registra su aprobación y exporta. Nadie elimina sesiones ni acuerdos (S-4 del plan de P5).
- P-04: JBI aprueba la afiliación (RN-050); JFI aprueba las cuentas bancarias (RN-046).
- P-05: JBI aprueba las cargas (RN-012, RF-CAR-002).
- P-06: JBI aprueba, genera y anula beneficios (PA-32); BNF aprueba solicitudes (PA-32, C-01).
- P-07: JBI y JFI dan las dos aprobaciones de cada pago, y JFI envía el listado al banco (RN-043, RN-054, C-06).
- P-14: JBI firma las resoluciones con FirmaGob (PA-05, fase 2).

## 5. Condiciones especiales

| ID | Permiso | Condición |
|---|---|---|
| C-01 | P-06, P-07 | [SUGERIDO] Quien registra no aprueba ni autoriza el pago de lo registrado (RN-033). Excepción temporal (12-12-2026): BNF puede aprobar las solicitudes que creó |
| C-02 | P-04, P-06, P-13 | Coordinación regional solo ve datos de su región y no paga (RN-028). Perfil sembrado en P6A con alcance R; el usuario debe tener región (D-P6-5) y el filtro de datos se aplica en cada módulo, con `AlcanceActual`. Aplicado en afiliados desde E2-P1: ve la ficha completa de su región, en solo lectura (D-E2-P1-2) |
| C-03 | Todos | [SUGERIDO] Ningún registro de negocio se elimina físicamente (RN-032) |
| C-04 | P-01 | Debe existir al menos un usuario Administrador activo [SUGERIDO] (RF-ACC-004) |
| C-05 | Todos (rol AFI) | El acceso del afiliado es de fase 2 (PA-02, cerrada el 12-12-2026) |
| C-06 | P-07 | Cada pago requiere dos aprobaciones, de JBI y de JFI, que son personas distintas entre sí y de quien generó la nómina; solo después JFI envía el listado al banco (RN-054) |
| C-07 | P-04 | FIN modifica solo la cuenta de transferencia (la semilla le da solo V en AFI; el módulo de afiliados habilita este cambio). Todo cambio se avisa al afiliado, y si lo hizo el afiliado también a Finanzas (RN-055); la cuenta nueva no entra en una nómina sin la aprobación de JFI (RN-040, RN-046). En E2-P4 la regla se aplica por perfil en el servicio: registran Finanzas y la Jefatura (M y X de AFI); aprueba o rechaza solo el perfil Jefe de Finanzas, no la Jefatura, y no quien la registró; el número completo lo ven Finanzas y el Jefe de Finanzas |
| C-08 | P-06 | Nadie aprueba una solicitud en la que tenga interés (RN-057) |
| C-09 | Todos (rol FIN) | Finanzas no elimina registros (RN-057) |
| C-12 | P-04 | Estados y desafiliación (E2-P3): marcar o quitar la morosidad, resolver una renuncia y dar de baja por los otros motivos exigen modificar y aprobar con un mismo perfil (la Jefatura de Bienestar); registrar la solicitud de renuncia exige C (Beneficios o la Jefatura); ver el estado y descargar el respaldo exigen V, con alcance por región |
| C-11 | P-04 | Solicitud de incorporación (E2-P2): ingresar y corregir exigen C o M de AFI con alcance total; aprobar, devolver y rechazar exigen crear y aprobar con un mismo perfil, y no los hace quien la ingresó ni quien la envió; registrar la afiliación exige C. La Coordinación regional no ve solicitudes (S-5) |
| C-10 | P-04 | Registrar a quien ya está afiliado exige crear y aprobar con un mismo perfil: lo hace la Jefatura de Bienestar (D-E2-P1-1). Crear con un perfil y aprobar con otro no alcanza |
| C-10 | P-07, P-08, P-12 | [SUGERIDO] JFI solo agrega sus aprobaciones; para operar pagos, aportes y conciliación se le asigna también FIN |

## 6. Pantallas por rol

[SUPUESTO] Entra a la pantalla quien tiene algún permiso en los módulos de sus requisitos (en carga de archivos, quien puede crear). El rol AFI queda fuera de las pantallas del MVP porque el portal es de fase 2 (PA-02). Validar con la skill ux-ui.

| Pantalla | Roles que entran | Permisos |
|---|---|---|
| PT-01 Ingreso | Todos | P-01 |
| PT-17 Cambio de contraseña temporal [SUGERIDO código] | Todos, con contraseña temporal (RF-ACC-006) | P-01 |
| PT-02 Inicio | ADM, JBI, BNF, FIN, COO | P-05, P-15 |
| PT-03 Usuarios | ADM, JBI | P-01 |
| PT-04 Perfiles | ADM, JBI | P-01 |
| PT-05 Catálogos | ADM, JBI, BNF, FIN, COO | P-02 |
| PT-06 Búsqueda de afiliados | ADM, JBI, BNF, FIN, JFI, COO | P-04 |
| PT-07 Ficha de afiliado | ADM, JBI, BNF, FIN, JFI, COO | P-04, P-05 |
| PT-08 Cargas | ADM, JBI, BNF, FIN, COO | P-05 |
| PT-09 Solicitud de beneficio | ADM, JBI, BNF, FIN, COO | P-06 |
| PT-10 Bandeja de revisión | ADM, JBI, BNF, FIN, COO | P-06 |
| PT-11 Beneficios entregados | ADM, JBI, BNF, FIN, COO | P-06 |
| PT-12 Nóminas y egresos | ADM, JBI, BNF, FIN, JFI | P-07 |
| PT-13 Documentos | ADM, JBI, BNF, FIN, COO | P-06 |
| PT-14 Carga de archivos | ADM, FIN | P-08, P-02 |
| PT-15 Reportes | ADM, JBI, BNF, FIN, COO | P-15 |
| PT-16 Consejo | ADM, JBI, BNF, FIN | P-03 |

## 7. Pruebas

Por cada permiso: una prueba que permite y otra que deniega, incluido un registro fuera del alcance. Cita el ID (P-nn o C-nn) en la prueba.

## 8. Pendientes

- Quién ejecuta cargas de archivos y cierres (X). Las aprobaciones ya están asignadas en la sección 4.
- Qué cuenta como «interés» en RN-057: registros propios, de sus cargas o de parientes declarados (AUD-18).
- Permisos del portal del afiliado (fase 2).
