# Requisitos · Sistema de Bienestar

Versión: 0.2 con los cambios del 12-12 y del 14-12-2026 (aprobada de forma provisional para generar el MVP) · Fecha: 14-12-2026 · Responsable del producto: <nombre, pendiente>

Origen: docs/DRS-Sistema-de-Bienestar-v0.2.md. Este archivo es un resumen con el formato de la plantilla; los flujos, validaciones, procesos, pantallas y modelo de datos están en el DRS. Si difieren, rige el DRS y se avisa.

Marcas: [SUPUESTO] se asume por falta de dato · [SUGERIDO] no está en los insumos y requiere validación · PA-nn pregunta abierta.

## 1. Objetivo
Bienestar administra beneficios, subsidios, préstamos, atención social, salas cuna y jardines con FileMaker y Excel. Esto no garantiza la integridad ni la oportunidad de la información y dificulta la operación, el control de gestión y los reportes. Además, el sistema actual en FileMaker 3.1 solo puede contener un año de datos, y se requieren al menos 5. En 2022 había unos 2.942 afiliados y 1.870 cargas (4.812 beneficiarios).

Cómo se sabe que se cumplió (metas [SUGERIDO]):

| ID | Objetivo (insumo) | Indicador | Meta [SUGERIDO] |
|---|---|---|---|
| OBJ-01 | Información de afiliados centralizada y consistente | Registros operativos fuera del sistema (FileMaker, Excel) en módulos entregados | 0 desde el 01-01-2028 |
| OBJ-02 | SLA en actividades operativas | Solicitudes con fecha y responsable en cada cambio de estado | 100% |
| OBJ-03 | Comportamiento histórico de beneficios y pagos | Años de historial consultable al inicio | 5 años |
| OBJ-04 | Control de altas y bajas que asegure la entrega de beneficios | Solicitudes aprobadas a afiliados no habilitados | 0 |
| OBJ-05 | Información oportuna al afiliado | Pagos notificados por correo | 100% |
| OBJ-06 | Cumplimiento del tope de descuento | Descuentos voluntarios sobre 15% del total haber | 0 (desde fase 2) |
| OBJ-07 | Sistema integrado a nivel nacional | Coordinaciones regionales con consulta de su región | 100% |

## 2. Módulos

| ID | Módulo | Qué hace | Mantenedor |
|---|---|---|---|
| ACC | Accesos, usuarios y perfiles | 6 requisitos RF-ACC · Entrega: MVP | C/M [SUPUESTO] |
| CAT | Catálogos y parámetros | 4 requisitos RF-CAT · Entrega: MVP | C/M [SUPUESTO] |
| CSJ | Consejo Administrativo: sesiones, actas y acuerdos | 2 requisitos RF-CSJ · Entrega: MVP [SUPUESTO] | C/M [SUPUESTO] |
| AFI | Afiliados | 6 requisitos RF-AFI · Entrega: MVP | C/M [SUPUESTO] |
| CAR | Cargas | 3 requisitos RF-CAR · Entrega: MVP | C/M [SUPUESTO] |
| BEN | Solicitud de beneficios y subsidios | 6 requisitos RF-BEN · Entrega: MVP | C/M [SUPUESTO] |
| PAG | Pagos | 5 requisitos RF-PAG · Entrega: MVP | C/M [SUPUESTO] |
| DES | Aportes y descuentos | 4 requisitos RF-DES · Entrega: MVP parcial (carga de aportes) y fase 2 | C/M [SUPUESTO] |
| REP | Reportes, consultas y SLA | 3 requisitos RF-REP · Entrega: MVP parcial y fases siguientes | Por definir |
| POR | Portal del afiliado | 2 requisitos RF-POR · Entrega: Fase 2 [SUPUESTO] | Por definir |
| PRE | Préstamos | 4 requisitos RF-PRE · Entrega: Fase 2 [SUPUESTO] | Por definir |
| SEG | Seguro complementario | 2 requisitos RF-SEG · Entrega: Fase 2 [SUPUESTO] | Por definir |
| CER | Certificados y firma electrónica | 2 requisitos RF-CER · Entrega: Fase 2 [SUPUESTO] | Por definir |
| CON | Convenios | 2 requisitos RF-CON · Entrega: Fase 3 [SUPUESTO] | Por definir |
| CNB | Conciliación bancaria y contabilidad | 3 requisitos RF-CNB · Entrega: Fase 3 [SUPUESTO] | Por definir |
| SCJ | Sala cuna y jardín infantil | 4 requisitos RF-SCJ · Entrega: Fase 4 (posterior al MVP, confirmado) | Por definir |

C/M: con pantalla para crear, ver, modificar y anular. S/M: sin pantalla; datos cargados por migración.

## 3. Requisitos funcionales

| ID | Requisito | Prioridad | En esta versión | Criterio de aceptación |
|---|---|---|---|---|
| RF-ACC-001 | Autenticar usuario: El sistema debe autenticar con usuario y contraseña propios, guardando la contraseña solo como hash, y verificar reCAPTCHA v3. Reglas: RN-001, RN-039, RN-047. | Debe | Sí | Dado un usuario autorizado, cuando ingresa con su contraseña correcta, entonces ve solo los módulos de su perfil |
| RF-ACC-002 | Validar segundo factor: El sistema debe exigir un código de un solo uso por correo o celular. Reglas: RN-001. | Debe | Después (Posterior al MVP) | Dado un código vencido, cuando se ingresa, entonces no se abre sesión y se registra el intento |
| RF-ACC-003 | Administrar usuarios: El sistema debe permitir crear, modificar, desactivar, listar y exportar usuarios. Reglas: RN-001, RN-032, RN-047. | Debe | Sí | Dado un usuario desactivado, cuando intenta ingresar, entonces se le deniega el acceso |
| RF-ACC-004 | Administrar perfiles y permisos: El sistema debe permitir crear perfiles y asignar CRUD por cada módulo. Reglas: RN-032, RN-033. | Debe | Sí | Dado un perfil sin permiso de eliminar en AFI, cuando intenta eliminar, entonces la interfaz no lo ofrece y la API responde 403 |
| RF-ACC-005 | Registrar auditoría: El sistema debe registrar quién, cuándo y qué cambió en datos de negocio, permisos y accesos. Reglas: RN-032. | Debe | Sí | Dado un cambio de tope, cuando se consulta la auditoría, entonces aparecen usuario, fecha y ambos valores |
| RF-ACC-006 | Cambiar contraseña temporal: El sistema debe exigir el cambio de la contraseña temporal antes de permitir cualquier otra operación. Reglas: RN-047. | Debe | Sí | Dado un usuario con contraseña temporal, cuando ingresa, entonces no accede a ningún módulo hasta cambiarla |
| RF-CAT-001 | Mantener catálogos territoriales y previsionales: El sistema debe mantener regiones, provincias, comunas, instituciones, códigos de unidad, programas presupuestarios (centros de costo), AFP o IPS, Fonasa o Isapre y parentescos. Reglas: RN-032. | Debe | Sí | Dada una Isapre desactivada, cuando se registra un afiliado, entonces no se ofrece, pero se ve en registros anteriores |
| RF-CAT-002 | Mantener nemónicos, beneficios y códigos contables: El sistema debe mantener nemónicos, los beneficios y subsidios que agrupan y uno o más códigos contables por sistema de salud, distintos para Fonasa e Isapre. Reglas: RN-008, RN-032. | Debe | Sí | Dado el nemónico CMEDI, cuando se consulta, entonces lista sus beneficios y códigos contables |
| RF-CAT-003 | Mantener prestaciones Fonasa: El sistema debe mantener código, nombre, grupo, subgrupo y tope por bono de cada prestación, e importarlos desde archivo. Reglas: RN-008. | Debe | Sí | Dado un archivo con un código repetido, cuando se carga, entonces se informa la fila y no se duplica |
| RF-CAT-004 | Configurar reglas y topes anuales: El sistema debe registrar porcentaje, monto máximo, año de validez y carencia por beneficio y sistema de salud, y al abrir un año debe iniciar nuevamente los folios de todos los procesos, sin alterar los de años anteriores. Reglas: RN-004, RN-008, RN-011, RN-037. | Debe | Sí | Dado un tope modificado hoy, cuando se consulta una solicitud anterior, entonces conserva el valor aplicado |
| RF-AFI-001 | Registrar solicitud de incorporación: El sistema debe registrar la solicitud de incorporación y su resolución, que da la Jefatura de Bienestar. Reglas: RN-002, RN-033, RN-037, RN-049, RN-050. | Debe | Sí | Dada una persona a honorarios, cuando se intenta incorporar, entonces se rechaza |
| RF-AFI-002 | Mantener antecedentes del afiliado: El sistema debe permitir crear y modificar datos personales, laborales, previsionales, de salud, contacto, direcciones, correos y cuenta bancaria. Reglas: RN-032. | Debe | Sí | Dado un cambio de unidad, cuando se guarda, entonces la ficha muestra la nueva y la auditoría la anterior |
| RF-AFI-003 | Gestionar estados y habilitación: El sistema debe mantener por separado estado de afiliación, situación laboral, morosidad y habilitación. Reglas: RN-003, RN-005. | Debe | Sí | Dado un afiliado marcado moroso, cuando se registra una solicitud, entonces se bloquea indicando la causa |
| RF-AFI-004 | Registrar desafiliación: El sistema debe registrar la solicitud de desafiliación, la sesión del Consejo, su resolución y la baja con fecha y motivo: no pago de aporte, renuncia, desvinculación, fallecimiento, permiso sin goce de sueldo u otro. Reglas: RN-007, RN-032, RN-034, RN-035, RN-037. | Debe | Sí | Dada una renuncia sin resolución del Consejo, cuando se intenta dar de baja, entonces se rechaza. Dada una baja confirmada, cuando se consulta, entonces conserva su historial |
| RF-AFI-005 | Consultar y exportar afiliados: El sistema debe buscar y exportar afiliados y mostrar una ficha resumen con cargas, beneficios y aportes. Reglas: RN-028, RN-030. | Debe | Sí | Dado un coordinador regional, cuando busca, entonces solo ve afiliados de su región |
| RF-AFI-006 | Aprobar cuenta bancaria: El sistema debe permitir que el jefe de finanzas apruebe cada cuenta bancaria antes de que se use en un pago, y registrar quién la aprobó y cuándo. Reglas: RN-040, RN-046. | Debe | Sí | Dada una cuenta sin aprobar, cuando se genera una nómina, entonces no se incluye; después de aprobada por el jefe de finanzas, se incluye |
| RF-CAR-001 | Registrar y modificar carga: El sistema debe registrar la carga con RUT, nombre, nacimiento, sexo, parentesco, número de resolución (REX), inicio, término, archivo y prórrogas. Reglas: RN-012, RN-032. | Debe | Sí | Dada una carga recién ingresada, cuando se intenta usar en un beneficio, entonces no está disponible |
| RF-CAR-002 | Aprobar carga: El sistema debe permitir aprobar o rechazar una carga. Reglas: RN-012, RN-033. | Debe | Sí | Dada una carga aprobada y vigente, cuando se crea una solicitud, entonces aparece como beneficiaria |
| RF-CAR-003 | Avisar vencimiento de carga: El sistema debe enviar correo un mes antes del vencimiento y luego semanalmente. Reglas: RN-013. | Debe | Sí | Dada una carga que vence en 30 días, cuando corre el proceso, entonces se envía un solo aviso ese día |
| RF-BEN-001 | Registrar solicitud: El sistema debe registrar la solicitud con correlativo, fecha del afiliado, fecha de recepción, sistema de salud, forma de pago y una o más líneas. Reglas: RN-003, RN-004, RN-006, RN-009, RN-011. | Debe | Sí | Dado un afiliado de 2 meses de antigüedad, cuando pide un subsidio no médico, entonces se rechaza el ingreso por carencia |
| RF-BEN-002 | Calcular reembolso: El sistema debe calcular cada línea y el total y guardar porcentaje, tope y código contable aplicados. Reglas: RN-008, RN-010. | Debe | Sí | Dado copago 15.000, porcentaje 50, tope 5.000 y 1 bono, cuando se calcula, entonces el reembolso es 5.000 |
| RF-BEN-003 | Revisar, aprobar o rechazar: El sistema debe cambiar el estado de la solicitud registrando fecha, responsable y motivo. Reglas: RN-033, RN-057. | Debe | Sí | Dada una solicitud rechazada, cuando se confirma, entonces el afiliado recibe correo con el motivo |
| RF-BEN-004 | Anular solicitud: El sistema debe anular una solicitud no pagada conservando sus datos. Reglas: RN-032. | Debe | Sí | Dada una solicitud anulada, cuando se consulta el saldo, entonces no consume tope |
| RF-BEN-005 | Consultar beneficios y saldos: El sistema debe mostrar solicitudes ingresadas y pagadas, filtrando por afiliado, RUT, nombre, fechas y estado, y el saldo anual por ítem. Reglas: RN-028, RN-030, RN-031. | Debe | Sí | Dado un afiliado con pagos, cuando se consulta el año, entonces se ven usado, tope y saldo por ítem |
| RF-BEN-006 | Emitir comprobante y liquidación: El sistema debe emitir en PDF el comprobante de recepción y la liquidación de beneficios. Reglas: RN-031. | Debe | Sí | Dada una solicitud registrada, cuando se emite el comprobante, entonces muestra correlativo, líneas y total |
| RF-PAG-001 | Generar nómina de pago: El sistema debe agrupar solicitudes aprobadas en una nómina con egresos por depósito o cheque, con dos aprobaciones antes de enviarla al banco. Reglas: RN-033, RN-040, RN-043, RN-054. | Debe | Sí | Dada una solicitud incluida en una nómina, cuando se crea otra, entonces no está disponible |
| RF-PAG-002 | Exportar archivo para el banco: El sistema debe generar el archivo de depósitos o cheques en el formato del banco. Reglas: RN-032. | Debe | Sí | Dada una nómina de 10 egresos, cuando se exporta, entonces el archivo tiene 10 registros y la misma suma |
| RF-PAG-003 | Registrar resultado del pago: El sistema debe registrar, a partir de la cartola del banco cargada, los depósitos realizados y no realizados, con causa, y los cheques emitidos, y avisar al afiliado cuando el banco deposita. Reglas: RN-032, RN-043, RN-044, RN-048. | Debe | Sí | Dado un depósito confirmado, cuando se registra, entonces la solicitud queda Pagada y se envía correo |
| RF-PAG-004 | Emitir comprobante de egreso: El sistema debe emitir en PDF el comprobante de egreso con el formato vigente, que por ahora se usa como comprobante de gasto o egreso. Reglas: RN-032, RN-038. | Debe | Sí | Dado un egreso con líneas cuadradas, cuando se emite, entonces el PDF muestra todos los campos del contenido y el mismo total en debe y haber |
| RF-PAG-005 | Reportar pagos por estado: El sistema debe generar un reporte de pagos que incluya todos los estados, con filtro por estado y período [SUPUESTO] "todos los estados" se refiere a los pagos. Reglas: RN-030. | Debe | Sí | Dados egresos en distintos estados, cuando se genera el reporte sin filtro de estado, entonces aparecen todos con su estado |
| RF-DES-001 | Cargar aportes: El sistema debe cargar cada mes los archivos de remuneraciones de descontados y no descontados, generar los cargos de cuota social como pagados o pendientes según el archivo, y registrar los pagos manuales o por transferencia electrónica de jubilados y pasivos y los pagos manuales de regularización de cargos. Reglas: RN-005, RN-041, RN-042, RN-045. | Debe [SUPUESTO] | Sí | Dado un afiliado incluido en el archivo de no descontados, cuando se confirma la carga, entonces su cargo queda pendiente y aparece en el reporte de no descontados |
| RF-DES-002 | Generar planilla de descuentos para UNR: El sistema debe generar en Excel, CSV o TXT la planilla con cuotas sociales, altas, bajas, préstamos, convenios y otros descuentos. Reglas: RN-014, RN-030. | Debería | Después (R2) | Dado un afiliado sobre el tope, cuando se genera, entonces se informa antes de exportar |
| RF-DES-003 | Cuadrar descuentos realizados: El sistema debe cargar los descuentos realizados y compararlos con los solicitados por afiliado. Reglas: RN-005. | Debería | Después (R2) | Dado un descuento menor al solicitado, cuando se cuadra, entonces se genera una alerta con la diferencia |
| RF-DES-004 | Cargar liquidaciones de sueldo: El sistema debe cargar liquidaciones, masivas o una a una, para consultarlas y obtener el total haber. Reglas: RN-014. | Debería | Después (R2) | Dada una liquidación cargada, cuando se evalúa un descuento, entonces se usa el total haber más reciente |
| RF-PRE-001 | Simular préstamo: El sistema debe simular cuota y tabla de amortización por monto y plazo. Reglas: RN-021, RN-022. | Debería | Después (R2) | Dado un plazo de 9 meses, cuando se simula, entonces se rechaza |
| RF-PRE-002 | Registrar y evaluar solicitud: El sistema debe registrar monto, plazo, fecha y dos avales, y evaluar las reglas. Reglas: RN-015, RN-016, RN-017, RN-018, RN-020, RN-021. | Debería | Después (R2) | Dado un préstamo pagado en 40%, cuando se pide otro, entonces se rechaza |
| RF-PRE-003 | Otorgar, descontar y cerrar: El sistema debe pagar el préstamo, generar cuotas, imputar descuentos y liberar avales. Reglas: RN-019. | Debería | Después (R2) | Dado el pago de la última cuota, cuando se imputa, entonces los avales quedan libres |
| RF-PRE-004 | Consultar saldos y certificado de deuda: El sistema debe mostrar capital, interés y saldo, individual o masivo, y emitir certificado de deuda vigente. Reglas: RN-030. | Debería | Después (R2) | Dado un préstamo con 3 cuotas pagadas, cuando se consulta, entonces el saldo refleja la tabla |
| RF-SEG-001 | Administrar aseguradora y vigencia: El sistema debe registrar aseguradora, antecedentes, período de vigencia y prima. Reglas: RN-008. | Debería | Después (R2) | Dada una póliza vencida, cuando se generan primas, entonces no se usa |
| RF-SEG-002 | Gestionar primas: El sistema debe generar el archivo de descuento de primas, marcar mes pagado, registrar traspasos y reportar con y sin descuento [SUPUESTO] se mantiene en el sistema (PA-19). Reglas: RN-023. | Debería | Después (R2) | Dado un afiliado de este mes, cuando se genera el archivo, entonces no se incluye |
| RF-POR-001 | Consultar información propia: El sistema debe mostrar datos personales, cargas vigentes y no vigentes, solicitudes, pagos (monto, fecha, banco, cuenta), saldos y alertas de beneficios detenidos. Reglas: RN-001, RN-030. | Debería | Después (R2) | Dado un afiliado, cuando consulta, entonces solo ve información asociada a su RUT |
| RF-POR-002 | Solicitar en línea: El sistema debe permitir solicitar beneficios, subsidios, préstamos y convenios con sus respaldos. Reglas: RN-003, RN-004, RN-005. | Debería | Después (R2) | Dado un afiliado con cuota impaga, cuando intenta solicitar, entonces se muestra la alerta y no se envía |
| RF-CER-001 | Emitir certificados verificables: El sistema debe emitir certificados de afiliación y de deuda con código alfanumérico, QR y enlace de validación. Reglas: RN-032. | Debería | Después (R2) | Dado un certificado emitido, cuando se abre el enlace, entonces confirma tipo, fecha y titular con datos mínimos |
| RF-CER-002 | Firmar con FirmaGob: El sistema debe enviar documentos a FirmaGob y guardar la versión firmada con firma electrónica avanzada. Reglas: RN-032. | Debería | Después (R2) | Dado un fallo del servicio, cuando se firma, entonces el documento queda pendiente sin perderse |
| RF-CON-001 | Registrar convenios: El sistema debe mantener empresa, RUT, contacto, correo, teléfono, REX, tipo, estado y beneficios del convenio. Reglas: RN-032. | Debería | Después (R3) | Dado un convenio vigente, cuando se lista, entonces muestra sus características |
| RF-CON-002 | Gestionar uso y descuento de convenio: El sistema debe registrar solicitudes de uso, aprobarlas, desglosar la factura por afiliado y generar el descuento. Reglas: RN-014. | Debería | Después (R3) | Dada una factura, cuando el desglose difiere del total, entonces no se genera descuento |
| RF-CNB-001 | Cargar cartola y libro mayor: El sistema debe cargar cartola (TXT con separador o Excel con cabecera y totales) y libro mayor, partiendo del saldo anterior. Reglas: RN-032. | Debería | Después (R3) | Dado un total erróneo, cuando se carga, entonces no se registra ningún movimiento |
| RF-CNB-002 | Parear movimientos: El sistema debe parear automáticamente valores coincidentes y permitir pareos manuales 1 a N, N a 1 y N a N. Reglas: RN-024. | Debería | Después (R3) | Dada una selección con neto distinto de cero, cuando se confirma, entonces se rechaza |
| RF-CNB-003 | Reportar conciliación y cuentas contables: El sistema debe reportar conciliados, no conciliados, saldos y cheques no cobrados, y resúmenes por funcionario y código compatibles con SUSESO. Reglas: RN-030, RN-031. | Debería | Después (R3) | Dado un cheque girado sin cobro, cuando se reporta el mes, entonces aparece en la lista |
| RF-SCJ-001 | Registrar establecimientos y convenios: El sistema debe registrar establecimientos reconocidos (JUNJI), proveedor hábil, representante, REX con PDF, vigencia, cupos, región, comuna y habilitación. Reglas: RN-028, RN-032. | Debería | Después (R4) | Dado un establecimiento deshabilitado, cuando se postula, entonces no se ofrece |
| RF-SCJ-002 | Postular: El sistema debe recibir postulaciones con datos del niño, certificado de nacimiento, parentesco, modalidad (convenio o libre elección), un establecimiento e ingresos familiares con liquidaciones. Reglas: RN-025, RN-027, RN-029. | Debería | Después (R4) | Dado un niño ya postulado por la madre, cuando el padre postula, entonces se rechaza |
| RF-SCJ-003 | Aprobar y asignar: El sistema debe aprobar masivamente sala cuna de funcionarias e individualmente los demás casos y jardín, y permitir cambios de establecimiento. Reglas: RN-025, RN-026. | Debería | Después (R4) | Dada una selección múltiple de funcionarias, cuando se aprueba, entonces cada una recibe notificación |
| RF-SCJ-004 | Controlar presupuesto y pagos: El sistema debe registrar asignación, distribución regional trimestral, arancel tope, pagos, órdenes de compra, compromisos y ejecución de la glosa 22.08.008, controlados a nivel de Bienestar. Reglas: RN-025, RN-028. | Debería | Después (R4) | Dado un trimestre cerrado, cuando se reporta, entonces muestra ejecución y saldo por región |
| RF-REP-001 | Generar reportes de gestión: El sistema debe generar los reportes de la sección 13. Reglas: RN-028, RN-030, RN-031. | Debe | Parcial (R1; resto R2 a R4) | Dado un filtro aplicado, cuando se exporta, entonces el archivo contiene las mismas filas |
| RF-REP-002 | Medir SLA y carga de trabajo: El sistema debe medir tiempos por solicitud de beneficio, pago y préstamo, por funcionario y perfil. Reglas: RN-031. | Debería | Después (R2) | Dada una solicitud aprobada, cuando se consulta, entonces muestra el tiempo en cada estado |
| RF-REP-003 | Generar alertas: El sistema debe alertar a Bienestar o Recursos Humanos ante condiciones predefinidas: no pago de aporte, diferencia de descuentos, vencimientos. Reglas: RN-005, RN-013. | Debería | Después (R2) | Dada una diferencia de descuento, cuando se detecta, entonces Finanzas ve la alerta |
| RF-CSJ-001 | Registrar sesiones y actas: El sistema debe registrar cada sesión del Consejo con número, año, fecha, tipo, integrantes, asistentes y el acta firmada adjunta, y la sesión en que el acta se aprobó. Reglas: RN-032, RN-036. | Debe [SUPUESTO] | Sí | Dada una sesión sin mayoría absoluta, cuando se intenta registrar un acuerdo, entonces se rechaza |
| RF-CSJ-002 | Registrar y enlazar acuerdos: El sistema debe registrar los acuerdos de cada sesión y mostrar las reglas de beneficio, parámetros y resoluciones de incorporación y desafiliación enlazados a cada uno. Reglas: RN-032, RN-036, RN-037. | Debe [SUPUESTO] | Sí | Dado un tope aprobado por un acuerdo, cuando se consulta el acuerdo, entonces muestra el tope y su sesión |

## 4. Requisitos no funcionales

Los insumos solo entregan el volumen. Las metas marcadas [SUGERIDO] deben validarse (PA-16).

| ID | Categoría | Requerimiento | Prioridad | Verificación |
|---|---|---|---|---|
| RNF-001 | Rendimiento | [SUGERIDO] El 95% de las consultas y operaciones interactivas debe responder en 2 s o menos con 50 usuarios concurrentes | M | Prueba de carga |
| RNF-002 | Rendimiento | [SUGERIDO] Una carga de 10.000 filas debe terminar en 5 minutos o menos | S | Prueba de carga |
| RNF-003 | Capacidad | Debe soportar al menos 4.812 beneficiarios y mantener en línea, para consulta y reportes, al menos 5 años de historial sin cierre ni separación anual de la base; [SUGERIDO] con holgura de 3 veces | M | Prueba con datos migrados |
| RNF-004 | Seguridad | Autenticación con usuario y contraseña propios, reCAPTCHA v3 y bloqueo por intentos; sin doble factor en el MVP; autorización por perfil en cada operación | M | Pruebas de acceso |
| RNF-005 | Seguridad | Tráfico cifrado con TLS; la configuración y los datos de la base de datos se leen de un archivo .env que no se sube al repositorio. [SUPUESTO] En pruebas y producción Vault entrega las mismas variables (CLAUDE.md) | M | Revisión y escaneo |
| RNF-006 | Seguridad | Dependencias analizadas con Dependency-Check e imágenes con Trivy; las vulnerabilidades altas y críticas bloquean (CLAUDE.md) | M | Pipeline |
| RNF-007 | Datos personales | [SUGERIDO] Minimización, control de acceso a datos de salud, registro de consultas sensibles y plazos de conservación conforme a la Ley 21.719 | M | Revisión jurídica y pruebas |
| RNF-008 | Auditoría | Toda creación, cambio, baja y aprobación registra usuario, fecha y valores | M | Pruebas de integración |
| RNF-009 | Disponibilidad | [SUGERIDO] 99,5% mensual en horario hábil | S | Monitoreo |
| RNF-010 | Usabilidad | [SUGERIDO] Un usuario capacitado registra una solicitud de una línea en 3 minutos o menos; validado en el piloto | M | Prueba con usuarios |
| RNF-011 | Accesibilidad | [SUGERIDO] WCAG 2.1 nivel AA | S | Auditoría automática y manual |
| RNF-012 | Compatibilidad | [SUGERIDO] Dos últimas versiones de Chrome y Edge; portal usable desde 360 px | M | Pruebas |
| RNF-013 | Mantenibilidad | Monolito modular con Spring Modulith; los límites entre módulos se verifican en las pruebas | M | Prueba de arquitectura |
| RNF-014 | Mantenibilidad | Cobertura mínima de 80% en Sonar; API documentada con OpenAPI; migraciones con Flyway | M | Pipeline |
| RNF-015 | Respaldo y recuperación | Respaldo diario de la base de datos y recuperación en 24 horas laborales (PA-17, 12-12-2026); la infraestructura la provee TI del Ministerio. Falta nombrar un responsable | M | Prueba de restauración |
| RNF-016 | Interoperabilidad | Intercambio por archivos TXT, CSV y Excel; exportaciones a Excel y CSV | M | Pruebas de archivos |
| RNF-017 | Idioma y formato | Español de Chile; RUT con dígito verificador; fechas dd-mm-aaaa; pesos sin decimales y UF con dos [SUGERIDO]; UTF-8 | M | Pruebas |
| RNF-018 | Observabilidad | Métricas en Prometheus, logs en Loki y tableros en Grafana, sin datos personales en los logs | M | Revisión |

## 5. Reglas de negocio

| ID | Regla | Origen |
|---|---|---|
| RN-001 | El ingreso exige autenticación con usuario y contraseña propios (MVP), autorización en el sistema y aprobación de Bienestar | R1, R7 |
| RN-002 | Una persona a honorarios no puede ser afiliada | R7 |
| RN-003 | Solo un afiliado vigente y habilitado puede recibir beneficios | R1, R2 |
| RN-004 | Beneficios médicos y de catástrofe: desde el mes siguiente a la afiliación. Los demás: tras 6 meses | R1 |
| RN-005 | La cuota social impaga deja al afiliado No habilitado | R1 |
| RN-006 | La carga que recibe el beneficio debe estar vigente en la fecha del gasto [SUPUESTO] el insumo no fija la fecha de referencia | R1 |
| RN-007 | Toda desafiliación exige motivo y fecha | R2 |
| RN-008 | Reglas, porcentajes y topes se configuran por año y no se modifican los ya aplicados | R7 |
| RN-009 | Una boleta no puede estar en dos solicitudes: la misma boleta repetida es un beneficio duplicado y se bloquea (12-12-2026; reemplaza a «no se bloquea por beneficio duplicado mientras no exista criterio») | R7; respuesta del 12-12-2026 (PA-10) |
| RN-010 | Monto a reembolsar = mínimo entre (copago × porcentaje), tope de reembolso (tope del beneficio × bonos) y, si el beneficio tiene tope anual, el saldo anual del afiliado [SUPUESTO] deducido de las maquetas y de los DBF; el saldo anual solo se comprobó en ATODO (PA-09) | R4 |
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
| RN-032 | [SUGERIDO] Ningún registro de negocio se elimina físicamente | Auditoría |
| RN-033 | [SUGERIDO] Quien registra no aprueba ni autoriza el pago de lo registrado. Excepción temporal (12-12-2026): por el momento, la misma persona del perfil Beneficios puede crear y aprobar una solicitud | Control interno; respuesta del 12-12-2026 |
| RN-034 | La renuncia es voluntaria, se pide por escrito y el Consejo la resuelve en su sesión siguiente | DS 28 (AUD-03) |
| RN-035 | Quien se desafilia no tiene derecho a la devolución de sus aportes | DS 28 (AUD-03) |
| RN-036 | El Consejo sesiona con mayoría absoluta de sus integrantes; el acta se firma y se aprueba en la sesión siguiente | DS 28 (AUD-04) |
| RN-037 | [SUGERIDO] Toda regla de beneficio, parámetro o resolución del Consejo que se registre desde el inicio de uso referencia el acuerdo que la aprueba; los datos migrados pueden no tenerlo | AUD-04 |
| RN-038 | [SUPUESTO] En el comprobante de egreso el total del debe es igual al total del haber, como en el ejemplo entregado | Comprobante de egreso (imagen) |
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
| RN-050 | Todo afiliado completa el formulario de afiliación; la jefa de Bienestar aprueba la afiliación y, con esa aprobación, el perfil Beneficios la registra. El Consejo ya no resuelve la incorporación [VALIDAR] con Jurídica, porque AUD-03 lo basaba en el DS 28 | Respuesta del 12-12-2026 |
| RN-051 | Un afiliado puede pedir N beneficios en el año, y el total no puede superar su tope anual | Respuesta del 12-12-2026 (PA-10) |
| RN-052 | Un ex afiliado no puede pedir beneficios, y el beneficio se pide hasta el 31 de diciembre de cada año | Respuesta del 12-12-2026 (D.8-2) |
| RN-053 | La cuota social se descuenta toda o nada, en pesos; si se acumulan varias, se pagan todas juntas; mientras esté impaga, el afiliado no recibe beneficios nuevos. El aporte institucional y el del afiliado se separan solo en la cuenta contable | Respuesta del 12-12-2026 (PA-31) |
| RN-054 | Los pagos requieren doble aprobación, de la Jefatura de Bienestar y del Jefe de Finanzas (14-12-2026). El listado de transferencias lleva al menos RUT del afiliado, cuenta, tipo de cuenta y monto | Respuesta del 12-12-2026 (PA-32) |
| RN-055 | La cuenta de transferencia está en el perfil del afiliado; en el MVP se cargan todas de una vez y Finanzas puede actualizarlas. Todo cambio se avisa al afiliado y, si lo hizo el propio afiliado, también a Finanzas | Respuesta del 12-12-2026 (PA-32) |
| RN-056 | Los plazos de atención son variables y se configuran en los parámetros que define el Consejo | Respuesta del 12-12-2026 (PA-15) |
| RN-057 | Nadie aprueba una solicitud en la que tenga interés, y el perfil Finanzas (antes Contador) no elimina registros | Respuesta del 12-12-2026 (D.8-4) |

## 6. Datos

- Datos personales: de afiliados y cargas, incluidos menores, datos de salud, remuneraciones y cuentas bancarias. Tratamiento según RNF-007 y revisión legal (Ley 21.719); el detalle de finalidad, base legal, conservación y derechos de las personas está pendiente (Anexo D, sección D.6).
- Modelo de datos: sección 10 del DRS. Diseño aprobado el 10-12-2026: docs/diseno-proyecto.md.
- Migración: DBF de FileMaker 3.1 (5 años) y planillas Excel; sección 14 y Anexo C del DRS.
- Datos de prueba: inventados o anonimizados. Nunca subir archivos reales al repositorio.

Orden de carga:

1. Catálogos: territorio, unidades, AFP o IPS, salud, parentescos.
2. Nemónicos, beneficios, códigos contables, prestaciones y reglas.
3. Personas y afiliados.
4. Cargas.
5. Solicitudes, detalles y egresos.
6. Aportes y saldos abiertos (préstamos en la fase 2).

## 7. Integraciones

En el MVP todo intercambio de datos de negocio es por archivos; los formatos exactos están pendientes (PA-11).

| ID | Contraparte | Sentido | Protocolo y formato | Datos mínimos | Fase |
|---|---|---|---|---|---|
| INT-01 | LDAP del Ministerio | Consulta | LDAPS [SUGERIDO] | Usuario y atributos de identidad | Posterior al MVP |
| INT-02 | ClaveÚnica | Autenticación | OpenID Connect sobre HTTPS | RUN y nombre | Posterior al MVP |
| INT-03 | Correo | Salida | SMTP con TLS [SUGERIDO] | Destinatario, asunto, cuerpo | MVP |
| INT-04 | Remuneraciones (descontados y no descontados) | Entrada | TXT o CSV | RUT, período, monto en UF | MVP |
| INT-05 | Banco (pagos) | Salida y entrada de resultado | Archivo en formato del banco | RUT, banco, cuenta, monto, referencia | MVP |
| INT-06 | UNR (descuentos) | Salida y entrada | Excel, CSV o TXT | RUT, concepto, monto, período | Fase 2 |
| INT-07 | Liquidaciones de sueldo | Entrada | Carga masiva o una a una | RUT, período, total haber, documento | Fase 2 |
| INT-08 | FirmaGob | Salida y retorno | API HTTPS del servicio | Documento y firmante | Fase 2 |
| INT-09 | Aseguradora | Salida | Archivo de primas | RUT, mes de ingreso, prima | Fase 2 |
| INT-10 | Banco (cartola) | Entrada | TXT con separador o Excel con totales | Fecha, glosa, monto, saldo | MVP para confirmar pagos; conciliación en fase 3 |
| INT-11 | Contabilidad SUSESO | Salida y carga de mayor | Por definir | Código contable, monto, fecha | Fase 3 |
| INT-12 | SIGFE | Consulta de ejecución | Archivo [SUPUESTO] por la regla de archivos | Compromisos y órdenes de compra | Fase 4 |
| INT-13 | Google reCAPTCHA v3 | Consulta | API HTTPS del servicio | Token de verificación y puntaje | MVP |
| INT-14 | API PDF del Mineduc (api-pdf) | Consulta | API REST HTTPS con JSON; plantillas HTML registradas por sistema y nombre | Sistema, nombre y versión de la plantilla y parámetros; devuelve el PDF | MVP (14-12-2026) |

## 8. Fuera de alcance

- Afiliación de personas a honorarios.
- Altas y bajas en el seguro complementario: se ejecutan en el portal de la aseguradora.
- Emisión de resoluciones exentas (REX): solo se registran las totalmente tramitadas.
- Integraciones en línea en el MVP: el intercambio es por carga de archivos.
- Transferencias en línea con el banco en el MVP; el objetivo del RFI queda para una fase posterior.
- Respaldo y recuperación de la base de datos como desarrollo: objetivos definidos el 12-12-2026 (respaldo diario, recuperación en 24 horas laborales, PA-17); falta un responsable.
- El desarrollo detallado de finanzas, contabilidad y continuidad del negocio (Anexo E, sección E.1): queda para una segunda parte, con levantamiento propio.
- Los hallazgos de modelo de datos y reglas de proceso AUD-24 a AUD-27 (Anexo E): quedan para una segunda parte.

## 9. Criterios de término

| Nivel | Alcance | Herramienta o responsable | Criterio de salida |
|---|---|---|---|
| Unitarias | Reglas de negocio y cálculos | JUnit [SUGERIDO] | Cobertura de 80% en Sonar |
| Integración | Repositorios, migraciones e interfaces de módulos | Testcontainers con PostgreSQL 16 | Todas aprobadas en Jenkins |
| Arquitectura | Límites entre módulos | Verificación de Spring Modulith | Sin violaciones |
| Aceptación | Un caso por requerimiento | Equipo de Bienestar | Todos los M aprobados |
| Seguridad | Acceso por perfil y región, dependencias e imágenes | Dependency-Check, Trivy y revisión | Sin hallazgos bloqueantes (PA-26) |
| Rendimiento | RNF-001 a RNF-003 | [SUGERIDO] herramienta de carga | Metas cumplidas |
| Migración | Cuadratura de la sección 14.3 | Desarrollo y Bienestar | Cuadratura firmada |
| Piloto | UX/UI, funcionalidades y reglas, fines de 2027 | Equipo usuario | Sin defectos críticos abiertos [SUGERIDO] |

Cada requisito tiene una prueba de aceptación PRB con su código (por ejemplo, PRB-BEN-002 prueba RF-BEN-002).

## 10. Supuestos, riesgos y puntos abiertos

### Condiciones para aprobar (auditoría)

- Incorporados al modelo del MVP el 10-12-2026: documento de gasto y fecha (AUD-22), cargos de cuota social (AUD-13, a resolver aunque D.3 pase a la segunda parte) y aprobación de cuentas bancarias (AUD-19). AUD-24 y AUD-26 quedan para la segunda parte (Anexo E). **Estado:** Revisada el 12-12-2026: lista para completar AUD-13 y AUD-19 con las respuestas de PA-31 y PA-32, ambas cerradas; no requiere nada nuevo de Mauricio.
- Corregir las reglas de elegibilidad y caducidad (AUD-01 y AUD-02). **Estado:** Cerrada el 12-12-2026: un ex afiliado no puede pedir beneficios, y el beneficio se puede pedir hasta el 31 de diciembre de cada año.
- Decidir cómo se operará desde el 01-01-2028 mientras no exista la segunda parte (AUD-10 a AUD-12). **Estado:** Cerrada el 12-12-2026: mientras no estén en el sistema, el presupuesto, los estados financieros, los préstamos, la planilla de descuentos, el seguro, los convenios, la contabilidad y la conciliación bancaria se siguen llevando como hoy, en planillas. Mauricio indicó que esos procesos entrarían al sistema en dos o tres meses.
- Hacer obligatorios los controles de AUD-18 y AUD-20. **Estado:** Cerrada el 12-12-2026: se aceptan los dos controles obligatorios (nadie aprueba una solicitud en la que tenga interés y el perfil Contador no elimina registros); entran en los perfiles de E1.
- Iniciar la evaluación de datos personales y regularizar AUD-30. **Estado:** El 12-12-2026 Mauricio la dejó para la fase 2, junto con la revisión de la Ley 21.719.
- Obtener el reglamento particular y validar con Jurídica D.2 y D.6. **Estado:** El 12-12-2026 quedó pendiente para la fase 2, cuando los afiliados empiecen a usar el sistema, junto con la validación de DS 28 y el Compendio SUSESO.

### Hallazgos críticos sin incorporar

| ID | Elemento | Recomendación | Estado |
|---|---|---|---|
| AUD-01 | Caducidad del derecho a pedir un beneficio: 10 meses desde el hecho, o un plazo menor del reglamento particular, no inferior a 6 | Regla nueva, plazo parametrizado y bloqueo al registrar | Incorporado el 12-12-2026: el beneficio se pide hasta el 31 de diciembre (RN-052) |
| AUD-02 | El ex afiliado puede cobrar hechos ocurridos durante su afiliación. RN-003 y RF-BEN-001 lo impiden | Evaluar vigencia y habilitación a la fecha del hecho, no a la del registro | Incorporado el 12-12-2026: un ex afiliado no puede pedir beneficios (RN-052) |
| AUD-18 | Conflicto de interés: un usuario interno puede aprobar o pagar su propio beneficio o el de sus cargas si otro lo registró | Prohibir actuar sobre registros propios o de parientes declarados | Incorporado el 12-12-2026 (RN-057) |
| AUD-19 | Cambio de cuenta bancaria sin verificación | Parcial (10-12-2026): la cuenta la aprueba el jefe de finanzas antes de pagar (RN-040, RN-046) y se avisa el depósito (RN-044). Faltan la doble aprobación, el aviso al cambiar la cuenta y el reporte de cambios previos a cada nómina (PA-32) | Incorporado el 12-12-2026: doble aprobación de pagos (RN-054) y aviso al cambiar la cuenta (RN-055) |
| AUD-20 | Segregación solo [SUGERIDO]. El Administrador crea usuarios y perfiles y modifica afiliados; el Contador tiene Eliminar pese a RN-032 | Hacer obligatoria RN-033, matriz de incompatibilidades y quitar Eliminar en pagos y descuentos | Incorporado el 12-12-2026 y 14-12-2026: Finanzas sin Eliminar (RN-057) y matriz de la sección 4 |
| AUD-28 | Ley 21.719: base de licitud, registro de tratamientos, evaluación de impacto, derechos de los titulares, datos de salud y de menores, terceros que reciben datos | Evaluación de impacto en la etapa E0 y requerimientos funcionales para atender derechos | Abierto |
| AUD-30 | Datos reales de los DBF, con RUT, menores y prestaciones, se entregaron a un asistente de IA durante el análisis | Informar al responsable de datos, registrar el uso, eliminar las copias y trabajar en adelante con datos enmascarados | Abierto |
| AUD-10 | Presupuesto anual del Servicio y su ejecución. Solo existe el de sala cuna | Módulo o proceso externo definido, con control de saldo por ítem | Segunda parte |
| AUD-11 | Estados financieros e informes por SISBI, incluido el cierre anual a más tardar el 15 de marzo. La contabilidad queda en fase 3, sin fecha | Definir cuál es el sistema contable oficial y la interfaz de asientos desde el MVP | Segunda parte |
| AUD-12 | Operación entre el 01-01-2028 y las fases 2 y 3: préstamos vigentes, planilla de descuentos, seguro y convenios | Plan de transición por proceso, o adelantar al MVP saldos de préstamos y planilla de descuentos | Segunda parte |
| AUD-13 | Cargo esperado de cuota social. Solo se registra lo pagado y RN-005 exige saber lo adeudado | Parcial (10-12-2026): tabla de cargos en el MVP, con generación mensual desde remuneraciones y regularización por pagos manuales (RN-041, RN-042). Lo descontado y lo no descontado llegan en archivos separados. Faltan la moneda, los descuentos parciales, los cargos de jubilados y pasivos y separar el aporte institucional del aporte del afiliado (PA-31) | Segunda parte |
| AUD-24 | Imputación anual: gasto de diciembre presentado el año siguiente | Definir si rige la fecha del gasto, de recepción o de pago | Segunda parte |

### Supuestos

- El MVP incluye accesos, catálogos, afiliados, cargas, beneficios, pagos y carga de aportes.
- La fórmula de reembolso es la de RN-010.
- Cada proceso tiene su propia secuencia anual de folios.
- Los demás supuestos están marcados [SUPUESTO] donde se aplican.

### Riesgos

| ID | Riesgo | Prob. | Impacto | Mitigación [SUGERIDO] |
|---|---|---|---|---|
| RG-01 | Reglamento, topes y tabla de nemónicos no entregados a tiempo | Alta | Alto | Pedirlos antes de construir CAT y BEN |
| RG-02 | Datos DBF incompletos, truncados o mal codificados | Alta | Alto | Perfilamiento temprano y dos ensayos |
| RG-03 | Formatos de archivos de banco y remuneraciones desconocidos | Media | Alto | Obtener muestras antes de PAG y DES |
| RG-04 | Equipo de dos desarrolladores, uno senior y uno junior (PA-01, 12-12-2026) | Media | Alto | Ajustar el alcance del MVP a ese equipo |
| RG-05 | Ley 21.719 vigente desde el 15-10-2027, antes del piloto | Alta | Alto | Revisión jurídica en 2027 |
| RG-06 | Respaldo sin responsable | Media | Alto | Nombrarlo antes del piloto |
| RG-07 | Requerimientos de 2022 con cambios no registrados | Media | Medio | Validar por módulo con el equipo usuario |
| RG-08 | Alta de FirmaGob y, en fase posterior, de ClaveÚnica con plazos externos | Media | Medio | Iniciar trámites al comenzar el proyecto |
| RG-09 | Resistencia al cambio desde FileMaker | Media | Medio | Piloto y capacitación |

### Preguntas abiertas

| ID | Pregunta | Responde | Plazo |
|---|---|---|---|
| PA-01 | ¿Cuál es el tamaño y la composición del equipo de desarrollo? **Estado:** Cerrada el 12-12-2026: dos desarrolladores, uno senior y uno junior | Jefatura del proyecto | Resuelta |
| PA-02 | ¿Los afiliados acceden en el MVP? Se asume portal en fase 2. **Estado:** Cerrada el 12-12-2026: el acceso de afiliados queda para la segunda fase | Jefatura de Bienestar | Resuelta |
| PA-03 | ¿Qué perfil corresponde a cada cargo, en especial a registro y validación? **Estado:** Cerrada el 12-12-2026: una jefatura valida el proceso, tres personas ingresan información y un apoyo asiste al equipo (cubre ausencias, corrige, busca, consulta y llama al afiliado). Perfiles definidos el 14-12-2026 en la sección 4: la jefatura es Jefatura de Bienestar, y las tres personas y el apoyo usan Beneficios | Jefatura de Bienestar | Resuelta |
| PA-05 | ¿Qué documentos se firman con FirmaGob y quién firma cada uno? **Estado:** Cerrada el 12-12-2026: las resoluciones se firman con FirmaGob, la firma electrónica del Estado, y las firma la jefa de Bienestar | Jefatura de Bienestar | Resuelta |
| PA-07 | ¿Qué significan UNR, PSGS, PCGS, SERBIMA, el parentesco "Duplo" y los códigos 0, 1, 2, 3 y 5 de IND_TIT, y dónde se registran? **Estado:** Revisada el 12-12-2026: UNR es la Unidad Nacional de Remuneraciones, que paga las remuneraciones, envía las planillas de descuento de los afiliados y recibe la nómina de afiliados a descontar. SERBIMA es el servicio de bienestar del magisterio (docentes), de los años 2000; probablemente ya no funciona. PSGS, PCGS, el parentesco «Duplo» y los códigos 0, 1, 2, 3 y 5 de IND_TIT quedan pendientes: Mauricio subirá los códigos más adelante | Jefatura de Bienestar | Antes del MVP |
| PA-08 | ¿Cuáles son las definiciones formales de afiliado, beneficio y subsidio? **Estado:** Cerrada el 12-12-2026: las definiciones formales de afiliado, beneficio y subsidio están en el Documento de beneficios de afiliados, que se convertirá en una tabla paramétrica donde esos datos se registran cada año | Jefatura de Bienestar | Resuelta |
| PA-09 | Reglamento y topes vigentes; exportación completa de nemónicos (llegó 1 registro); confirmar el tope anual por afiliado; revisar coberturas con el código contable del otro sistema de salud. **Estado:** Cerrada el 12-12-2026: Mauricio tiene el reglamento con los topes vigentes; el único registro de la exportación de nemónicos fue un error en la carga de datos; el tope anual por afiliado se mantiene, es variable y lo define el consejo o el directorio de Bienestar; y se mantiene la codificación contable del otro sistema de salud para revisar coberturas | Jefatura de beneficios | Resuelta |
| PA-10 | ¿Cuándo un beneficio es duplicado? Los DBF muestran 19 casos de igual gasto en solicitudes distintas. **Estado:** Cerrada el 12-12-2026: un afiliado puede pedir N beneficios, el total no puede superar el tope anual, y no se pueden repetir las boletas (la misma boleta en dos solicitudes es duplicado) | Jefatura de beneficios | Resuelta |
| PA-11 | Formatos y muestras de UNR, banco, cartola, aportes, prestaciones, SIGFE y SUSESO. **Estado:** Revisada el 12-12-2026: Mauricio conseguirá el formato y una muestra de los archivos de banco, aportes y prestaciones. Queda pendiente de esa entrega. Lo que ya se sabe: el listado de transferencias al banco lleva al menos el RUT del afiliado, la cuenta corriente, el tipo de cuenta y el monto a transferir | Jefatura de finanzas | Antes del MVP (banco, aportes, prestaciones) |
| PA-12 | ¿Cuáles son los montos de aportes en UF y prima? (La cuota social es variable y la calcula remuneraciones, RN-041). **Estado:** El 12-12-2026 Mauricio la dejó para revisarla el lunes 14-12-2026 | Jefatura de finanzas | Antes del MVP |
| PA-13 | Valores de alcance líquido, método de amortización y si Consejo y directorio son el mismo órgano. **Estado:** El 12-12-2026 quedó marcada para la fase 2 | Consejo | Fase 2 |
| PA-14 | ¿Cómo se calcula el aporte de jardín infantil? **Estado:** Cerrada el 12-12-2026: el aporte de jardín infantil es un monto definido en el documento del directorio de Bienestar (el mismo de PA-08), que pasará a la tabla paramétrica anual | Jefatura de Bienestar | Resuelta |
| PA-15 | ¿Cuáles son las metas de SLA por actividad? **Estado:** Cerrada el 12-12-2026: los plazos de atención son variables y quedan en el módulo de configuración de parámetros que define el Consejo, que administra todos esos valores | Jefatura de beneficios | Resuelta |
| PA-16 | ¿Se aceptan las metas no funcionales [SUGERIDO]? **Estado:** Cerrada el 12-12-2026: se aceptan las metas sugeridas | Jefatura del proyecto | Resuelta |
| PA-17 | ¿Quién responde por respaldo y recuperación y con qué objetivos? **Estado:** Cerrada el 12-12-2026: la base de datos se respalda todos los días y el sistema se debe recuperar en 24 horas laborales. No se nombró un responsable; la infraestructura la provee TI del Ministerio (PA-24) | TI | Resuelta |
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
| PA-31 | Cargos de cuota social (origen, frecuencia, monto y regularización resueltos en RN-041 y RN-042): ¿el archivo de no descontados informa el monto?, ¿existen descuentos parciales?, ¿el monto viene en UF o en pesos?, ¿cómo se generan los cargos de jubilados y pasivos?, ¿cómo se separa el aporte institucional del aporte del afiliado? **Estado:** Cerrada el 12-12-2026: el archivo de no descontados no informa el monto; no hay descuentos parciales, la cuota social se descuenta toda o nada, y si se acumulan varias cuotas deben pagarse todas juntas; la cuota es en pesos; si el afiliado no paga, no se le pueden dar nuevos beneficios hasta que pague; los jubilados y pasivos pagan la cuota con una transferencia al banco o con un pago manual directo en la oficina de Finanzas; el aporte institucional y el del afiliado se separan solo a nivel de cuenta contable | Jefatura de Bienestar y Contabilidad | Resuelta |
| PA-32 | Pagos: ¿qué perfiles del sistema usan Beneficios, Finanzas y el jefe de finanzas?, ¿se exige doble aprobación y aviso al afiliado cuando cambia su cuenta? **Estado:** Cerrada el 12-12-2026: la jefa de Bienestar puede aprobar y generar beneficios, y cancelarlos o eliminarlos; el perfil Finanzas puede generar pagos; el jefe de Finanzas puede enviar al banco el listado de transferencias electrónicas, que lleva al menos el RUT del afiliado, la cuenta corriente, el tipo de cuenta y el monto a transferir; el perfil Beneficios puede crear, modificar y aprobar solicitudes; los pagos requieren doble aprobación. La cuenta de transferencia queda en el perfil del afiliado: en el MVP se hace una carga masiva de las cuentas, la unidad de Finanzas puede actualizarlas, y el registro por el propio afiliado queda para cuando los afiliados entren al sistema (fase 2). Debe existir un log de todas las modificaciones que hace cualquier perfil, incluido el afiliado; el DRS ya lo cubre con RF-ACC-005, RNF-008 y la tabla auditoria.evento. Todo cambio de la cuenta de transferencia se notifica al afiliado, también cuando lo hace el propio afiliado (para que se entere a tiempo si no fue él), y en ese caso se avisa además a Finanzas | Jefatura de Bienestar y Jefatura de finanzas | Resuelta |
