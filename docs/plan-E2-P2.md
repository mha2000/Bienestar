# Plan del paso E2-P2 · Solicitud de incorporación

Estado: **aprobado por Mauricio el 17-12-2026, con D-E2-P2-1 a D-E2-P2-4 y S-1 a S-5** · Fecha: 17-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance (18-12-2026): P2.1 a P2.5 hechos y verificados con `mvn clean verify` (75 pruebas unitarias y 282 de integración en verde, regla de cobertura cumplida).

Ajustes al implementar:

- P2.1: los adjuntos se guardan en documento.documento, que ya registra tipo y entidad; `V17` crea solo `afiliado.solicitud_incorporacion` y no hace falta `solicitud_documento`.
- P2.1: la regla de los tres adjuntos (D-E2-P2-2) se exige al enviar y otra vez al aprobar.
- P2.1: tampoco aprueba quien *envió* la solicitud, además de quien la ingresó (S-2): de otro modo la Jefatura podría completar y enviar una solicitud ajena y aprobársela.
- P2.1: se puede ingresar una solicitud incompleta; desde el inicio se exigen solo RUT, nombres y apellido paterno. El RUT no se corrige: si está mal, la solicitud se rechaza y se ingresa otra.
- P2.2: hay a lo más un documento vigente de cada clase; volver a adjuntar lo reemplaza y el anterior se conserva con borrado lógico. Los adjuntos se cambian solo con la solicitud en preparación, y cada cambio sube su versión.
- P2.2: la descarga se pide por solicitud y clase, nunca por id de documento. Adjuntar y quitar quedan en el servicio; sus formularios llegan con las pantallas de P2.3.
- P2.3: la entrada del menú se muestra solo con alcance total en AFI, porque la Coordinación regional tiene V pero no ve solicitudes (S-5). El formulario parte en blanco aunque la persona ya esté en el sistema; qué se conserva de sus datos anteriores se resuelve al registrar la afiliación, en P2.4.
- P2.4: registrar la afiliación exige crear (C) con alcance total: lo hace Beneficios, y la Jefatura también, porque ya puede registrar afiliados existentes. La fecha del primer descuento es obligatoria y no puede ser anterior a la aprobación.
- P2.4: si la persona ya estaba en el sistema, lo que la solicitud trae en blanco no borra lo que tenía (apellido materno, correos, nacimiento, sexo, cada dato de las direcciones) y sus contactos se conservan. Los nombres y el apellido paterno sí se actualizan.
- P2.4: queda pendiente qué hacer con una solicitud aprobada que ya no se puede registrar porque la persona se afilió por otra vía o un catálogo se desactivó: hoy solo se avisa, y la solicitud sigue aprobada y bloquea una nueva.
- P2.5: revisión de seguridad de todo E2-P2, sin hallazgos. Se comprobó: permiso y alcance en cada ruta (la Coordinación regional recibe 404); descarga solo por solicitud y clase, siempre como archivo adjunto y con `nosniff`; consultas con parámetros; el RUT y la búsqueda viajan por POST; nadie aprueba lo que ingresó o envió; versión comprobada en cada cambio; el ingreso no muestra datos de una persona ya registrada.

Parte de docs/plan-E2.md (paso E2-P2) y depende de E2-P1. Usa RF-AFI-001, RN-002, RN-004, RN-033, RN-049, RN-050 y el formulario «Solicitud de afiliación funcionario/a activo/a 2026» del Servicio de Bienestar, entregado por Mauricio el 17-12-2026.

Respuestas del 17-12-2026, que se registran como decisiones al aprobar:

- **D-E2-P2-1:** el formulario no trae sexo ni institución; los completa Beneficios al ingresar la solicitud.
- **D-E2-P2-2:** para pasar a la Jefatura, la solicitud exige tres adjuntos: formulario firmado, última liquidación de sueldo y designación de beneficiario (seguro de vida y subsidio de fallecimiento). La REX de cargas es opcional.
- **D-E2-P2-3:** la fecha de afiliación es el día en que la Jefatura aprueba la solicitud. La fecha del primer descuento se registra aparte.
- **D-E2-P2-4:** la cuenta bancaria del formulario se ingresa en E2-P4. En P2 queda solo en el formulario adjunto.

## 1. Objetivo y comprobación

Que Beneficios ingrese la solicitud de una persona que quiere afiliarse, con sus antecedentes y adjuntos; que la Jefatura la apruebe, la rechace o la devuelva; y que de una solicitud aprobada nazca la ficha de afiliado.

Se comprueba con `mvn clean verify` en verde (cobertura de 80 % o más) y esta prueba manual, con datos inventados:

1. Con el año abierto en Catálogos » Procesos anuales, Beneficios ingresa una solicitud: recibe su folio.
2. Intenta enviarla sin la liquidación: el sistema dice qué falta.
3. Adjunta y envía. La Jefatura la devuelve con una observación; Beneficios la corrige y la reenvía.
4. La Jefatura la aprueba. Beneficios registra la afiliación, con la fecha del primer descuento.
5. La persona aparece en Afiliados, con fecha de afiliación igual al día de la aprobación.

## 2. Del formulario al sistema

| Campo del formulario | Dónde queda |
|---|---|
| Nombres, apellido paterno y materno, RUT, fecha de nacimiento | Identificación y antecedentes de la persona |
| Domicilio particular y comuna | Dirección particular. La región se deduce de la comuna |
| Número móvil | Teléfono particular |
| Mail personal | Correo personal |
| Nombre AFP; Fonasa o Isapre | Previsión y salud, desde los catálogos |
| Planta o contrata; grado; escalafón; fecha de ingreso al Mineduc | Datos laborales |
| Dependencia | Unidad. La provincia se deduce de su comuna |
| Teléfono (antecedentes laborales) | Teléfono laboral |
| Cuenta bancaria, tipo y banco | E2-P4 (D-E2-P2-4) |
| Declaraciones, autorización del descuento de 2 % y firma | Formulario firmado, adjunto |
| No vienen: sexo, institución | Los completa Beneficios (D-E2-P2-1) |
| No viene: situación laboral | Activo, porque este es el formulario de funcionarios activos |

## 3. Estados

```
En preparación ──enviar──▶ En revisión ──aprobar──▶ Aprobada ──registrar──▶ Afiliación registrada
      ▲                        │
      └────────devolver────────┤
                               └──rechazar──▶ Rechazada
```

| Acción | Quién | Exige |
|---|---|---|
| Ingresar y corregir | Beneficios | C o M en AFI; año abierto para asignar el folio |
| Enviar a revisión | Beneficios | Datos completos y los tres adjuntos (D-E2-P2-2) |
| Aprobar, devolver o rechazar | Jefatura de Bienestar | Crear y aprobar con un mismo perfil; devolver y rechazar llevan motivo |
| Registrar la afiliación | Beneficios (RN-050) | Solicitud aprobada y fecha del primer descuento |

## 4. Pantallas

Entrada nueva en el menú, bajo «Afiliados»: **Solicitudes de incorporación**.

```
Solicitudes de incorporación                                        [ + Nueva solicitud ]
+---------------------------------------------------------------------------------------+
| Estado [En revisión ▾]   RUT o nombre [______________]                     [ Buscar ] |
+---------------------------------------------------------------------------------------+
| Folio   | Recibida   | RUT          | Nombre               | Estado      | Adjuntos   |
| 2026-12 | 15-12-2026 | 11.111.111-1 | Pérez Inventada, Ana | En revisión | 3 de 3     |
+---------------------------------------------------------------------------------------+
```

```
Solicitud 2026-12 · Ana Pérez Inventada                                    [ En revisión ]
+---------------------------------------------------------------------------------------+
| [ Personal ]  [ Laboral ]  [ Previsión y salud ]      (los mismos campos de la ficha) |
+---------------------------------------------------------------------------------------+
| Adjuntos                                                                              |
|  ✔ Formulario firmado            formulario.pdf                          [ Descargar ]|
|  ✔ Última liquidación de sueldo  liquidacion.pdf                         [ Descargar ]|
|  ✔ Designación de beneficiario   designacion.pdf                         [ Descargar ]|
|  — REX de cargas (opcional)                                                           |
+---------------------------------------------------------------------------------------+
| Motivo (para devolver o rechazar) [__________________________________]                |
|                                    [ Devolver ]  [ Rechazar ]  [ Aprobar ]            |
+---------------------------------------------------------------------------------------+
```

## 5. Diseño

- **La solicitud guarda su propia copia de los datos.** A la persona y a la ficha se traspasan solo al registrar la afiliación. Así, ingresar una solicitud con el RUT de alguien que ya está en el sistema no le cambia ningún dato, y una solicitud rechazada no deja rastro en la persona.
- Al registrar la afiliación se reutiliza lo de E2-P1: validaciones, región según la unidad, auditoría y aviso de cambio de datos si la persona ya existía.
- afiliado agrega la dependencia hacia **documento**, para los adjuntos. Descargar un adjunto valida permiso y que pertenezca a una solicitud visible para el usuario.
- Folio anual con `Folios` (P6B), asignado al guardar por primera vez.
- `V17`: `afiliado.solicitud_incorporacion` y `afiliado.solicitud_documento`. Solo agrega tablas.

## 6. Pruebas

- Cada transición de estado, permitida y prohibida, con cada perfil.
- No se envía sin los tres adjuntos; no se aprueba lo que no está en revisión; no se registra lo que no está aprobado.
- Aceptación de RF-AFI-001: una persona a honorarios se rechaza.
- Una afiliada vigente o con otra solicitud abierta no puede tener una nueva.
- La fecha de afiliación es la de la aprobación.
- Una solicitud no cambia los datos de una persona existente hasta registrar la afiliación.
- Adjuntos: tipo y tamaño (D-P2-2) y descarga sin permiso.
- Revisión de seguridad antes del pull request.

## 7. Pasos

Rama `feature/E2-P2-incorporacion`, que parte de `feature/E2-P1-afiliados`; el pull request se abre después de integrar E2-P1. Un commit por paso, con `mvn clean verify` en verde.

| Paso | Contenido |
|---|---|
| P2.1 | V17, solicitud con folio, estados y reglas de transición |
| P2.2 | Adjuntos de la solicitud y su descarga |
| P2.3 | Pantallas de Beneficios: lista, ingreso, corrección y envío |
| P2.4 | Aprobar, devolver, rechazar y registrar la afiliación |
| P2.5 | Revisión de seguridad y documentación |

## 8. Por confirmar con esta aprobación

| N.º | Propuesta [SUGERIDO] |
|---|---|
| S-1 | Se puede **devolver** una solicitud para corregirla, además de aprobarla o rechazarla. El DRS solo menciona aprobar y rechazar |
| S-2 | Quien ingresó la solicitud no la puede aprobar, aunque sea de la Jefatura (RN-033) |
| S-3 | Aprobar es de la Jefatura: se exige crear y aprobar con un mismo perfil, porque el Jefe de Finanzas también tiene aprobar en afiliados, para las cuentas bancarias |
| S-4 | Una persona puede tener una sola solicitud abierta. Si le rechazaron una, puede presentar otra |
| S-5 | La Coordinación regional no ve las solicitudes; ve al afiliado cuando ya está registrado |

## 9. Pendientes

- **Jubilados:** este formulario es de funcionarios activos. Si los jubilados usan otro (RN-049), se agrega cuando se entregue; mientras tanto, los ya afiliados se registran con «Registrar afiliado existente».
- **Recepción por correo:** el formulario se envía hoy a la casilla de Bienestar. P2 supone que Beneficios ingresa la solicitud en el sistema; que la llene la propia persona es de la fase 2 (PA-02).
- **Aviso del resultado** a quien postuló: no está en el DRS y no se incluye.
- **RN-050 [VALIDAR]** con Jurídica: que apruebe la Jefatura y no el Consejo.
