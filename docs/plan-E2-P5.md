# Plan del paso E2-P5 · Cargas: registro con respaldo, prórrogas y aprobación

Estado: **aprobado por Mauricio el 18-12-2026, con D-E2-P5-1 a D-E2-P5-4 y S-1 a S-9** · Fecha: 18-12-2026 · Aprueba: Mauricio (etapa MVP)

Parte de docs/plan-E2.md (paso E2-P5) y depende de E2-P1. Cubre RF-CAR-001 y RF-CAR-002, RN-012, RN-033 y RN-032 (sin borrado físico), y la pantalla PT-08. El aviso de vencimiento (RF-CAR-003) es E2-P6. Una «carga» es una persona que depende de un afiliado y puede recibir beneficios: en el diccionario, `afiliado.beneficiario` y `afiliado.prorroga`.

Avance (18-12-2026): P5.1 hecho y verificado con `mvn clean verify` (75 unitarias y 335 de integración). P5.2 hecho (aprobar y rechazar, prórrogas, vigencia, corrección de datos personales). P5.1 a P5.4 hechos.

Ajustes al implementar:

- P5.1: el respaldo es obligatorio al registrar, así que no hay un paso aparte de «enviar a aprobación»: la carga nace Pendiente, ya con su respaldo.
- P5.1: `afiliado` no consulta tablas de otros módulos: los datos de la persona vienen de `Personas` y el nombre del parentesco de `Catalogos`.
- P5.1: V21 usa resuelta_por y resuelta_en (como la cuenta bancaria) y no aprobado_por y aprobado_en del diseño; se corrige el diseño en P5.4.
- P5.1: el respaldo es un documento de tipo REX_CARGA con entidad beneficiario; la descarga queda auditada por el módulo de documentos.
- P5.2: aprueba quien tiene crear y aprobar con un mismo perfil en CAR (`CX`); quien registró no aprueba. Las prórrogas usan la entidad `prorroga` para su respaldo REX_CARGA. `disponible(id)` y `terminoVigente(id)` dicen si la carga está vigente. `corregirPersona` corrige datos personales en cualquier estado, con auditoría (acción MODIFICAR_PERSONA).
- P5.3: la lista PT-08 es por afiliado (`/afiliados/{id}/cargas`) con filtros de estado, vigencia y parentesco; el filtro por texto se omitió para no poner nombres de menores en la dirección, y no hay lista global de cargas. La carga tiene su pantalla (`/cargas/{id}`) con prórrogas, respaldos y aprobación. La pantalla no ofrece aún corregir una carga rechazada ni los datos personales (el servicio ya los permite): queda como pendiente para decidir con Mauricio.
- P5.4: revisión de seguridad sin hallazgos: permiso y alcance en cada lectura y cambio (404 fuera de la región), la prórroga y su respaldo se verifican como propios de la carga, los datos personales viajan en el cuerpo de un POST y no en la dirección ni en logs, descargas siempre como adjunto y auditadas, formularios con CSRF, versión comprobada en cada cambio. Se corrigieron los diseños de `beneficiario` y `prorroga` en diseno-proyecto.md.

## 1. Decisiones ya tomadas (respuestas del 18-12-2026)

- **D-E2-P5-1:** parentescos de una carga: Hijo(a), Cónyuge o conviviente, Padre y Madre. «Duplo» queda fuera hasta cerrar PA-07. No se siembran en Flyway: se cargan por pantalla, como los demás datos de Bienestar (D-P6B-2).
- **D-E2-P5-2:** el RUT de la carga es obligatorio; no se registra una carga sin RUT.
- **D-E2-P5-3:** una prórroga necesita aprobación, igual que la carga: la registra Beneficios con su REX y vale cuando la Jefatura la aprueba, que no es quien la registró.
- **D-E2-P5-4:** la fecha de término es obligatoria y no puede ser anterior al inicio.

## 2. Propuestas por confirmar [SUGERIDO]

- S-1 [SUGERIDO]: registran y corrigen Beneficios y la Jefatura (C o M de CAR con alcance total); aprueban o rechazan solo quienes tienen crear y aprobar con un mismo perfil (la Jefatura de Bienestar), y no quien registró. Finanzas y la Jefatura regional solo ven; la Coordinación regional ve las cargas de su región (V:R).
- S-2 [SUGERIDO]: estados Pendiente, Aprobada y Rechazada. Una carga rechazada (con motivo) se corrige y vuelve a Pendiente; no se borra (RN-032).
- S-3 [SUGERIDO]: la carga está vigente si está Aprobada y hoy cae entre su inicio y su término; el término vigente es el de la última prórroga aprobada. Una carga pendiente o rechazada no está disponible para un beneficio (RF-CAR-001).
- S-4 [SUGERIDO]: el respaldo es obligatorio: el documento de la resolución (REX) en PDF, JPEG o PNG de hasta 10 MB, más el número de la REX. Sin respaldo no se envía a aprobación; lo mismo para cada prórroga.
- S-5 [SUGERIDO]: solo se registra una carga a un afiliado con afiliación vigente. Si el afiliado se desafilia, sus cargas no cambian: dejan de usarse porque el afiliado no está habilitado.
- S-6 [SUGERIDO]: una persona puede ser carga de un solo afiliado a la vez en estado Pendiente o Aprobada (hijo de dos afiliados: queda con quien la registre primero). Pendiente de confirmar con Bienestar si hace falta permitir dos.
- S-7 [SUGERIDO]: la persona de la carga se crea o se reutiliza por RUT con el módulo persona (nombres, apellidos, sexo y fecha de nacimiento obligatorios); los datos de menores se ven solo con el permiso de la matriz y el alcance del usuario.
- S-8 [SUGERIDO]: una carga aprobada no cambia su parentesco, inicio, término ni REX: se amplía con una prórroga. Sí se corrigen sus datos personales, con auditoría. Anular una carga aprobada exige N (Administrador).
- S-9 [SUGERIDO]: pantalla PT-08 «Cargas» con lista y filtros (estado, vigencia, parentesco, texto), y la carga en una pantalla propia con sus prórrogas y el respaldo; la ficha del afiliado agrega el botón «Cargas».

## 3. Alcance por paso

| Paso | Contenido |
|---|---|
| P5.1 | V21: `afiliado.beneficiario` y `afiliado.prorroga` con sus reglas; servicio para registrar y corregir una carga con respaldo |
| P5.2 | Enviar a aprobación, aprobar, rechazar, prórrogas y vigencia |
| P5.3 | Pantallas: lista PT-08, carga con prórrogas y botón en la ficha |
| P5.4 | Revisión de seguridad y documentación |

Rama `feature/E2-P5-cargas`, un commit por paso con `mvn clean verify` en verde; decisiones en docs/decisiones.md al aprobar.

## 4. Seguridad y datos

- Datos de menores: permiso y alcance validados en el servidor; fuera de la región, 404; sin datos personales en logs ni en la dirección (el RUT viaja en el cuerpo de un POST).
- Auditoría de cada alta, cambio, aprobación y prórroga; los adjuntos pasan por documento, que valida su contenido.
- Quien registra no aprueba (RN-033); versión comprobada en cada cambio.

## 5. Impacto en pipeline y operación

Sin cambios en Jenkins. Una migración nueva (V21) que solo agrega tablas.

## 6. Reversa

Se revierte con el pull request; V21 solo crea tablas y en una base ya migrada se deshace con una migración nueva.

## 7. Pendientes

- PA-07: significado de «Duplo» y de los códigos de IND_TIT (no se usan en este paso).
- Si una persona puede ser carga de dos afiliados a la vez (S-6).
- Aviso de vencimiento y de prórroga al afiliado: E2-P6.
