# Plan del paso E2-P1 · Ficha y búsqueda de afiliados

Estado: **aprobado por Mauricio el 16-12-2026, con D-E2-P1-1, D-E2-P1-2 y S-1 a S-6** · Fecha: 16-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance (16-12-2026): P1.1 a P1.6 hechos, con `mvn clean verify` en verde (75 pruebas unitarias y 228 de integración, regla de cobertura cumplida). Falta la prueba manual de la sección 1, que hace Mauricio en su PC; para los avisos y las contraseñas temporales necesita el servidor de correo local.

Ajustes al implementar:

- P1.1: el alcance se guarda por perfil, no sumado. `AlcanceActual.de("AFI", "CX")` exige que un mismo perfil tenga crear y aprobar. Con la suma simple, un usuario Beneficios (crea) que además fuera Jefe de Finanzas (aprueba cuentas) podría hacer el alta reservada a la Jefatura (D-E2-P1-1). El alta de P1.4 se valida con esta llamada, no solo con `@PreAuthorize`.
- P1.1: las sesiones abiertas antes del cambio no tienen alcance guardado y se tratan como «ninguno» hasta el próximo ingreso.
- P1.2: los antecedentes se leen y se guardan completos con `Personas.antecedentes` y `Personas.guardarAntecedentes`, aparte de `actualizar`, así guardar un usuario no puede borrarlos. Las pruebas nuevas están en `AntecedentesIT`.
- P1.2: hasta 20 contactos por persona. Al cambiar la lista, los contactos anteriores quedan con borrado lógico y se insertan los nuevos.
- P1.2: el nacimiento se acepta desde el 01-01-1900 y hasta hoy (sección 10.9).
- P1.3: catalogo publica `RegionDeUnidadesModificada` cuando cambia la comuna de una unidad, la provincia de una comuna o la región de una provincia: los tres cambios mueven la región. `Catalogos` suma `regionDeUnidad`.
- P1.3: la ficha lleva una versión. Si dos personas la abren y ambas guardan, la segunda recibe «Otra persona modificó esta ficha. Vuelva a abrirla antes de guardar».
- P1.3: el grado se acepta de 1 a 99.
- P1.3: los obligatorios de S-1 se exigen también al modificar. Las fichas que lleguen incompletas con la importación se resuelven en el plan de E2-P7.
- P1.4: las pestañas se hacen con botones de opción y CSS, sin JavaScript. Si un campo tiene un error, se abre su pestaña. Los obligatorios los valida el servidor: un `required` en una pestaña oculta bloquearía el envío sin mostrar por qué.
- P1.4: la ficha muestra «¿era afiliado antes de jubilar?» (RN-049), que estaba en el diccionario y no en el boceto.
- P1.4: las pruebas de la ficha están en `FichaPantallasIT`. Probada además en el navegador, con datos inventados: registro, error en otra pestaña y cambio de pestaña.
- P1.5: `V14` agrega a afiliado.afiliado una copia del RUT y del nombre, para buscar, ordenar y paginar sin consultar las tablas de persona (A-5). persona publica `PersonaModificada` y afiliado actualiza la copia en la misma transacción, también cuando el nombre se cambia desde Usuarios.
- P1.5: ordenar, paginar y exportar también van por POST, con los filtros. Un texto de 5 a 8 dígitos se busca como comienzo de RUT; cualquier otro, como palabras del nombre en cualquier orden.
- P1.5: la Coordinación regional no ve el filtro de región.
- P1.6: la revisión de seguridad encontró una falla alta, introducida por la rama: la contraseña temporal se enviaba al correo institucional de la persona, que P1 hizo editable desde la ficha; quien editara la ficha de un usuario podía recibir su clave. Mauricio decidió el arreglo (D-E2-P1-3, con `V15`) y agregó el aviso de cambio de datos personales al primer correo registrado (D-E2-P1-4, con `V16`). `CorreoDeAccesoIT` reproduce el ataque.

Parte de docs/plan-E2.md (paso E2-P1). Usa RF-AFI-002 y RF-AFI-005, las secciones 10.4, 10.6 y 10.9 del DRS, la matriz de permisos 0.4 (P-04, C-02) y D-E2-3 (región del afiliado).

Respuestas del 16-12-2026, que se registran como decisiones al aprobar:

- **D-E2-P1-1:** en P1 se puede registrar a quien ya está afiliado hoy, con su fecha de afiliación, y esa alta la hace solo la Jefatura de Bienestar. Los afiliados nuevos entrarán por la solicitud de incorporación (E2-P2).
- **D-E2-P1-2:** la Coordinación regional ve la ficha completa de los afiliados de su región, en solo lectura.

## 1. Objetivo y comprobación

Que Bienestar registre, encuentre y mantenga la ficha de un afiliado, y que cada usuario vea solo los afiliados que su alcance permite.

Se comprueba así:

- `mvn clean verify` en verde, con las pruebas de la sección 7 y cobertura de 80 % o más.
- Prueba manual, con datos inventados:
  1. El Administrador crea en Catálogos dos unidades, con comunas de regiones distintas.
  2. La Jefatura registra un afiliado existente en cada unidad.
  3. Beneficios busca a uno por su apellido sin tildes, abre la ficha y le cambia el teléfono; no ve el botón «Registrar afiliado existente».
  4. Un usuario Coordinación regional ve solo al de su región; si escribe la dirección de la otra ficha, recibe «La página solicitada no existe».
  5. La Jefatura exporta la búsqueda a Excel.

## 2. Requisitos que cubre

| Requisito | Qué cubre P1 |
|---|---|
| RF-AFI-002 | Datos personales, laborales, previsionales, de salud, contactos, direcciones y correos. La cuenta bancaria llega en E2-P4 |
| RF-AFI-005 | Búsqueda con filtros, ficha y exportación. Cargas y aportes se agregan a la ficha en E2-P5 y E4 |
| RN-028, C-02 | Alcance regional de la Coordinación regional, validado en el servidor |
| RN-030 | Exportación a Excel y CSV |
| RN-032 | Anular en lugar de eliminar |
| RF-ACC-005 | Auditoría de cada cambio, con valores anterior y nuevo |

## 3. Módulos y límites

| Módulo | Cambio en P1 | Depende de |
|---|---|---|
| afiliado | Nuevo: tabla, servicio, búsqueda, ficha y exportación | persona, catalogo, auditoria, comun |
| persona | Fecha de nacimiento, sexo, correo personal, direcciones y contactos | auditoria, catalogo (comuna de la dirección) |
| acceso | Guarda en la sesión el alcance de cada permiso y la región del usuario, e implementa `AlcanceActual` | sin cambios |
| comun | Interfaz `AlcanceActual`: con qué alcance y en qué región puede hacer algo el usuario de la sesión | ninguno |
| catalogo | Publica un evento cuando cambia la comuna de una unidad | sin cambios |

consejo y documento se agregan a las dependencias de afiliado en los pasos que los usan (E2-P3 y E2-P5).

Tres puntos de diseño:

- **El alcance hoy se pierde al ingresar.** La sesión guarda `PERMISO_AFI_V`, pero no si es total o regional, porque hasta E1 ningún módulo tenía datos por región. P1 lo agrega antes de construir la primera pantalla de afiliados. Si el usuario tiene varios perfiles, cada acción toma el alcance más amplio que le dé alguno (regla 3 de la matriz).
- **Alcance regional sin región = no ve nada.** Si falta el dato, se niega.
- **Región del afiliado (D-E2-3):** afiliado guarda `region_id`, calculada desde la unidad al guardar. Cuando cambia la comuna de una unidad, catalogo publica el evento y afiliado recalcula a sus afiliados en la misma transacción.

## 4. Pantallas

Menú nuevo «Afiliados», visible con V en AFI.

| Acción | Roles (matriz 0.4) | Permiso |
|---|---|---|
| Buscar y ver la ficha | ADM, JBI, BNF, FIN, JFI con alcance total; COO con alcance regional | V |
| Registrar afiliado existente | JBI (D-E2-P1-1) | C y X: es el único perfil con ambos en AFI |
| Modificar la ficha | ADM, JBI, BNF | M |
| Anular un registro erróneo, con motivo | ADM | N |
| Exportar | JBI, JFI | E |

FIN no modifica nada en P1: su único cambio en AFI es la cuenta bancaria (C-07), que llega en E2-P4.

### PT-06 Búsqueda de afiliados

```
Afiliados                                  [ + Registrar afiliado existente ] [ Exportar ▾ ]
+------------------------------------------------------------------------------------------+
| RUT o nombre [______________]  Estado [Vigente ▾]  Situación [Todas ▾]                    |
| Institución [Todas ▾]  Unidad [Todas ▾]  Región [Todas ▾]                      [ Buscar ] |
+------------------------------------------------------------------------------------------+
| RUT          | Nombre ↕                | Situación | Unidad          | Región   | Estado  |
| 11.111.111-1 | Pérez Inventada, Ana    | Activo    | Unidad de prueba| Valparaíso | Vigente |
| 22.222.222-2 | Soto Ficticio, Luis     | Jubilado  | —               | —        | Vigente |
+------------------------------------------------------------------------------------------+
| Mostrando 1 a 20 de 34          « 1 2 »                                                   |
```

### PT-07 Ficha de afiliado

```
Afiliados » Pérez Inventada, Ana
+------------------------------------------------------------------------------------------+
| Ana Pérez Inventada · 11.111.111-1                         [Vigente]  [Habilitada]        |
+------------------------------------------------------------------------------------------+
| [ Personal ]  [ Laboral ]  [ Previsión y salud ]                                          |
|                                                                                          |
|  RUT [11.111.111-1] (no editable)        Nombres [Ana_______________]                     |
|  Apellido paterno [Pérez_______]         Apellido materno [Inventada___]                  |
|  Nacimiento [12-03-1980]   Sexo [F ▾]    Estado civil [Casado ▾]                          |
|  Correo institucional [__________]       Correo personal [__________]                     |
|  Dirección particular [_____________]    Comuna [______ ▾]   Teléfono [______]            |
|  Dirección laboral    [_____________]    Comuna [______ ▾]   Teléfono [______]            |
|                                                                                          |
|  Contactos                                                                                |
|  Nombre [____________]   Correo [____________]   Teléfono [________]                      |
|  Nombre [____________]   Correo [____________]   Teléfono [________]                      |
+------------------------------------------------------------------------------------------+
|                                                              [ Cerrar ]  [ Guardar ]      |
```

- **Laboral:** situación, calidad jurídica, institución, unidad, programa, escalafón, grado, asignación profesional, rol y subrol, «destacado en», fecha de ingreso a la institución, fecha de afiliación y de continuidad.
- **Previsión y salud:** AFP o IPS, y Fonasa o Isapre.
- Las pestañas son un solo formulario y funcionan sin JavaScript. Un contacto se quita vaciando su fila.
- Sin permiso M, la ficha se ve con los campos deshabilitados y el aviso «Puede ver esta ficha, pero no modificarla».

### Registrar afiliado existente

Dos pasos: primero se escribe el RUT. Si la persona ya está en el sistema (por ejemplo, porque es usuaria), se muestran sus datos; si ya es afiliada vigente, no se sigue. Después se completa la misma ficha.

Mensajes [SUGERIDO]:

- «El RUT no es válido».
- «Esta persona ya es afiliada vigente».
- «Las personas a honorarios no pueden afiliarse» (DRS, RN-002).
- «La fecha no puede ser futura».
- «Esta persona no tiene una unidad con comuna: ninguna Coordinación regional la verá» (aviso, no impide guardar).
- «No hay resultados para los filtros» (DRS).
- Confirmaciones: «Afiliado registrado», «Ficha guardada», «Registro anulado».

## 5. Base de datos

| Migración | Contenido |
|---|---|
| `V12__persona_direccion_contacto.sql` | persona.direccion y persona.contacto (diccionario 10.4) |
| `V13__afiliado.sql` | Esquema `afiliado` y tabla afiliado.afiliado (diccionario 10.6), más `region_id` (D-E2-3). Único por persona entre los vigentes no anulados. Índices por estado, unidad y región |

Solo agregan tablas; son compatibles con la versión anterior. persona.persona ya tiene nacimiento, sexo y correo personal desde V5.

## 6. Diseño

- **`Personas`** se amplía con los datos personales, direcciones y contactos. La actualización que hace acceso al guardar un usuario (nombres y correo institucional) sigue igual y no debe borrar los campos nuevos.
- **`AfiliadosServicio`** valida obligatorios, catálogos vigentes y fechas (sección 10.9), y audita. Toda lectura y toda escritura reciben el alcance y lo aplican en la consulta, no después.
- **`BusquedaAfiliados`** resuelve filtros, orden y paginación en la base. La búsqueda por nombre no distingue mayúsculas ni tildes, sin extensiones de PostgreSQL.
- **Ficha fuera del alcance:** responde 404, igual que una que no existe, para no revelar que la persona es afiliada.
- **Logs** sin RUT ni nombres. Las direcciones de las pantallas usan el id del afiliado, nunca el RUT; la búsqueda por RUT o nombre se envía por POST para que no quede en la URL ni en los logs de acceso.

## 7. Pruebas

Cada prueba cita su requisito. Solo RUT y nombres inventados.

| Prueba | Qué verifica |
|---|---|
| `AlcanceActualIT` | Alcance total, regional y suma de perfiles; regional sin región no ve nada |
| `PersonasIT` (existente, se amplía) | Direcciones y contactos; guardar un usuario no borra nacimiento, sexo ni correo personal |
| `AfiliadosIT` | Alta, obligatorios, RUT inválido, honorarios, vigente repetido, fechas, auditoría, anulación |
| `RegionAfiliadoIT` | Región desde la unidad, sin unidad, y recálculo al cambiar la comuna de la unidad |
| `BusquedaAfiliadosIT` | Cada filtro, tildes, paginación y aceptación de RF-AFI-005: la Coordinación solo ve su región |
| `AfiliadosPantallasIT` | Cada perfil de P-04, permitido y denegado; 404 fuera de la región; aceptación de RF-AFI-002; la ficha muestra lo guardado; exportación auditada |
| `ModulosTest` (existente) | Dependencias de afiliado, persona, acceso y comun, sin ciclos |

## 8. Seguridad y datos personales

- Es el primer paso con datos personales de afiliados. Permiso y alcance se validan en el servidor, en la búsqueda, la ficha, el guardado y la exportación.
- Revisión de seguridad antes del pull request (/security-review), porque el paso cambia lo que la sesión guarda para autorizar.
- CSRF activo. Sin librerías nuevas, sin variables nuevas y sin cambios en Jenkins.

## 9. Rama, pull request y reversa

Rama `feature/E2-P1-afiliados` hacia `main`, un commit por paso y un pull request al final, que revisa Mauricio. Para revertir, se revierte el merge; en una base ya migrada, V12 y V13 se deshacen con una migración nueva.

## 10. Pasos

Cada paso termina con `mvn clean verify` en verde y su commit.

| Paso | Contenido |
|---|---|
| P1.1 | Alcance y región del usuario en la sesión, `AlcanceActual`; `AlcanceActualIT` |
| P1.2 | persona: datos personales, direcciones y contactos, con V12; `PersonasIT` |
| P1.3 | Módulo afiliado con V13, servicio, región y evento de unidad; `AfiliadosIT` y `RegionAfiliadoIT` |
| P1.4 | PT-07: ficha, registro de afiliado existente, anulación y menú |
| P1.5 | PT-06: búsqueda con filtro regional y exportación; `BusquedaAfiliadosIT` y `AfiliadosPantallasIT` |
| P1.6 | Revisión de seguridad y documentación: DRS (.md y .docx), diseño, matriz, CLAUDE.md, planes y estado |

## 11. Por confirmar con esta aprobación

| N.º | Propuesta [SUGERIDO] |
|---|---|
| S-1 | Obligatorios al registrar: RUT, nombres, apellido paterno, nacimiento, sexo, institución, situación laboral y fecha de afiliación. La calidad jurídica (Planta o Contrata) es obligatoria para Activo y opcional para Jubilado. La unidad es opcional, con aviso |
| S-2 | El RUT no se edita. Si se registró mal, el Administrador anula la ficha con un motivo y la Jefatura la registra de nuevo |
| S-3 | La ficha tiene una dirección particular, una laboral y varios contactos |
| S-4 | La búsqueda parte mostrando los vigentes. La exportación lleva solo las columnas de la grilla: sin nacimiento, direcciones particulares, contactos, AFP ni Isapre |
| S-5 | P1 no muestra una pestaña Historial. El historial de estados llega en E2-P3, y quién puede ver la auditoría sigue siendo un pendiente de CLAUDE.md |
| S-6 | `indicador_titulo` y `serbima` no se muestran en la ficha hasta resolver PA-07. Sus columnas se crean para que la importación no pierda el dato |

## 12. Pendientes

- **PA-22:** cuál código de dependencia es la unidad. No bloquea P1: las unidades se crean en Catálogos.
- **PA-07:** códigos de IND_TIT y uso de SERBIMA (S-6).
- **Ley 21.719:** finalidad y conservación de los datos de afiliados, y si debe auditarse también quién *consulta* una ficha. P1 audita cambios y exportaciones, no consultas.
