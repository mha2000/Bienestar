# Decisiones del 12-12-2026 sobre el DRS de Bienestar

Estado: **aprobadas por Mauricio el 14-12-2026**, junto con el complemento del final sobre perfiles.

Respuestas y reglas que Mauricio definió el 12-12-2026 sobre las preguntas abiertas (sección 18) y las condiciones del Anexo D.8 del DRS v0.2. Quedaron incorporadas en `DRS-Sistema-de-Bienestar-v0.2.md` (secciones 1, 5.2, 5.3, 6.1, RF-AFI-001, 10.6, 10.8, 18 y Anexo D.8), pero no en el `.docx`.

La agrupación de reglas por proceso toma las RN de la tabla 6.1 y los flujos de la sección 5 del DRS que está en este repositorio (versión del 10-12-2026). Si la versión aprobada el 11-12-2026 cambió esas secciones, hay que contrastarla antes de pasar estas decisiones al DRS.

## Resumen

- Quedaron 8 preguntas abiertas y 3 condiciones de D.8; 5 preguntas frenan el MVP y esperan datos de Mauricio (PA-07, PA-11, PA-12, PA-20 y PA-22).
- PA-26 y PA-28 están respondidas y esperan datos: el nombre del registro de imágenes con el log de Jenkins, y las cuentas contables.
- PA-13, PA-19, PA-25 y las condiciones D.8-5 y D.8-6 quedaron para la fase 2.
- Se resolvieron los choques con las RN-009, RN-033 (temporal) y RN-043, y quién aprueba la afiliación. Sigue abierto RN-026 (jardín, fase 4).

## Preguntas y condiciones del DRS

Una pregunta frena el MVP cuando el DRS la marca «Antes del MVP» (sección 18) o «antes de construir» un módulo del MVP. Las condiciones de D.8 frenan el MVP cuando tocan un módulo de la primera entrega.

| ID | Tema | Área | Plazo en el DRS | Estado al 12-12-2026 |
| --- | --- | --- | --- | --- |
| PA-02 | ¿Los afiliados acceden en el MVP? Se asume portal en fase 2 | Jefatura de Bienestar | Antes del MVP | Cerrada el 12-12-2026: el acceso de afiliados queda para la segunda fase |
| PA-03 | Perfil de cada cargo, en especial registro y validación | Jefatura de Bienestar | Antes del MVP | Cerrada el 12-12-2026: una jefatura valida el proceso, tres personas ingresan información y un apoyo asiste al equipo (cubre ausencias, corrige, busca, consulta y llama al afiliado) |
| PA-07 | Significado de UNR, PSGS, PCGS, SERBIMA, «Duplo» y códigos de IND\_TIT | Jefatura de Bienestar | Antes del MVP | Sí. Revisada el 12-12-2026: UNR es la Unidad Nacional de Remuneraciones, que paga las remuneraciones, envía las planillas de descuento de los afiliados y recibe la nómina de afiliados a descontar. SERBIMA es el servicio de bienestar del magisterio (docentes), de los años 2000; probablemente ya no funciona. PSGS, PCGS, el parentesco «Duplo» y los códigos 0, 1, 2, 3 y 5 de IND\_TIT quedan pendientes: Mauricio subirá los códigos más adelante |
| PA-08 | Definiciones formales de afiliado, beneficio y subsidio | Jefatura de Bienestar | Antes del MVP | Cerrada el 12-12-2026: las definiciones formales de afiliado, beneficio y subsidio están en el Documento de beneficios de afiliados, que se convertirá en una tabla paramétrica donde esos datos se registran cada año |
| PA-22 | Institución como agrupación de unidades y código de dependencia | Jefatura de Bienestar | Antes del MVP | Sí. Revisada el 12-12-2026: la institución de los afiliados se agregará en la tabla de instituciones de beneficios. Cuál de los dos códigos de dependencia es la unidad queda pendiente: Mauricio subirá los códigos más adelante |
| PA-23 | Validar los catálogos de estados propuestos | Jefatura de Bienestar | Antes del MVP | Cerrada el 12-12-2026. Solicitud: Recepcionado, En revisión, Aprobado, Rechazado, Enviado al banco (nuevo, antes de Pagado), Pagado, Rechazado por el banco (nuevo, alternativa a Pagado cuando el archivo de confirmación del banco no trae el RUT y la cuenta de transferencia) y Anulado. Sin cambios: estado de afiliación (Vigente, Renunciado, Fallecido), situación laboral (Activo, Pasivo, Jubilado; el 12-12 quedó que Pasivo y Jubilado son lo mismo y se unifican), marcas moroso y habilitado, y motivos de baja. Cargas: Pendiente de certificado, Aprobada y Rechazada, más la vigencia; se exige subir un certificado o documento que acredite que la persona es carga |
| PA-21 | Afiliados a honorarios en los datos de origen y sus saldos | Jefatura de Bienestar | Antes de migrar | Cerrada el 12-12-2026: los afiliados a honorarios y sus saldos no se migran |
| PA-27 | Copias de FileMaker o planillas de 2023 a 2025 | Jefatura de Bienestar | Antes de migrar | Cerrada el 12-12-2026: los datos de FileMaker y de las planillas 2023 a 2025 sí se migran al sistema nuevo |
| PA-05 | Documentos que se firman con FirmaGob y quién firma | Jefatura de Bienestar | Fase 2 | Cerrada el 12-12-2026: las resoluciones se firman con FirmaGob, la firma electrónica del Estado, y las firma la jefa de Bienestar |
| PA-14 | Cálculo del aporte de jardín infantil | Jefatura de Bienestar | Fase 4 | No. Cerrada el 12-12-2026: el aporte de jardín infantil es un monto definido en el documento del directorio de Bienestar (el mismo de PA-08), que pasará a la tabla paramétrica anual |
| D.8-3 | Operación desde el 01-01-2028 sin la segunda parte (AUD-10 a AUD-12) | Jefatura de Bienestar | Crítica | Cerrada el 12-12-2026: mientras no estén en el sistema, el presupuesto, los estados financieros, los préstamos, la planilla de descuentos, el seguro, los convenios, la contabilidad y la conciliación bancaria se siguen llevando como hoy, en planillas. Mauricio indicó que esos procesos entrarían al sistema en dos o tres meses |
| D.8-4 | Hacer obligatorios el conflicto de interés y la segregación (AUD-18, AUD-20) | Jefatura de Bienestar | Crítica | Cerrada el 12-12-2026: se aceptan los dos controles obligatorios (nadie aprueba una solicitud en la que tenga interés y el perfil Contador no elimina registros); entran en los perfiles de E1 |
| PA-11 | Formatos y muestras de UNR, banco, cartola, aportes, prestaciones, SIGFE y SUSESO | Jefatura de finanzas | Antes del MVP (banco, aportes, prestaciones) | Sí. Revisada el 12-12-2026: Mauricio conseguirá el formato y una muestra de los archivos de banco, aportes y prestaciones. Queda pendiente de esa entrega. Lo que ya se sabe: el listado de transferencias al banco lleva al menos el RUT del afiliado, la cuenta corriente, el tipo de cuenta y el monto a transferir |
| PA-12 | Montos de aportes en UF y prima | Jefatura de finanzas | Antes del MVP | Sí. El 12-12-2026 Mauricio la dejó para revisarla el lunes 14-12-2026 |
| PA-32 | Perfiles en pagos, doble aprobación y aviso al cambiar la cuenta (con Bienestar) | Jefatura de finanzas | Antes del MVP | Cerrada el 12-12-2026: la jefa de Bienestar puede aprobar y generar beneficios, y cancelarlos o eliminarlos; el perfil Finanzas puede generar pagos; el jefe de Finanzas puede enviar al banco el listado de transferencias electrónicas, que lleva al menos el RUT del afiliado, la cuenta corriente, el tipo de cuenta y el monto a transferir; el perfil Beneficios puede crear, modificar y aprobar solicitudes; los pagos requieren doble aprobación. La cuenta de transferencia queda en el perfil del afiliado: en el MVP se hace una carga masiva de las cuentas, la unidad de Finanzas puede actualizarlas, y el registro por el propio afiliado queda para cuando los afiliados entren al sistema (fase 2). Debe existir un log de todas las modificaciones que hace cualquier perfil, incluido el afiliado; el DRS ya lo cubre con RF-ACC-005, RNF-008 y la tabla auditoria.evento. Todo cambio de la cuenta de transferencia se notifica al afiliado, también cuando lo hace el propio afiliado (para que se entere a tiempo si no fue él), y en ese caso se avisa además a Finanzas |
| PA-19 | ¿Primas, traspasos y reportes del seguro siguen en el sistema? | Jefatura de finanzas | Fase 2 | No. El 12-12-2026 quedó marcada para la fase 2 |
| PA-25 | Cargas de remuneraciones: frecuencia, formato e instituciones | Jefatura de finanzas | Fase 2 | No. El 12-12-2026 quedó marcada para la fase 2 |
| PA-24 | ¿Quién provee la infraestructura Kubernetes con Portainer? | TI | Antes del MVP | Cerrada el 12-12-2026: hay tres ambientes, desarrollo, QA y operaciones, y los provee TI del Ministerio en su propio data center |
| PA-26 | Repositorio de artefactos y retención de logs | DevOps | Antes del MVP | Respondida el 12-12-2026: el despliegue se hace con Jenkins, el pipeline pasa por Sonar, validación de código y análisis de vulnerabilidades, y la imagen queda en un registro de imágenes para el despliegue; los logs se conservan un mes. Solo falta que Mauricio confirme el nombre del registro de imágenes y suba el log de Jenkins con los pasos del pipeline |
| PA-29 | Accesibilidad WCAG 2.2 o 2.1 y Google Analytics | Arquitectura y Seguridad TI | Antes del MVP | Cerrada el 12-12-2026: rige lo decidido en D-4, WCAG 2.2 AA y sin Google Analytics |
| PA-17 | Responsable y objetivos de respaldo y recuperación | TI | Antes del piloto | Cerrada el 12-12-2026: la base de datos se respalda todos los días y el sistema se debe recuperar en 24 horas laborales. No se nombró un responsable; la infraestructura la provee TI del Ministerio (PA-24) |
| PA-09 | Reglamento, topes, nemónicos completos, tope anual y códigos contables | Jefatura de beneficios | Antes del MVP | Cerrada el 12-12-2026: Mauricio tiene el reglamento con los topes vigentes; el único registro de la exportación de nemónicos fue un error en la carga de datos; el tope anual por afiliado se mantiene, es variable y lo define el consejo o el directorio de Bienestar; y se mantiene la codificación contable del otro sistema de salud para revisar coberturas |
| PA-20 | Beneficios médicos y código de cada subsidio, incluido nacimiento | Jefatura de beneficios | Antes del MVP | Sí. Revisada el 12-12-2026: qué beneficios son médicos y el código de cada subsidio, incluido nacimiento, están en una tabla que Mauricio va a entregar. Queda pendiente de esa entrega |
| PA-10 | ¿Cuándo un beneficio es duplicado? (19 casos en los DBF) | Jefatura de beneficios | Antes del piloto | Cerrada el 12-12-2026: un afiliado puede pedir N beneficios, el total no puede superar el tope anual, y no se pueden repetir las boletas (la misma boleta en dos solicitudes es duplicado) |
| PA-15 | Metas de SLA por actividad | Jefatura de beneficios | Fase 2 | Cerrada el 12-12-2026: los plazos de atención son variables y quedan en el módulo de configuración de parámetros que define el Consejo, que administra todos esos valores |
| PA-28 | Cuentas del comprobante de egreso, observación y recepción conforme | Contabilidad | Antes de construir PAG | Sí, módulo de pagos. Respondida el 12-12-2026: las cuentas contables se dividen en dos grupos, un código para afiliados de Isapre y otro para FONASA, y ya están asociadas a los nemónicos, que las clasifican según Isapre o FONASA; la observación bajo el nombre es un texto fijo; en los depósitos no se exige recepción conforme, basta con el archivo del banco que confirma la transferencia. Pendiente: que Mauricio cargue las cuentas contables con los datos exactos |
| PA-31 | Cuota social: monto no descontado, parciales, moneda, jubilados y aporte institucional (con Bienestar) | Contabilidad | Antes del MVP | Cerrada el 12-12-2026: el archivo de no descontados no informa el monto; no hay descuentos parciales, la cuota social se descuenta toda o nada, y si se acumulan varias cuotas deben pagarse todas juntas; la cuota es en pesos; si el afiliado no paga, no se le pueden dar nuevos beneficios hasta que pague; los jubilados y pasivos pagan la cuota con una transferencia al banco o con un pago manual directo en la oficina de Finanzas; el aporte institucional y el del afiliado se separan solo a nivel de cuenta contable |
| D.8-1 | Completar lo incorporado el 10-12 (AUD-13 y AUD-19), que depende de PA-31 y PA-32 | Contabilidad y finanzas | Crítica | Sí. Revisada el 12-12-2026: lista para completar AUD-13 y AUD-19 con las respuestas de PA-31 y PA-32, ambas cerradas; no requiere nada nuevo de Mauricio |
| PA-01 | Tamaño y composición del equipo de desarrollo | Jefatura del proyecto | Antes del MVP | Cerrada el 12-12-2026: dos desarrolladores, uno senior y uno junior |
| PA-16 | ¿Se aceptan las metas no funcionales sugeridas? | Jefatura del proyecto | Antes del MVP | Cerrada el 12-12-2026: se aceptan las metas sugeridas |
| PA-13 | Alcance líquido, amortización y si Consejo y directorio son lo mismo | Consejo | Fase 2 | No. El 12-12-2026 quedó marcada para la fase 2 |
| D.8-2 | Elegibilidad y caducidad del derecho a pedir un beneficio (AUD-01, AUD-02) | Jurídica y Jefatura de beneficios | Crítica | Cerrada el 12-12-2026: un ex afiliado no puede pedir beneficios, y el beneficio se puede pedir hasta el 31 de diciembre de cada año |
| D.8-6 | Reglamento particular y validación de D.2 y D.6 | Jurídica | Sin plazo en D.8 | No directamente; lo necesita D.8-2. El 12-12-2026 quedó pendiente para la fase 2, cuando los afiliados empiecen a usar el sistema, junto con la validación de DS 28 y el Compendio SUSESO |
| D.8-5 | Evaluación de datos personales y regularizar AUD-30 | Responsable de datos personales | Crítica | No frena el código, pero el DRS la marca urgente. El 12-12-2026 Mauricio la dejó para la fase 2, junto con la revisión de la Ley 21.719 |

## Reglas por proceso

Las reglas RN son las de la tabla 6.1 del DRS. Las marcadas «12-12» se definieron el 12-12-2026 y todavía no están en el DRS.

### Reglas generales (todos los procesos)

- RN-030 y RN-031: toda búsqueda y reporte se exporta a Excel y CSV, y filtra por sus campos, categoría y año o rango de fechas.
- RN-032 \[sugerida\]: ningún registro de negocio se elimina físicamente.
- RN-033 \[sugerida\]: quien registra no aprueba ni autoriza el pago de lo registrado. Por el momento no se aplica a las solicitudes (choque 4, decidido el 12-12).
- 12-12 (PA-32): queda un log de todas las modificaciones que hace cualquier perfil, incluido el afiliado.
- 12-12 (D.8-4): nadie aprueba una solicitud en la que tenga interés, y el perfil Contador no elimina registros.
- 12-12 (PA-17 y PA-26): la base de datos se respalda todos los días, el sistema se recupera en 24 horas laborales y los logs se conservan un mes.

### PR-01 Ingreso al sistema

- RN-001: el ingreso exige usuario y contraseña propios (MVP), autorización en el sistema y aprobación de Bienestar.
- RN-039: al tercer intento fallido la cuenta se bloquea 15 minutos.
- RN-047: contraseña de al menos 12 caracteres, temporal en el primer ingreso, sin caducidad periódica.
- 12-12 (PA-02): los afiliados no entran al sistema en el MVP; su acceso queda para la fase 2.

### PR-02 Incorporación, desafiliación y cargas

- RN-002: una persona a honorarios no puede ser afiliada.
- 12-12: el afiliado debe ser un funcionario a contrata o de planta, y debe completar el formulario de afiliación.
- 12-12: el jubilado es otro tipo de afiliado y es la excepción a la regla anterior. Se puede afiliar si fue funcionario del Ministerio, y también debe completar el formulario de afiliación. Se puede afiliar haya estado afiliado a Bienestar antes de jubilar o no. El DRS lo trata como situación laboral (Activo, Pasivo, Jubilado) y RN-045 dice cómo paga la cuota social, pero no dice cómo se afilia. El 12-12 quedó que pasivo y jubilado son lo mismo, así que el catálogo de situación laboral debe unificar Pasivo y Jubilado en un solo valor.
- 12-12: el registro del jubilado lleva una marca que indica que no estuvo afiliado antes de jubilar. La tabla afiliado.afiliado del modelo de datos del DRS no tiene ese campo, así que hay que agregarlo, por ejemplo como un valor sí o no.
- 12-12: la afiliación la aprueba la jefa de Bienestar. Ver el choque 5.
- 12-12: con esa aprobación, un funcionario con perfil Beneficios registra al afiliado en el sistema.
- RN-007: toda desafiliación exige motivo y fecha.
- RN-034: la renuncia es voluntaria, por escrito, y el Consejo la resuelve en su sesión siguiente.
- RN-035: quien se desafilia no recupera sus aportes.
- RN-012 y RN-013: la carga requiere aprobación de Bienestar antes de usarse, y su vencimiento se avisa un mes antes y luego cada semana.
- 12-12 (PA-23): la carga queda Pendiente de certificado, Aprobada o Rechazada, y se exige subir un certificado o documento que acredite que es carga.
- 12-12 (PA-21): los afiliados a honorarios y sus saldos no se migran.

### PR-03 Solicitud de beneficios

- RN-003: solo un afiliado vigente y habilitado recibe beneficios.
- RN-004: beneficios médicos y de catástrofe desde el mes siguiente a la afiliación; los demás, tras 6 meses.
- RN-006 \[supuesto\]: la carga debe estar vigente en la fecha del gasto.
- RN-009: reemplazada el 12-12. Ya no vale «no se bloquea por beneficio duplicado»: no puede haber boletas duplicadas (choque 1, decidido).
- RN-010: el reembolso es el mínimo entre copago por porcentaje, tope de reembolso y saldo anual.
- RN-011: los beneficios se entregan dentro de un proceso anual abierto.
- 12-12 (PA-10): un afiliado puede pedir N beneficios, el total no supera el tope anual, y una boleta no se puede repetir en dos solicitudes.
- 12-12 (D.8-2): un ex afiliado no puede pedir beneficios, y el beneficio se pide hasta el 31 de diciembre de cada año.
- 12-12 (PA-31): si el afiliado no paga la cuota social, no se le dan beneficios nuevos hasta que pague.
- 12-12 (PA-32): el perfil Beneficios crea, modifica y aprueba solicitudes; la jefa de Bienestar aprueba y genera beneficios, y los cancela o elimina.
- 12-12 (PA-23): la solicitud pasa por Recepcionado, En revisión, Aprobado o Rechazado, Enviado al banco, Pagado o Rechazado por el banco, y Anulado.

### Pagos y comprobante de egreso (sin flujo propio en la sección 5)

- RN-040: una cuenta bancaria sin aprobar no entra en una nómina de pago.
- RN-043: reemplazada el 12-12. Ya no vale que Beneficios genere el pago: el pago lo genera siempre Finanzas (choque 2, decidido).
- RN-044: el aviso al afiliado sale cuando el banco deposita, según la cartola cargada.
- RN-046: las cuentas bancarias las aprueba el jefe de Finanzas.
- RN-048: cada pago se identifica en la cartola por el RUT y el tipo de movimiento.
- RN-038 \[supuesto\]: en el comprobante de egreso el total del debe es igual al del haber.
- 12-12 (PA-32): el perfil Finanzas genera los pagos, y el jefe de Finanzas envía al banco el listado de transferencias, con al menos RUT, cuenta, tipo de cuenta y monto. Los pagos requieren doble aprobación.
- 12-12 (PA-32): la cuenta de transferencia está en el perfil del afiliado. En el MVP se cargan todas de una vez y Finanzas puede actualizarlas.
- 12-12 (PA-32): todo cambio de la cuenta de transferencia se avisa al afiliado; si lo hace el propio afiliado, se avisa además a Finanzas.
- 12-12 (PA-23): queda Rechazado por el banco cuando el archivo de confirmación no trae el RUT y la cuenta de transferencia.
- 12-12 (PA-28): las cuentas contables son dos, Isapre y FONASA, ya asociadas a los nemónicos; la observación es un texto fijo, y en los depósitos basta el archivo del banco, sin recepción conforme.
- 12-12 (PA-05): las resoluciones las firma la jefa de Bienestar con FirmaGob.

### Aportes y cuota social (sin flujo propio en la sección 5)

- RN-005: la cuota social impaga deja al afiliado No habilitado.
- RN-041: cada mes remuneraciones entrega lo descontado, que deja la cuota pagada, y los no descontados, que la dejan pendiente.
- RN-042: un cargo pendiente se regulariza con pagos manuales registrados en el sistema.
- RN-045: jubilados y pasivos pagan con pago manual o transferencia.
- 12-12 (PA-31): la cuota se descuenta toda o nada, sin pagos parciales; si se acumulan varias, se pagan todas juntas; es en pesos, y el archivo de no descontados no trae el monto.
- 12-12 (PA-31): jubilados y pasivos pagan por transferencia al banco o en la oficina de Finanzas; el aporte institucional y el del afiliado se separan solo en la cuenta contable.
- Pendiente: los montos de aportes en UF y la prima (PA-12), que revisas el lunes 14-12.

### PR-04 Préstamos (fase 2)

- RN-015 a RN-019: más de 6 meses de afiliación, cuota al día al mes anterior, 50% del primer préstamo pagado para pedir otro, dos avales con alcance líquido que se liberan al pagar.
- RN-020 a RN-022: tope anual del Consejo, plazos de 6, 12, 18 o 24 meses, y tasa del directorio de Bienestar (PA-13, para la fase 2).
- 12-12 (D.8-3): mientras no entre al sistema, sigue en planillas.

### PR-05 Convenios y descuentos (fases 2 y 3)

- RN-014: los descuentos voluntarios no superan el 15% del total haber.
- 12-12 (D.8-3): convenios y planilla de descuentos siguen en planillas hasta entrar al sistema.

### Seguro complementario (sin flujo propio en la sección 5)

- RN-023: la inclusión en el seguro procede al mes siguiente de la afiliación, con el descuento ya reflejado.
- 12-12 (D.8-3): sigue en planillas hasta entrar al sistema.

### PR-06 Sala cuna y jardín (fase 4)

- RN-025: sala cuna cubre 100% hasta el arancel tope, hasta los 24 meses.
- RN-026: jardín, porcentaje del arancel según ingreso per cápita. Ver el choque 3.
- RN-027: cada niño lo postula una sola persona.
- RN-028: las coordinaciones regionales solo ven su región y no pagan.
- RN-029: una postulación incompleta no se puede enviar.
- 12-12 (PA-14): el aporte de jardín es un monto del documento del directorio de Bienestar, que pasará a la tabla paramétrica anual.

### PR-07 Conciliación bancaria (fase 3)

- RN-024: un pareo N a N solo se acepta con neto cero.
- 12-12 (D.8-3): sigue en planillas hasta entrar al sistema.

### Consejo y sus parámetros (sin flujo propio en la sección 5)

- RN-008: reglas, porcentajes y topes se configuran por año, y no se modifican los ya aplicados.
- RN-036: el Consejo sesiona con mayoría absoluta; el acta se firma y se aprueba en la sesión siguiente.
- RN-037 \[sugerida\]: toda regla o parámetro referencia el acuerdo que la aprueba.
- 12-12 (PA-15): los plazos de atención son variables y quedan en el módulo de parámetros que define el Consejo.
- 12-12 (PA-09): el tope anual por afiliado es variable y lo define el Consejo o el directorio de Bienestar.
- 12-12 (PA-08): las definiciones de afiliado, beneficio y subsidio pasan a una tabla paramétrica que se registra cada año.

### Choques con el DRS (solo queda abierto el 3, de la fase 4)

1. Duplicados: RN-009 dice que no se bloquea por beneficio duplicado; el 12-12 (PA-10) quedó que una boleta no se puede repetir. Decidido el 12-12: no puede haber boletas duplicadas, y eso reemplaza a RN-009.
2. Quién genera el pago: RN-043 deja el pago en Beneficios; el 12-12 (PA-32) quedó que el perfil Finanzas genera los pagos y el jefe de Finanzas los envía al banco. Decidido el 12-12: el pago lo genera siempre Finanzas, y eso reemplaza a RN-043.
3. Aporte de jardín: RN-026 lo calcula por ingreso per cápita; el 12-12 (PA-14) quedó como un monto fijo del directorio. Es fase 4, así que no frena el MVP.
4. Registrar y aprobar: RN-033, sugerida, separa quien registra de quien aprueba; el 12-12 (PA-32) quedó que el perfil Beneficios crea y aprueba solicitudes. Decidido el 12-12, por el momento: la misma persona del perfil Beneficios puede crear y aprobar la misma solicitud. Es una decisión temporal frente a RN-033, que era sugerida.
5. Quién aprueba la afiliación: decidido el 12-12. El Consejo deja de resolver la incorporación y la aprueba solo la jefa de Bienestar; hay que ajustar la sección 5.2, RF-AFI-001 y el vínculo de la solicitud de incorporación con el acuerdo del Consejo. AUD-03 basaba la resolución del Consejo en el DS 28, así que conviene validarlo con Jurídica. RN-034 no cambia, porque trata solo la renuncia.

## Complemento del 14-12-2026: perfiles y doble aprobación

Decidido por Mauricio el 14-12-2026, para completar PA-03 y PA-32 en la sección 4 del DRS y en la matriz de permisos 0.3:

- La jefa de Bienestar es el perfil Supervisor, que pasa a llamarse Jefatura de Bienestar.
- Beneficios reemplaza a Registro y validación; las tres personas que ingresan información y el apoyo usan ese perfil.
- Finanzas es el perfil Contador, renombrado, y no elimina registros (RN-057).
- Se agrega el perfil Jefe de Finanzas: aprueba las cuentas bancarias (RN-046), da una de las aprobaciones de cada pago y envía al banco el listado de transferencias.
- Las dos aprobaciones de cada pago (RN-054) son de la Jefatura de Bienestar y del Jefe de Finanzas, personas distintas de quien generó la nómina.

En el DRS se renombraron los actores de los requisitos, los casos de uso y la semilla de perfiles (10.8). Se conservan con los nombres antiguos los registros históricos: el hallazgo AUD-20 y el estado de D.8-4. RNF-015 queda con los objetivos de PA-17.

El .docx del DRS se actualizó el 14-12-2026. Queda pendiente definir qué cuenta como «interés» en RN-057.
