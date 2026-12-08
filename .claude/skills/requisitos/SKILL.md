---
name: requisitos
description: Levanta y documenta requisitos antes de diseñar o programar una función o un proyecto nuevo.
---

# Requisitos
 
Lee primero CLAUDE.md.

# 01 · Alcance del desarrollo

**Sistema de gestión de proyectos del AGP · desarrollo · v1.1 · 29-11-2026**
Fuente de los requisitos: *HU 3.2 Requisitos funcionales v1.2*, con las correcciones del Product Owner (Mauricio Herrera) del 29-11-2026.

## 1. Objetivo

Construir un desarrollo funcional que reemplace el uso de la hoja **Proyectos** y la hoja **Backlog de proyectos** de la planilla ProyectosAGP, con estructura organizacional, usuarios y roles, catálogos, carga del Portafolio PMO y cierre y apertura de año.

Si el AGP puede registrar y consultar su cartera en el sistema sin volver a la planilla, el desarrollo cumplió su objetivo.

## 2. Módulos del desarrollo

| Módulo | Qué hace en el desarrollo | Mantenedor |
|---|---|---|
| MOD-01 Estructura organizacional | Niveles institución (0) → división (1) → unidad (2). | **S/M**: se carga por semilla, sin pantalla. |
| MOD-02 Usuarios, roles y accesos | Login, usuarios, asignación de roles con alcance. | **C/M**: pantalla de mantenedor. |
| MOD-03 Parámetros, empresas y catálogos; cierre y apertura de año | Catálogos de la hoja Parámetros, empresas proveedoras y proceso de cierre y apertura de año. | Parámetros **S/M** · Empresas **C/M**. |
| MOD-04 Carga de datos y migración (PMO) | Carga del Portafolio PMO y migración inicial desde ProyectosAGP. | Pantalla de carga con vista previa. |
| MOD-05 Cartera de proyectos (AGP) | Backlog, ficha y vista de la cartera del AGP, solo con los campos útiles. | **C/M**: ficha editable. |

**S/M** = sin mantenedor: los datos se cargan con scripts de migración de la base de datos; no hay pantalla para editarlos.
**C/M** = con mantenedor: hay pantalla para crear, ver, modificar y anular.

Los módulos MOD-06 a MOD-14 quedan fuera del desarrollo. La auditoría de cambios (RF-14-01) se incluye igual como base técnica, porque agregarla después obliga a reconstruir el historial.

## 3. Requisitos incluidos

Resumen: de los 54 requisitos de los módulos MOD-01 a MOD-05 (53 de la HU 3.2 v1.2 más el nuevo RF-03-11), **32 entran completos y 3 en forma parcial**. 17 quedan para después y 2 están fuera del sistema por decisión de la jefatura.

La columna "En el desarrollo" es una **propuesta del analista** para validar con el Product Owner.

### MOD-01 Estructura organizacional (S/M)

| ID | Requisito (HU 3.2 v1.2) | Prioridad | En el desarrollo | Nota |
|---|---|---|---|---|
| RF-01-01 | El sistema debe registrar la estructura organizacional en tres niveles: institución (nivel 0), división (nivel 1) y unidad (nivel 2). Cada unidad pertenece a una sola división y cada división a una sola institución. | Debe tener | **Sí** | Por semilla (S/M). |
| RF-01-02 | El sistema debe asociar cada proyecto a una unidad gestora y consolidar la información hacia la división y la institución. | Debe tener | **Sí** |  |
| RF-01-03 | El sistema debe permitir incorporar nuevas instituciones, divisiones y unidades por configuración, sin cambios de programación. | Debe tener | **Después** | En el desarrollo la estructura es S/M: se agrega por migración, no por pantalla. |
| RF-01-04 | El sistema debe distinguir la unidad gestora (la que administra el proyecto en el sistema) de la unidad usuaria (la que pide y recibe el proyecto). | Debe tener | **Sí** |  |
| RF-01-05 | El sistema debe permitir que cada unidad use los catálogos de su institución o defina valores propios para sus listas. | Debería tener | **Después** |  |

### MOD-02 Usuarios, roles y accesos (C/M)

| ID | Requisito (HU 3.2 v1.2) | Prioridad | En el desarrollo | Nota |
|---|---|---|---|---|
| RF-02-01 | El sistema debe ofrecer cinco roles: Administrador, Jefatura de unidad, Jefe de proyecto, Vista e Integración, con los permisos de la matriz de permisos (matriz-permisos.md). | Debe tener | **Sí** | Los 5 roles van por semilla; la asignación a usuarios es C/M. |
| RF-02-02 | El sistema debe asignar cada rol con un alcance: institución, división, unidad o proyectos asignados. | Debe tener | **Sí** |  |
| RF-02-03 | El sistema debe permitir que un usuario tenga más de un rol, por ejemplo Jefatura de unidad y Jefe de proyecto. | Debe tener | **Sí** |  |
| RF-02-04 | El sistema debe asignar el rol Vista, de solo lectura, a los actores que participan en el proceso sin registrar datos (PMO, unidad usuaria, jefatura superior, UAP/Jurídica, empresa, mantención evolutiva, QA-CNT y Seguridad). | Debe tener | **Sí** |  |
| RF-02-05 | El sistema debe limitar la edición del Jefe de proyecto a los proyectos donde está asignado como JP. | Debe tener | **Sí** |  |
| RF-02-06 | El sistema debe permitir desactivar un usuario sin perder su historial y, antes de desactivar a un JP, exigir que sus proyectos vigentes queden reasignados a otro JP. | Debería tener | **Sí** | Parte del mantenedor de usuarios. |
| RF-02-07 | El sistema debe permitir el inicio de sesión con la cuenta institucional del usuario. | Debería tener | **Después** | Ingreso con cuenta institucional, por LDAP, en una versión posterior. |

### MOD-03 Parámetros, empresas y catálogos; cierre y apertura de año (Parámetros S/M · Empresas C/M)

| ID | Requisito (HU 3.2 v1.2) | Prioridad | En el desarrollo | Nota |
|---|---|---|---|---|
| RF-03-01 | El sistema debe administrar como catálogos todas las listas que hoy están en la hoja Parámetros: unidades usuarias, jefes de proyecto, estados, subestados, tipo de proyecto, tipo de implementación, categoría, prioridad, complejidad, tecnología, tipo de compra, hitos, tipo de registro de seguimiento, gestión del riesgo, estado de factura, tipos de prueba y monedas. | Debe tener | **Sí** | Catálogos por semilla (S/M), con los valores de la hoja Parámetros. |
| RF-03-02 | El sistema debe asociar cada subestado a su estado y mostrar solo los subestados del estado elegido. | Debe tener | **Sí** |  |
| RF-03-03 | El sistema debe permitir parametrizar la matriz de riesgo: probabilidad × impacto da la criticidad, el tratamiento del riesgo y su color. | Debe tener | **Después** | La usa el seguimiento (MOD-06). |
| RF-03-04 | El sistema debe permitir configurar los umbrales de días de las alertas e indicadores (por ejemplo 15 días en UAP sin OC, 30 días sin actualización, 60 días para "próximo a vencer" y 90 días de referencia de compra), sin cambios de programación. | Debe tener | **Después** | Los umbrales los usan alertas e indicadores (MOD-12 y MOD-13). *Adelanto del nuevo diseño:* el umbral de 30 días sin actualización ya es un parámetro S/M (`alertas.dias_sin_actualizacion`), que usa «Requieren atención». |
| RF-03-05 | El sistema debe desactivar valores de catálogo sin borrarlos, para que los registros antiguos conserven su valor. | Debe tener | **Sí** | Campo "activo" en cada valor. |
| RF-03-06 | El sistema debe permitir definir qué campos de la ficha son obligatorios en cada etapa del proyecto. | Debería tener | **Después** |  |
| RF-03-07 | El sistema debe generar el calendario de semanas que usa el seguimiento, sin cargarlo a mano cada año. | Debería tener | **Después** | Lo usa el seguimiento (MOD-06). |
| RF-03-08 | El sistema debe mantener el catálogo de empresas proveedoras con RUT único y validado (dígito verificador y formato normalizado), nombre, contacto, correo y teléfono. Las OC eligen la empresa desde este catálogo, y una OC sin empresa adjudicada deja el campo vacío, sin textos de reemplazo. | Debe tener | **Sí** | Mantenedor de empresas (C/M). |
| RF-03-09 | El sistema debe permitir agregar campos propios a la ficha de proyecto y a las demás entidades, por unidad, sin cambios de programación. | Debería tener | **Después** |  |
| RF-03-10 | El sistema debe permitir definir, por tipo de proyecto, qué estados recorre y qué cambios de estado están permitidos. | Debería tener | **Después** |  |
| RF-03-11 | El sistema debe ejecutar el cierre del año de gestión y la apertura del siguiente: los proyectos del año que cierra se traspasan al año nuevo con el mismo ID, salvo los que están en estado Cerrado o Cancelado, que quedan solo en el año cerrado. | Debe tener | **Sí** | Requisito nuevo pedido por el Product Owner (sección 5). Estados que se traspasan según D-16 (29-11-2026). |

### MOD-04 Carga de datos y migración (PMO) (—)

| ID | Requisito (HU 3.2 v1.2) | Prioridad | En el desarrollo | Nota |
|---|---|---|---|---|
| RF-04-01 | El sistema debe tomar desde el Portafolio PMO, por ID_PMO, los datos que son de la PMO (nombre, unidad y ficha de la iniciativa). Esos datos no se reescriben en el sistema. | Debe tener | **Sí** |  |
| RF-04-02 | El sistema debe cargar el Portafolio PMO desde su archivo Excel y mostrar un reporte de diferencias: iniciativas nuevas, iniciativas con cambios e iniciativas que ya no aparecen. | Debe tener | **Sí** |  |
| RF-04-03 | El sistema debe conservar los proyectos que la PMO quita del Portafolio al renovarlo cada año, y marcarlos como "no está en el Portafolio vigente". | Debe tener | **Sí** |  |
| RF-04-04 | El sistema debe leer los archivos de carga por nombre de encabezado y no por posición de columna. Si falta una columna, informa el error y no carga datos corridos. | Debe tener | **Sí** |  |
| RF-04-05 | El sistema debe migrar los datos de ProyectosAGP: hojas Proyectos, Backlog de proyectos, seguimiento, OC, Pagos, QA, Parámetros y Empresas, con los volúmenes de la planilla de producción vigente (ProyectosAGP_15: 83 proyectos, 37 filas de backlog, 749 registros de seguimiento, 51 OC, 145 filas de pagos, 3 registros de QA y 18 empresas). | Debe tener | **Parcial** | Solo las hojas Proyectos, Backlog de proyectos, Parámetros y Empresas. Los volúmenes citados son de ProyectosAGP_15; la migración y las pruebas usan ProyectosAGP_16 (sección 7). |
| RF-04-06 | El sistema debe aplicar en la migración las correcciones de los diagnósticos (ID únicos, textos normalizados, fechas válidas y cada pago asociado a su OC) y entregar un reporte de los registros rechazados con su motivo. | Debe tener | **Parcial** | ID únicos, textos normalizados y fechas válidas; lo de pagos queda para después. |
| RF-04-07 | El sistema debe permitir cargas masivas desde una plantilla Excel, con validación previa y sin cargas parciales: si un registro falla, se informa antes de grabar. | Debe tener | **Sí** |  |
| RF-04-08 | El sistema debe migrar los registros de tipo Riesgo de la hoja seguimiento con su ID riesgo/evento, probabilidad, impacto, criticidad, tratamiento y gestión del riesgo. | Debería tener | **Después** | Va con el seguimiento (MOD-06). |
| RF-04-09 | El sistema no incluye las hojas presupuestarias (PrePlan, PreEjec y Res_presup) ni las migra. | No en esta versión | **No** |  |
| RF-04-10 | El sistema no escribe en el Portafolio PMO ni cambia la forma de trabajo de la PMO: solo lee su archivo. | No en esta versión | **No** |  |
| RF-04-11 | El sistema debe migrar la hoja Backlog de proyectos como iniciativas en estado Backlog, incluidas las que todavía no tienen ID_PMO asignado. | Debe tener | **Sí** |  |
| RF-04-12 | El sistema debe permitir reimportar un archivo para actualizar los registros que ya existen, identificándolos por su ID, sin crear duplicados. | Debería tener | **Después** |  |
| RF-04-13 | El sistema debe importar en una misma carga registros relacionados (proyectos, OC y pagos), enlazados por sus ID, y rechazar los que apuntan a un ID que no existe. | Debería tener | **Después** |  |
| RF-04-14 | El sistema debe permitir asignar, al importar, cada columna del archivo a un campo del sistema y guardar esa asignación para las cargas siguientes. | Podría tener | **Después** |  |

### MOD-05 Cartera de proyectos (AGP) (C/M)

| ID | Requisito (HU 3.2 v1.2) | Prioridad | En el desarrollo | Nota |
|---|---|---|---|---|
| RF-05-01 | El sistema debe registrar la ficha de cada proyecto con, al menos: ID_PMO, ID EVALTIC, unidad usuaria, nombre, descripción, usuario líder, unidad gestora, jefe de proyecto, fecha de asignación, tipo de proyecto, tipo de implementación, categoría, prioridad, complejidad, tecnología, tipo de compra, fechas, estado, subestado y observaciones. | Debe tener | **Sí** | Con los campos útiles de la sección 4. |
| RF-05-02 | El sistema debe garantizar que cada ID_PMO sea único y tenga el formato ID-n o ID-n-v, donde v es la versión del mismo proyecto. | Debe tener | **Sí** |  |
| RF-05-03 | El sistema debe mantener el mismo ID de un año a otro para los proyectos que continúan, sin agregar guiones, y registrar el año de gestión a partir de la etiqueta del nombre (A25, A26…). | Debe tener | **Sí** |  |
| RF-05-04 | El sistema debe permitir que la cartera tenga proyectos de distintos años y filtrarlos por año, sin separar la información en archivos o pestañas por año. | Debe tener | **Sí** |  |
| RF-05-05 | El sistema debe validar el orden de las fechas: inicio igual o posterior a la asignación, término igual o posterior al inicio, y fechas de hitos en el orden del proceso. | Debe tener | **Sí** |  |
| RF-05-06 | El sistema debe exigir campos según el estado: JP desde Asignado, fecha de término estimada desde Diseño, fecha real de término y subestado en Cerrado o Cancelado, y fecha de traspaso cuando el subestado es Traspasado a ME. | Debe tener | **Sí** |  |
| RF-05-07 | El sistema debe registrar las fechas de los hitos del proceso: kick-off, aprobación de requerimientos, kick-off técnico, paso a producción y traspaso a mantención evolutiva. | Debe tener | **Sí** |  |
| RF-05-08 | El sistema debe guardar la fecha de término original y cada replanificación con su fecha y motivo. | Debería tener | **Después** |  |
| RF-05-09 | El sistema debe pedir al JP una actualización mensual de cada proyecto activo y registrar automáticamente la fecha de esa actualización. | Debe tener | **Parcial** | Se registra la fecha de actualización; el aviso mensual va con MOD-13. |
| RF-05-10 | El sistema debe registrar el seguimiento semanal del proyecto: tareas realizadas la última semana, tareas en curso y tareas por hacer. | Debe tener | **Después** | Punto abierto: dónde y quién lo registra. |
| RF-05-11 | El sistema debe registrar los datos técnicos del sistema construido (código de Google Analytics, URL de producción y repositorio GIT/Jenkins) en una sección de ficha técnica. | Debería tener | **Sí** | Los campos ya existen en la planilla. |
| RF-05-12 | El sistema debe calcular la completitud de la ficha (campos clave con dato sobre el total exigido) y mostrarla con color verde, amarillo o rojo junto al ID del proyecto. | Debe tener | **Sí** |  |
| RF-05-13 | El sistema debe mostrar en la cartera el último seguimiento de cada proyecto: fecha en formato dd-mm-aaaa, evento y acción. | Debe tener | **Después** | Depende del seguimiento (MOD-06). |
| RF-05-14 | El sistema debe archivar los proyectos cerrados de años anteriores: no aparecen en la vista de trabajo, pero se conservan y se consultan con un filtro. | Debe tener | **Sí** |  |
| RF-05-15 | El sistema debe permitir registrar más de un año de gestión para el mismo proyecto y su ID EVALTIC de cada año. | Debería tener | **Sí** | Base del modelo de años de gestión. |
| RF-05-16 | El sistema debe registrar las iniciativas en Backlog antes de que tengan JP, con identificador provisional, año, unidad usuaria, nombre, descripción, usuario líder, decisión de priorización (priorizada, no priorizada o por definir) y observación, y permitir asociarles el ID_PMO cuando la PMO lo entregue. | Debe tener | **Sí** |  |
| RF-05-17 | El sistema debe permitir adjuntar o enlazar documentos a un proyecto, una OC o un pago (TDR, memo de contraparte, informes de hito, acta de cierre y formulario de traspaso), con su tipo, fecha y N° SGD cuando exista. | Debería tener | **Después** |  |

### Base mínima de otros módulos

| ID | Qué se toma | Por qué |
|---|---|---|
| RF-11-01 | Vista tipo planilla de la cartera, con filtros y exportación a Excel. | Sin ella no se puede reemplazar la hoja Proyectos. |
| RF-11-02 | Ficha del proyecto en una página. | Es la pantalla de edición del MOD-05. |
| RF-14-01 | Auditoría: quién cambió cada dato, cuándo y el valor anterior. | Se activa desde el día 1 (ver skill arquitectura). |
| RF-14-03 | Anular con motivo en vez de borrar. | Regla general de todo el sistema. |

## 4. Campos útiles de la cartera (MOD-05)

Mauricio pidió que la cartera muestre **todos los proyectos filtrados para el AGP, solo con los campos útiles**. Como base se toman las columnas que la hoja Proyectos usa hoy (disposición vigente de la Épica 2):

| Grupo | Campos |
|---|---|
| Identificación | ID_PMO · Unidad usuaria · Nombre del proyecto · Usuario líder · Jefe de proyecto · Fecha de asignación |
| Gestión (los 9 "campos verdes") | Tecnología · F. inicio estimada · F. término estimada · Estado · Subestado · Observaciones · Código Google Analytics · URL APP/API · GIT/Jenkins |
| Clasificación | Tipo de proyecto · Tipo de implementación · Categoría · Prioridad · Complejidad |
| Hitos (RF-05-07) | Kick-off · Aprobación de requerimientos · Kick-off técnico · Paso a producción · Traspaso a ME |
| Calculados | Completitud de la ficha (RF-05-12) · Año de gestión |

**Regla de carga indicada por Mauricio:** el *Campo1* de la cartera (ID_PMO) corresponde al *campo6* del Portafolio de la CNT 2026. *Aclarado el 29-11-2026 (D-11):* es un ejemplo de que la PMO cambia el orden de las columnas cada año, no una correspondencia fija; por eso la carga lee por nombre de encabezado (RF-04-04).

## 5. Requisito nuevo: cierre y apertura de año (RF-03-11)

| | |
|---|---|
| **Requisito** | El sistema debe ejecutar el cierre del año de gestión y la apertura del siguiente: los proyectos del año que cierra se traspasan al año nuevo con el mismo ID, salvo los que están en estado Cerrado o Cancelado, que quedan solo en el año cerrado. |
| **Criterio de aceptación** | Al cerrar 2026, un proyecto en Construcción aparece en la cartera 2027 con el mismo ID y conserva su historial de 2026; un proyecto Cerrado o Cancelado en 2026 no aparece en la cartera 2027. |
| **Prioridad · origen** | Debe tener · Mauricio (F14: correcciones del Product Owner para el desarrollo, 29-11-2026). |
| **Relación** | Complementa RF-05-03 (mismo ID de un año a otro, sin guiones) y RF-05-15 (más de un año de gestión por proyecto). |

Cómo funciona:

1. El Administrador abre la pantalla de cierre del año y elige el año que cierra.
2. El sistema muestra una **vista previa**: qué proyectos se traspasan y cuáles quedan en el año cerrado.
3. Al confirmar, por cada proyecto traspasado se crea su **gestión del año nuevo** con el mismo ID_PMO, copiando los datos de gestión vigentes (estado, subestado, JP, fechas).
4. El año cerrado queda **en solo lectura** y el año nuevo queda abierto.
5. Todo se registra en la auditoría.

## 6. Reglas de negocio que el desarrollo debe respetar

| Regla | Origen |
|---|---|
| El ID_PMO es único. Formato `ID-n` o `ID-n-v`, donde `v` es la versión del mismo proyecto (por ejemplo, ID-58, ID-58-1). | RF-05-02, reglas del AGP |
| La continuidad entre años **no agrega guiones**: el proyecto conserva su ID y se registra el año de gestión. | RF-05-03, mejora M1 |
| El año de gestión se reconoce por la etiqueta del nombre (A25, A26…). | RF-05-03 |
| El subestado depende del estado: solo se muestran los subestados del estado elegido. Las listas se toman tal cual de la hoja Parámetros (incluido el texto "Sin trapaso a ME", que viene así en la lista original). | RF-03-02 |
| El desarrollo interno se salta la fase de Compra. | Regla del AGP (RF-07-14, fuera del desarrollo, pero el estado debe permitirlo) |
| Los datos que son de la PMO (nombre, unidad y ficha de la iniciativa) se leen del Portafolio y no se reescriben. | RF-04-01 |
| El sistema no escribe en el Portafolio PMO ni cambia la forma de trabajar de la PMO. | RF-04-10 |
| La fila "CERRADOS 2025/2026" de la hoja Proyectos es un separador, no un proyecto: no se migra. | Reglas del AGP |
| Los montos no se usan en el desarrollo. Cuando se usen, nunca se asume que están en UF: la planilla no indica la unidad. | Reglas del AGP |
| Nada se borra físicamente: se anula con motivo o se desactiva. | RF-03-05, RF-14-03 |

## 7. Datos de prueba

La migración inicial y las pruebas usan la planilla de producción **ProyectosAGP_16** (último registro de seguimiento 26-11-2026). Tiene la misma estructura que la ProyectosAGP_15 (37 hojas, mismas columnas):

| Hoja | Volumen | Uso en el desarrollo |
|---|---|---|
| Proyectos | 84 filas con ID: 83 proyectos completos (35 vigentes) y la fila ID-9008-3, que solo trae el ID y el código de Google Analytics. 10 unidades, 5 JP | Cartera (MOD-05). ID-9008-3 sirve como caso de prueba: debe quedar en el reporte de rechazados. |
| Backlog de proyectos | 37 filas: 32 sin ID_PMO y 5 con ID_PMO (revisado en el paso 5) | Backlog (MOD-05) |
| Parámetros | 9 estados con subestados, 22 hitos, 10 tipos de compra | Catálogos (MOD-03) |
| Empresas | 18 empresas + 1 fila de reemplazo (RUT 9-9) que no se migra | Empresas (MOD-03) |

El Portafolio PMO se prueba con el archivo `PORTAFOLIO_CNT_PMO_2026.xlsm`.

## 8. El desarrollo está terminado cuando

- Los 35 requisitos marcados "Sí" o "Parcial" cumplen su criterio de aceptación.
- Los 83 proyectos completos y las 37 filas de backlog de ProyectosAGP_16 están migrados, y el reporte de rechazados explica cada caso (al menos ID-9008-3, sin nombre, unidad ni estado).
- La Jefatura del AGP y un JP pueden trabajar una semana en el sistema sin volver a la hoja Proyectos. *Propuesta de Miguel por validar con el Product Owner (D-24, 30-11-2026):* como no es viable entregar el sistema en un servidor, esta semana se **simula** en el equipo de Miguel con un guion por rol, una prueba automática del guion y la comparación del Excel exportado con la hoja Proyectos.
- El cierre de 2026 y la apertura de 2027 se ejecutaron en un ambiente de prueba con los datos migrados.

## 9. Supuestos

- La columna "En el desarrollo" de la sección 3 es una propuesta del analista.
- El desarrollo llega hasta el MOD-05 (confirmado por Miguel el 29-11-2026).
- El cierre de año lo ejecuta el Administrador, porque solo él modifica el MOD-03 (*confirmado en D-17*).
- Los campos útiles de la sección 4 son los de la hoja Proyectos vigente más las fechas de hitos.
- En el desarrollo los usuarios entran con usuario y contraseña del propio sistema; el ingreso con la cuenta institucional, por LDAP, queda para una versión posterior (*confirmado el 08-12-2026*).

## 10. Puntos abiertos con el Product Owner

1. Validar qué requisitos entran al desarrollo (columna "En el desarrollo").
2. ~~**Cierre y apertura de año:** qué estados se traspasan, si el año cerrado se puede corregir, quién cierra y cuándo.~~ **Resuelto (D-16 a D-21, 29-11-2026):** se traspasan todos los estados menos Cerrado y Cancelado. El año cerrado queda en solo lectura total. Cierra solo el Administrador, sin fecha fija. Los proyectos de varios años pasan mientras sigan activos.
3. ~~**Campo1 = campo6:** confirmar de qué hoja y versión del Portafolio habla Mauricio.~~ **Resuelto (D-11):** la PMO cambia el orden de las columnas de un año a otro. La carga lee por nombre de encabezado, nunca por posición.
4. Confirmar la lista de campos útiles de la sección 4.
5. RF-01-03 pide agregar unidades sin programar, pero el MOD-01 es S/M en el desarrollo: confirmar que basta con agregarlas por script.
6. **La CNT en la estructura (D-10):** está entre DIPLAP y el AGP, pero por ahora queda fuera. Si se incorpora, hay que revisar el modelo de tres niveles de RF-01-01.
7. **Semana de uso simulada (D-24):** confirmar que reemplaza la semana de uso real como criterio de término (sección 8).
8. **Nombre AGP y nombre PMO (D-23):** confirmar que guardar ambos nombres cumple RF-04-01.
9. **«Requieren atención»:** validar los criterios y el plazo de 30 días (decisiones del nuevo diseño).


## Pasos

1. Revisa la documentación y el código existente.
2. Pregunta de a poco, sin suponer respuestas:
   - Qué problema resuelve y para quién.
   - Qué entra en esta versión y qué queda fuera.
   - Roles y permisos.
   - Integraciones con otros sistemas.
   - Volumen de uso, tiempos de respuesta y disponibilidad.
   - Restricciones del área de arquitectura, plazos y presupuesto.
3. Pregunta por los datos personales:
   - Cuáles se tratan, con qué finalidad y base legal, y si hay datos sensibles.
   - Quién accede, cuánto se conservan y cómo se eliminan.
   - Cómo se atienden las solicitudes de las personas sobre sus datos.
   - Diseña pensando en la Ley 21.719 de Chile (vigencia: 15 de octubre de 2027) y pide validación legal.
4. Escribe criterios de aceptación comprobables con una prueba.
   Define roles, alcances y permisos en matriz-permisos.md, en esta misma carpeta.
5. Guarda el resultado en .claude/skills/requisitos/SKILL.md y espera aprobación.

## El documento incluye

Objetivo, usuarios, alcance y fuera de alcance, requisitos funcionales numerados, requisitos no funcionales, datos personales, criterios de aceptación, riesgos y pendientes.
