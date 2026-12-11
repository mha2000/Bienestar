# Matriz de permisos · Sistema de Bienestar

Estado: Aprobada de forma provisional para el MVP · Versión: 0.2 · Fecha: 10-12-2026 · Aprueba: Mauricio (etapa MVP)

Origen: sección 4 del DRS. Los permisos son [SUGERIDO], valores por defecto editables por el Administrador (PA-03).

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
| SUP | Supervisor | Revisión y aprobación de solicitudes · Origen: Confirmado | Administrador (RF-ACC-003) |
| CON | Contador | Pagos, aportes, descuentos y conciliación · Origen: Confirmado | Administrador (RF-ACC-003) |
| REG | Registro y validación | Ingreso y revisión de antecedentes · Origen: [SUGERIDO] por el grupo de 5 personas (PA-03) | Administrador (RF-ACC-003) |
| COO | Coordinación regional | Consulta de su región y gestión de sala cuna regional · Origen: Insumos | Administrador (RF-ACC-003) |
| AFI | Afiliado | Sus datos, solicitudes y certificados · Origen: Insumos (fase 2) | Administrador (RF-ACC-003) |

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
| E | Exportar (sin asignar, ver pendientes) |
| X | Ejecutar un proceso (sin asignar, ver pendientes) |

## 4. Matriz

Cada celda: acciones y alcance, separados por «:». Sin acceso: «—».

| ID | Módulo o recurso | ADM | SUP | CON | REG | COO | AFI |
|---|---|---|---|---|---|---|---|
| P-01 | ACC: Accesos, usuarios y perfiles | VCMN:T | V:T | — | — | — | — |
| P-02 | CAT: Catálogos y parámetros | VCMN:T | V:T | V:T | V:T | V:T | — |
| P-03 | CSJ: Consejo Administrativo: sesiones, actas y acuerdos | V:T | VCM:T | V:T | VC:T | — | — |
| P-04 | AFI: Afiliados | VCMN:T | VCM:T | V:T | VCM:T | V:R | V:P |
| P-05 | CAR: Cargas | VCMN:T | VCM:T | V:T | VCM:T | V:R | V:P |
| P-06 | BEN: Solicitud de beneficios y subsidios | V:T | VCM:T | V:T | VCM:T | V:R | VC:P |
| P-07 | PAG: Pagos | V:T | V:T | VCMN:T | V:T | — | V:P |
| P-08 | DES: Aportes y descuentos | V:T | V:T | VCMN:T | V:T | — | V:P |
| P-09 | PRE: Préstamos | V:T | VCM:T | VM:T | VC:T | — | VC:P |
| P-10 | SEG: Seguro complementario | V:T | V:T | VCMN:T | V:T | — | — |
| P-11 | CON: Convenios | VCMN:T | VCM:T | VM:T | VC:T | V:R | VC:P |
| P-12 | CNB: Conciliación bancaria y contabilidad | — | V:T | VCMN:T | — | — | — |
| P-13 | SCJ: Sala cuna y jardín infantil | V:T | VCM:T | VM:T | VC:T | VCM:R | VC:P |
| P-14 | CER: Certificados y firma electrónica | VCMN:T | VC:T | V:T | VC:T | — | VC:P |
| P-15 | REP: Reportes, consultas y SLA | V:T | V:T | V:T | V:T | V:R | — |

## 5. Condiciones especiales

| ID | Permiso | Condición |
|---|---|---|
| C-01 | P-06, P-07 | [SUGERIDO] Quien registra no aprueba ni autoriza el pago de lo registrado (RN-033) |
| C-02 | P-04, P-06, P-13 | Coordinación regional solo ve datos de su región y no paga (RN-028) |
| C-03 | Todos | [SUGERIDO] Ningún registro de negocio se elimina físicamente (RN-032) |
| C-04 | P-01 | Debe existir al menos un usuario Administrador activo [SUGERIDO] (RF-ACC-004) |
| C-05 | Todos (rol AFI) | El acceso del afiliado es de fase 2 [SUPUESTO] (PA-02) |

## 6. Pantallas por rol

[SUPUESTO] Entra a la pantalla quien tiene algún permiso en los módulos de sus requisitos (en carga de archivos, quien puede crear). El rol AFI queda fuera de las pantallas del MVP porque el portal es de fase 2. Validar con la skill ux-ui.

| Pantalla | Roles que entran | Permisos |
|---|---|---|
| PT-01 Ingreso | Todos | P-01 |
| PT-17 Cambio de contraseña temporal [SUGERIDO código] | Todos, con contraseña temporal (RF-ACC-006) | P-01 |
| PT-02 Inicio | ADM, SUP, CON, REG, COO | P-05, P-15 |
| PT-03 Usuarios | ADM, SUP | P-01 |
| PT-04 Perfiles | ADM, SUP | P-01 |
| PT-05 Catálogos | ADM, SUP, CON, REG, COO | P-02 |
| PT-06 Búsqueda de afiliados | ADM, SUP, CON, REG, COO | P-04 |
| PT-07 Ficha de afiliado | ADM, SUP, CON, REG, COO | P-04, P-05 |
| PT-08 Cargas | ADM, SUP, CON, REG, COO | P-05 |
| PT-09 Solicitud de beneficio | ADM, SUP, CON, REG, COO | P-06 |
| PT-10 Bandeja de revisión | ADM, SUP, CON, REG, COO | P-06 |
| PT-11 Beneficios entregados | ADM, SUP, CON, REG, COO | P-06 |
| PT-12 Nóminas y egresos | ADM, SUP, CON, REG | P-07 |
| PT-13 Documentos | ADM, SUP, CON, REG, COO | P-06 |
| PT-14 Carga de archivos | ADM, CON | P-08, P-02 |
| PT-15 Reportes | ADM, SUP, CON, REG, COO | P-15 |
| PT-16 Consejo | ADM, SUP, CON, REG | P-03 |

## 7. Pruebas

Por cada permiso: una prueba que permite y otra que deniega, incluido un registro fuera del alcance. Cita el ID (P-nn o C-nn) en la prueba.

## 8. Pendientes

- Qué perfil corresponde a cada cargo (PA-03).
- Quién puede exportar (E). RN-030 exige exportar búsquedas y reportes, pero no dice qué roles.
- Quién ejecuta cargas, cierres y aprobaciones (X). Los actores están en cada requisito del DRS; falta confirmarlos como permiso.
- Permisos del portal del afiliado (fase 2).
