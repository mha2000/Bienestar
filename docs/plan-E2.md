# Plan de la etapa E2 · Afiliados y cargas

Estado: **aprobado por Mauricio el 16-12-2026, con D-E2-1 a D-E2-4 y S-1 a S-5** · Fecha: 16-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance: E2-P1 implementado el 16-12-2026 en `feature/E2-P1-afiliados` (docs/plan-E2-P1.md) y E2-P2 el 18-12-2026 en `feature/E2-P2-incorporacion` (docs/plan-E2-P2.md) y E2-P3 el 18-12-2026 en `feature/E2-P3-estados` (docs/plan-E2-P3.md) y E2-P4 el 18-12-2026 en `feature/E2-P4-cuenta-bancaria` (docs/plan-E2-P4.md). Sigue E2-P5.

Sección 20.1 del DRS: «E2 Afiliados: AFI, CAR y primer ensayo de migración». Usa las secciones 6.4 y 6.5 (requisitos), 10.4 y 10.6 (modelo de datos), 11 (PT-06 a PT-08), 14 (migración), la matriz de permisos 0.4 (P-04, P-05, C-01, C-02, C-07) y lo construido en E1: persona, catálogos, Consejo, documentos, folios y proceso anual.

Respuestas del 16-12-2026, que se registran como decisiones al aprobar:

- **D-E2-1:** el primer ensayo de migración se aborda con un proceso de importación de afiliados y cargas (tablas temporales, validación, informe de excepciones y cuadratura), probado solo con datos inventados. Mauricio lo ejecuta en su PC con datos enmascarados. Ningún dato real pasa por el repositorio ni por Claude (AUD-30).
- **D-E2-2:** hasta que existan los descuentos (E4), la morosidad es una marca manual de la Jefatura de Bienestar, con motivo e historial, que recalcula la habilitación. En E4 la marcará el proceso de descuentos.
- **D-E2-3:** la región de un afiliado es la de la comuna de su unidad. Un afiliado sin unidad, o con una unidad sin comuna, no lo ve ninguna Coordinación regional.
- **D-E2-4:** el banco de la cuenta bancaria sale de un catálogo de bancos sembrado desde la lista oficial de la CMF, con copia y huella en docs/fuentes. La descarga se pide antes de hacerla.

## 1. Objetivo y comprobación

Que Bienestar registre y mantenga a sus afiliados y sus cargas en el sistema: incorporación aprobada por la Jefatura, ficha con antecedentes, estados y habilitación, desafiliación con su resolución, cuenta bancaria aprobada por el Jefe de Finanzas, cargas aprobadas con aviso de vencimiento, y un proceso de importación listo para el primer ensayo.

Se comprueba así:

- `mvn clean verify` en verde en cada paso, con cobertura de 80 % o más.
- Prueba manual por paso (sección 1 de cada plan de paso), que hace Mauricio.
- El proceso de importación corre sobre un juego de datos inventado con errores conocidos y su informe los detecta todos; Mauricio lo corre después con datos enmascarados.

## 2. Requisitos que cubre

| Requisito | Paso |
|---|---|
| RF-AFI-001 Incorporación (RN-002, RN-049, RN-050, RN-033, RN-037) | E2-P2 |
| RF-AFI-002 Antecedentes del afiliado (RN-032) | E2-P1 |
| RF-AFI-003 Estados y habilitación (RN-003, RN-005) | E2-P3 |
| RF-AFI-004 Desafiliación (RN-007, RN-034, RN-035, RN-037) | E2-P3 |
| RF-AFI-005 Consulta y exportación, con filtro regional (RN-028, RN-030) | E2-P1 |
| RF-AFI-006 Cuenta bancaria aprobada (RN-040, RN-046, RN-055, C-07) | E2-P4 |
| RF-CAR-001 y 002 Cargas y su aprobación (RN-012, RN-033) | E2-P5 |
| RF-CAR-003 Aviso de vencimiento (RN-013, INT-03) | E2-P6 |
| Sección 14 Migración: importación de afiliados y cargas, primer ensayo | E2-P7 |

Criterio de terminado: el de CLAUDE.md.

## 3. Módulos y límites

| Módulo | Cambio en E2 | Depende de |
|---|---|---|
| afiliado | Nuevo: afiliado, incorporación, desafiliación, estados, cuentas bancarias, beneficiarios (cargas) y prórrogas | persona, catalogo, consejo, documento, auditoria, comun (diseño, sección 4) |
| persona | Direcciones y contactos (persona.direccion y persona.contacto, sección 10.4) | auditoria |
| catalogo | Catálogo de bancos (D-E2-4) | sin cambios |

- **Región sin cruzar módulos (D-E2-3):** afiliado guarda una copia controlada de la región, que calcula al guardar desde la unidad elegida, con la interfaz pública de catalogo. Se recalcula al cambiar la unidad; si después cambia la comuna de una unidad en el catálogo, se informa en el plan del paso cómo se actualiza.
- **Alcance del usuario:** el filtro de la Coordinación regional necesita la región y el alcance del usuario que consulta. Cómo lo obtiene afiliado sin depender de acceso se resuelve en el plan de E2-P1.
- **Folios:** la solicitud de incorporación y la desafiliación llevan folio anual con `Folios` (P6B); exigen el año abierto.

## 4. Pantallas

Cada boceto se presenta en el plan de su paso, según la skill ux-ui.

| Pantalla | Roles (matriz 0.4) | Paso |
|---|---|---|
| PT-06 Búsqueda de afiliados | ADM, JBI, BNF, FIN, JFI, COO (P-04) | E2-P1 |
| PT-07 Ficha de afiliado: personal, laboral, previsión y salud, historial | Los mismos (P-04, P-05) | E2-P1, crece en P2 a P5 |
| Solicitud de incorporación y su aprobación | BNF registra; JBI aprueba (P-04, X) | E2-P2 |
| Estados, morosidad y desafiliación | JBI (P-04) | E2-P3 |
| Cuenta bancaria y su aprobación | FIN modifica la cuenta (C-07); JFI aprueba (X) | E2-P4 |
| PT-08 Cargas y su aprobación | BNF registra; JBI aprueba (P-05) | E2-P5 |
| Importación de afiliados y cargas, con informe | ADM (sin pantalla PT propia: [SUGERIDO] PT-14 Carga de archivos) | E2-P7 |

## 5. Base de datos

Una migración Flyway por paso, con las tablas de las secciones 10.4 y 10.6 que use: persona.direccion y persona.contacto; afiliado.afiliado, solicitud_incorporacion, desafiliacion, estado_historial, cuenta_bancaria, beneficiario y prorroga; catalogo.banco; tablas temporales de importación. Sin datos reales; el catálogo de bancos desde la CMF.

## 6. Seguridad y datos personales

- Datos personales y sensibles: RUT, fecha de nacimiento, salud y previsión, cuenta bancaria y datos de menores (cargas). Se muestran solo con el permiso de la matriz y el alcance del usuario; la exportación queda auditada.
- Logs sin RUT ni datos personales; las pruebas usan RUT y nombres inventados.
- La cuenta bancaria nunca aparece completa en logs ni en la auditoría más allá de lo necesario para rastrear el cambio [SUGERIDO: últimos 4 dígitos].
- Ley 21.719 (vigencia 15-10-2027): finalidad y conservación quedan en los pendientes de CLAUDE.md; E2 no las resuelve.

## 7. Pasos

Cada paso tiene su plan detallado (docs/plan-E2-Pn.md), con preguntas y propuestas, que se aprueba antes de programar; termina con `mvn clean verify` en verde y su pull request.

| Paso | Contenido | Depende de |
|---|---|---|
| E2-P1 | Módulo afiliado, ficha (PT-07) y búsqueda con exportación (PT-06), direcciones y contactos de la persona, región del afiliado y filtro regional | — |
| E2-P2 | Solicitud de incorporación con folio, aprobación de la Jefatura y alta de la afiliación (RN-002, RN-049, RN-050) | P1 |
| E2-P3 | Estados, morosidad manual (D-E2-2), habilitación con historial y desafiliación con resolución y acuerdo para la renuncia | P1 |
| E2-P4 | Catálogo de bancos (CMF), cuenta bancaria, aprobación del Jefe de Finanzas y aviso del cambio (RN-055) | P1 |
| E2-P5 | Cargas (PT-08): registro con respaldo, prórrogas y aprobación de la Jefatura | P1 |
| E2-P6 | Aviso de vencimiento de cargas por correo, proceso diario y registro de envíos | P5 |
| E2-P7 | Importación de afiliados y cargas: tablas temporales, validación, informe de excepciones y cuadratura (D-E2-1) | P1 a P5 |

## 8. Impacto en pipeline y operación

- E2-P6 agrega una tarea programada: con varias réplicas, solo una debe enviar los avisos (ver S-4).
- Sin cambios en Jenkins: P7 de E1 sigue pendiente de sus datos.

## 9. Reversa

Cada paso se revierte con su pull request. Las migraciones solo agregan tablas y columnas; en una base ya migrada se deshacen con una migración nueva y en desarrollo la base se puede recrear.

## 10. Por confirmar con esta aprobación

| N.º | Propuesta [SUGERIDO] |
|---|---|
| S-1 | E2 se trabaja como E1: un plan detallado y un pull request por paso, en ramas `feature/E2-Pn-nombre` |
| S-2 | La habilitación se calcula: vigente y no moroso. La «habilitación manual excepcional» de RF-AFI-003 (sugerida en el DRS) queda fuera de E2 hasta que Bienestar la confirme |
| S-3 | La renuncia exige el acuerdo del Consejo antes de fijar la baja (RN-034, diccionario 10.6); los demás motivos (no pago, desvinculación, fallecimiento, permiso sin goce, otro) solo exigen motivo y fecha, como supone el DRS |
| S-4 | El aviso de vencimiento usa la programación de Spring y un bloqueo de PostgreSQL para que corra en una sola réplica, sin dependencias nuevas; la hora se configura por ambiente |
| S-5 | La importación (E2-P7) lee archivos CSV en UTF-8 exportados desde los DBF, con un diccionario de equivalencias por columna; la conversión desde DBF y su codificación se hace fuera del sistema |

## 11. Pendientes que afectan a E2

- **PA-07:** significado de PSGS, PCGS, el parentesco «Duplo» y los códigos de IND_TIT. Mientras tanto, esos campos se guardan como vienen, sin catálogo.
- **PA-22:** cuál de los dos códigos de dependencia es la unidad; afecta a la importación (P7) y a la región del afiliado.
- **RN-050 [VALIDAR]:** que la Jefatura, y no el Consejo, apruebe la incorporación, con Jurídica.
- **Formulario de afiliación:** qué campos trae, para la solicitud de incorporación (P2).
- **Correo (INT-03):** remitente y SMTP de QA y operaciones, para los avisos (P6) y el aviso de cambio de cuenta (P4).
- **Formato de exportación de los DBF** y el diccionario de equivalencias (sección 14.2), para P7.
- **Ley 21.719:** finalidad, conservación y derechos sobre los datos de afiliados y cargas.
- Siguen abiertos de E1: P6C (PA-11), P7 (Jenkins), pruebas manuales y la visibilidad del repositorio.
