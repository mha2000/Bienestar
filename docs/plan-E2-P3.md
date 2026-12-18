# Plan del paso E2-P3 · Estados, morosidad, habilitación y desafiliación

Estado: **aprobado por Mauricio el 18-12-2026, con S-1 a S-5 (S-4 cambia: sin aviso)** · Fecha: 18-12-2026

Avance (18-12-2026): P3.1 a P3.4 hechos y verificados con `mvn clean verify`.

Ajustes al implementar:

- P3.1: el historial guarda quién hizo el cambio por su id (`cambiado_por`); `afiliado` no depende de `acceso` y no puede mostrar su nombre. La pantalla de P3.3 resuelve cómo mostrarlo.
- P3.3: el estado y el historial van en una pantalla propia, «Estado e historial», que se abre desde la ficha, y no en una pestaña: las pestañas de la ficha están dentro de su formulario y los de morosidad, renuncia y baja no pueden anidarse.
- P3.3: para mostrar quién hizo cada cambio, `comun` publica `NombresDeUsuarios` (solo el nombre) y `acceso` la implementa; afiliado sigue sin depender de acceso.
- P3.3: el respaldo de la solicitud de renuncia se descarga desde la misma pantalla, siempre como archivo adjunto.
- P3.2: una renuncia resuelta con «acepta» fija la fecha de baja y el estado Renunciado en la misma transacción; con «rechaza» no cambia nada y se puede presentar otra solicitud. Si el afiliado deja de estar vigente mientras espera al Consejo, ya no se acepta la baja.
- P3.4: revisión de seguridad de todo E2-P3, sin hallazgos. Se comprobó: permiso en cada ruta (V para ver y descargar; M y X para morosidad, resolución y baja; C para la solicitud) y el mismo control en el servicio; alcance por región (fuera de la región, 404, también en la descarga); una desafiliación de otro afiliado en la dirección da 404; descarga siempre como archivo adjunto, con tipo detectado por su contenido y `nosniff`; versión comprobada en cada cambio; consultas con parámetros; formularios con token CSRF y textos escapados (sin `th:utext`); los datos viajan en el cuerpo del POST; el historial solo muestra el nombre de quien cambió; el registro y la auditoría no guardan datos personales.
- P3.2: el acuerdo debe ser de una sesión de fecha igual o posterior a la solicitud (RN-034: el Consejo resuelve en su sesión siguiente).
- P3.2: el respaldo de la solicitud de renuncia se guarda como documento de tipo SOLICITUD_RENUNCIA; es obligatorio.
- P3.1: una desafiliación puede tener a lo más una renuncia pendiente de resolución por afiliado (índice único parcial en V18). · Aprueba: Mauricio (etapa MVP)

Parte de docs/plan-E2.md (paso E2-P3) y depende de E2-P1. Usa RF-AFI-003 y RF-AFI-004, RN-003, RN-005, RN-007, RN-032, RN-034, RN-035 y RN-037, D-E2-2 y el módulo Consejo (P5). Responde a lo ya decidido: sin habilitación manual excepcional en E2 (S-2 del plan de E2) y solo la renuncia exige acuerdo del Consejo (S-3).

## 1. Objetivo y comprobación

Que la Jefatura de Bienestar mantenga por separado el estado de afiliación, la morosidad y la habilitación de cada afiliado, con su historial; y que una desafiliación quede registrada con su motivo, su fecha y, en las renuncias, la resolución del Consejo.

Se comprueba con `mvn clean verify` en verde (cobertura de 80 % o más) y esta prueba manual, con datos inventados:

1. La Jefatura marca moroso a un afiliado, con motivo: la ficha pasa a «No habilitado» y el historial muestra el cambio, quién lo hizo y el motivo.
2. Lo desmarca: vuelve a «Habilitado».
3. Beneficios registra la solicitud de renuncia de un afiliado, con la fecha y el respaldo. El afiliado sigue vigente.
4. La Jefatura intenta dar la baja sin resolución: el sistema la rechaza. Enlaza el acuerdo del Consejo, registra «acepta» y la fecha de baja: el afiliado queda «Renunciado» y conserva su historial.
5. La Jefatura da de baja a otro por fallecimiento, sin Consejo: queda «Fallecido».

## 2. Lo que ya existe

`afiliado.afiliado` ya tiene `estado_afiliacion` (Vigente, Renunciado, Fallecido), `moroso`, `habilitado`, `fecha_renuncia` y el motivo de anulación (E2-P1). La ficha muestra el estado y la habilitación, pero nada los cambia ni guarda su historial. «Anular» (N) es otra cosa: borra una ficha registrada por error.

## 3. Diseño

**Habilitación.** Se calcula: habilitado si y solo si la afiliación está vigente y no es morosa (RN-003, RN-005). Se guarda en `habilitado` y se recalcula cada vez que cambia el estado o la morosidad. No hay habilitación manual (S-2 de E2).

**Historial.** `afiliado.estado_historial` (sección 10.6 del DRS): una fila por cada cambio de estado, de morosidad o de habilitación, con valor anterior y nuevo, quién, cuándo y el motivo. Se escribe en la misma transacción del cambio, además de la auditoría general.

**Morosidad manual (D-E2-2).** La Jefatura la marca o la quita, siempre con motivo. En E4 la marcará el proceso de descuentos; la pantalla y el historial no cambian.

**Desafiliación.** `afiliado.desafiliacion`, con folio anual (`Folios`, proceso Desafiliación):

| Motivo | Cómo se registra |
|---|---|
| Renuncia | Beneficios registra la solicitud escrita, con su fecha y respaldo adjunto. La Jefatura enlaza el acuerdo del Consejo, registra la resolución (acepta o rechaza) y, si acepta, la fecha de baja. Mientras no hay resolución, el afiliado sigue vigente |
| Fallecimiento, desvinculación, no pago de aporte, permiso sin goce de sueldo, otro | La Jefatura elige el motivo, indica la fecha y confirma. «Otro» exige detalle |

- La baja queda con el estado de afiliación que corresponda y no se borra nada (RN-032).
- Quien se desafilia no tiene derecho a devolución de aportes (RN-035): la regla queda en el DRS; la pantalla no la muestra ni calcula nada (S-4).
- Los préstamos con saldo generan alerta (RF-AFI-004): los préstamos no existen todavía; se agrega cuando se construyan.
- Una persona dada de baja puede volver a afiliarse con una solicitud nueva (E2-P2): la restricción de una afiliación vigente por persona ya lo permite.

**Quién (matriz 0.4, P-04).**

| Acción | Perfil | Exige |
|---|---|---|
| Ver estado e historial | Los que ven la ficha, incluida la Coordinación regional en solo lectura | V |
| Marcar o quitar la morosidad | Jefatura | M y X con un mismo perfil |
| Registrar la solicitud de renuncia | Beneficios y Jefatura | C |
| Resolver la renuncia y dar de baja; baja por otros motivos | Jefatura | M y X con un mismo perfil |

Beneficios no resuelve ni da de baja: tiene C y M, pero no X.

**Módulos.** afiliado agrega la dependencia hacia **consejo** (el acuerdo) y usa `Acuerdos.recientes` para ofrecer la lista, como en P6B.

## 4. Pantallas

En la ficha del afiliado (PT-07), que ya existe: una pestaña nueva **Historial** y un panel de estado, sin salir de la ficha.

```
Ficha · Ana Pérez Inventada                              [ Vigente ] [ No habilitado ]
+---------------------------------------------------------------------------------+
| [ Personal ] [ Laboral ] [ Previsión y salud ] [ Historial ]                    |
+---------------------------------------------------------------------------------+
| Estado de la afiliación                                                         |
|  Morosidad: Sí (desde 17-12-2026)                       [ Quitar morosidad ]    |
|  Motivo [______________________]                                                |
|                                                                                 |
| Desafiliación                                                 [ Registrar... ]  |
|  2026-3 · Renuncia · solicitada 10-12-2026 · pendiente de sesión del Consejo    |
+---------------------------------------------------------------------------------+
| Historial                                                                       |
| 17-12-2026 14:02  Morosidad    No → Sí   Cuota social impaga   J. Inventada     |
| 17-12-2026 14:02  Habilitación Sí → No   (por morosidad)       Sistema          |
+---------------------------------------------------------------------------------+
```

La desafiliación se registra en una pantalla propia, que se abre desde la ficha, con los datos de la tabla de la sección 3.

## 5. Base de datos

`V18`: amplía el estado de afiliación para las bajas que no son renuncia ni fallecimiento (ver S-1), y crea `afiliado.estado_historial` y `afiliado.desafiliacion` (sección 10.6 del DRS). Solo agrega tablas y relaja una restricción.

## 6. Pruebas

- Habilitación: moroso o dado de baja no queda habilitado; al quitar la morosidad de un afiliado vigente, vuelve a estarlo.
- Cada cambio deja su fila de historial con motivo y quién lo hizo, y se revierte entero si algo falla.
- Renuncia: sin solicitud, sin acuerdo o sin resolución «acepta», no hay baja (aceptación de RF-AFI-004); con rechazo, sigue vigente.
- Otras bajas: «otro» sin detalle se rechaza; fecha de baja no futura ni anterior a la afiliación.
- Una baja confirmada conserva su historial y no se puede dar de baja dos veces.
- Quién puede qué, con cada perfil (Beneficios no resuelve; Jefe de Finanzas ni Finanzas cambian nada; Coordinación regional solo ve, y solo en su región).
- Revisión de seguridad antes del pull request.

## 7. Pasos

Rama `feature/E2-P3-estados`, que parte de `feature/E2-P2-incorporacion` porque ambas tocan el servicio de afiliados; su pull request se abre después de integrar el de E2-P2. Un commit por paso, con `mvn clean verify` en verde.

| Paso | Contenido |
|---|---|
| P3.1 | V18, historial, morosidad manual y habilitación calculada |
| P3.2 | Desafiliación: solicitud de renuncia, resolución con el acuerdo del Consejo y baja por los otros motivos |
| P3.3 | Pantallas: pestaña Historial, panel de estado y registro de la desafiliación |
| P3.4 | Revisión de seguridad y documentación |

## 8. Por confirmar con esta aprobación

| N.º | Propuesta [SUGERIDO] |
|---|---|
| S-1 | Aprobada. El estado de afiliación suma **Desafiliado** para no pago de aporte, desvinculación, permiso sin goce de sueldo y otro. Renunciado y Fallecido se mantienen para sus motivos. El motivo exacto queda en la desafiliación |
| S-2 | Aprobada. La Jefatura puede registrar también la solicitud de renuncia (Beneficios la registra, pero no siempre estará) |
| S-3 | Aprobada. Una baja no se deshace. Si se dio por error, la Jefatura la corrige con la anulación del registro (N) y la persona vuelve a afiliarse con una solicitud nueva |
| S-4 | **Cambia:** la pantalla no muestra aviso sobre la devolución de aportes (RN-035); la regla queda solo en el DRS |
| S-5 | Aprobada. La fecha de baja no puede ser futura ni anterior a la fecha de afiliación; la de la solicitud de renuncia, tampoco futura |

## 9. Pendientes

- **Alerta por préstamos con saldo:** se agrega cuando existan los préstamos.
- **Aviso a la persona** cuando la dan de baja o la marcan morosa: no está en el DRS y no se incluye. La persona recibe hoy avisos solo por cambio de datos personales (D-E2-P1-4).
- **Si una renuncia rechazada** puede volver a solicitarse: se permite una solicitud nueva.
