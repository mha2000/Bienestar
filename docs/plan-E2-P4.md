Estado: aprobado por Mauricio el 18-12-2026

# Plan del paso E2-P4 · Cuenta bancaria del afiliado y catálogo de bancos

Parte de docs/plan-E2.md (paso E2-P4) y depende de E2-P1. Cubre RF-AFI-006, RN-040, RN-046 y RN-055, la fila C-07 de la matriz y AUD-19 (aviso del cambio). Usa D-E2-4 (catálogo de bancos de la CMF) y D-E2-P1-3 y D-E2-P1-4 (a quién se avisa).

Avance (18-12-2026): P4.1 a P4.4 hechos y verificados con `mvn clean verify` (75 unitarias y 328 de integración).

Ajustes al implementar:

- P4.1: la CMF no publica un archivo; se leyó la página «Bancos» y se guardó copia de la página con su huella. El código es el SBIF, con tres cifras (62 y 63 se guardan como 062 y 063).
- P4.2: Finanzas solo tiene V en AFI en la matriz; registrar se permite por su perfil, o con M y X de AFI (la Jefatura). Aprobar y rechazar es solo del perfil Jefe de Finanzas: la Jefatura tiene X en AFI, pero RN-046 reserva la aprobación de cuentas al Jefe de Finanzas.
- P4.3: el aviso sale al registrar la cuenta y al aprobarla; al rechazar no se avisa.
- P4.4: revisión de seguridad de todo E2-P4, sin hallazgos. Se comprobó: permiso en cada ruta y el mismo control en el servicio; alcance por región (404 fuera de la región); una cuenta de otro afiliado en la dirección da 404; quien registra no aprueba; versión comprobada en cada cambio; el número viaja en el cuerpo del POST, no se devuelve a la pantalla ni se escribe en la auditoría ni en el aviso; solo Finanzas y el Jefe de Finanzas lo ven completo; consultas con parámetros; formularios con token CSRF y textos escapados.
- Falta probar a mano (Mauricio): sección 1 de este plan.

## 1. Decisiones ya tomadas

- D-E2-4: el banco sale de un catálogo sembrado desde la lista oficial de la CMF, con copia y huella en docs/fuentes.
- D-E2-P4-1 (18-12-2026, respuesta a la pregunta de esta etapa): la lista de bancos se descarga del sitio de la CMF; antes de bajarla se pide permiso con nombre, sitio y tamaño.
- RN-040 y RN-046: una cuenta sin aprobar no entra en una nómina; la aprueba el Jefe de Finanzas.
- RN-055 y C-07: Finanzas actualiza la cuenta; todo cambio se avisa al afiliado y, si lo hizo el propio afiliado, también a Finanzas.

## 2. Respuestas a las propuestas (18-12-2026)

Mauricio confirmó S-1 a S-6 y S-8 tal como se proponen; S-7 se aprueba con el plan.

- S-1: una cuenta por afiliado en uso (vigente); las anteriores quedan como historial, no se borran (RN-032).
- S-2: quién registra o cambia la cuenta: Finanzas (M) y la Jefatura de Bienestar (VCMXE); Beneficios no.
- S-3: una cuenta nueva queda «Pendiente»; solo el Jefe de Finanzas (X) la aprueba o la rechaza con motivo; quien la registró no la aprueba. Mientras no se apruebe, sigue siendo la vigente la anterior aprobada.
- S-4: tipos de cuenta: Corriente, Vista, Ahorro y RUT (Cuenta RUT).
- S-5: el número de cuenta se muestra enmascarado (solo los últimos 4 dígitos) salvo a Finanzas y al Jefe de Finanzas; todo cambio queda auditado con valores enmascarados.
- S-6: aviso del cambio por correo a la persona, a su primer correo registrado (D-E2-P1-4), sin el número; si falla, log evento=AVISO_CAMBIO_NO_ENVIADO.
- S-7: la cuenta no se valida contra el banco; se valida el formato (solo dígitos, 6 a 20) y que el banco esté activo.
- S-8: la cuenta se ingresa en una pantalla propia «Cuenta bancaria», con un botón en la ficha, y la importación de E2-P7 la carga como pendiente de aprobación.

## 3. Pasos

| Paso | Contenido |
|---|---|
| P4.1 | V19: catálogo `catalogo.banco` sembrado desde la CMF (con copia y huella en docs/fuentes) y pantalla genérica PT-05 |
| P4.2 | V20: `afiliado.cuenta_bancaria` con estado y servicio: registrar, aprobar, rechazar, historial |
| P4.3 | Pantalla de la cuenta en la ficha y aviso del cambio |
| P4.4 | Revisión de seguridad y documentación |

Rama `feature/E2-P4-cuenta-bancaria`, un commit por paso con `mvn clean verify` en verde; su pull request se abre después de integrar los anteriores.

## 4. Seguridad y datos

La cuenta es un dato financiero: acceso solo con permiso de AFI, enmascarada por defecto, sin aparecer en logs ni en la dirección; auditoría de cada cambio; todas las consultas con parámetros.

## 5. Reversa

Migraciones que solo agregan tablas; se revierte con el pull request.

## 6. Pendientes

- Archivo y formato del banco (PA-11): este paso no genera el listado de transferencias.
