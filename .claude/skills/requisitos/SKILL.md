---
name: requisitos
description: Consulta y mantiene los requisitos del Sistema de Bienestar; úsala antes de diseñar o programar una función, o cuando cambie un requisito.
---

# Requisitos · Sistema de Bienestar

Lee primero CLAUDE.md.

## Fuentes

| Archivo | Contenido |
|---|---|
| docs/DRS-Sistema-de-Bienestar-v0.2.md (y .docx) | DRS completo: procesos, requisitos, modelo de datos, pantallas y anexos |
| requisitos-proyecto.md, en esta carpeta | Resumen del DRS con el formato de plantilla-requisitos.md |
| docs/diseno-proyecto.md | Diseño de arquitectura y modelo de datos del MVP |
| matriz-permisos.md, en esta carpeta | Roles, alcances y permisos |

El DRS v0.2 está **aprobado de forma provisional para generar el MVP** (10-12-2026). En la etapa MVP todas las aprobaciones las realiza Mauricio. Las condiciones del Anexo D.8 y las preguntas abiertas siguen vigentes. La arquitectura y el modelo de datos están aprobados (10-12-2026) y resumidos en docs/diseno-proyecto.md; incluyen los agregados A-1 a A-5, aprobados el mismo día.

## Alcance

- MVP (R1): ACC, CAT, CSJ, AFI, CAR, BEN, PAG, carga de aportes, reportes básicos y migración. Piloto a fines de 2027; producción el 01-01-2028.
- Fases siguientes (R2 a R4): secciones 2.2 y 20 del DRS.
- Segunda parte, excluida de esta versión (Anexo E): finanzas, contabilidad y continuidad del negocio (AUD-10 a AUD-17) y AUD-24 a AUD-27. No la diseñes ni la programes sin un levantamiento aprobado.

## Reglas

- Usa los identificadores del DRS: RF-XXX-nnn, RN-nnn, RNF-nnn, PA-nn, PT-nn y PRB-XXX-nnn. Los pull requests y las pruebas los citan así (donde otra skill diga RF-nn-nn, usa este formato).
- No inventes información de negocio. Lo que falte se registra como pregunta abierta (PA-nn).
- Marca como [SUPUESTO] lo que asumas, con su justificación, y como [SUGERIDO] lo que agregues.
- Cada requisito es atómico, verificable y usa «debe».
- Redacta en español formal y técnico.
- No copies nombres, RUT ni otros datos reales en documentos, pruebas ni commits.

## Antes de trabajar una función

1. Lee su requisito en requisitos-proyecto.md y su detalle en la sección 6 del DRS.
2. Revisa las preguntas abiertas y la sección «Condiciones para aprobar» (sección 10 de requisitos-proyecto.md). Si la función depende de una, pregunta antes de seguir.
3. Revisa los permisos en matriz-permisos.md.

El MVP ingresa con usuario y contraseña propios (decisión del 10-12-2026). Contraseñas según RN-047 y sin doble factor en el MVP. La configuración y los datos de la base van en un archivo .env que nunca se sube al repositorio.

## Cuando cambie un requisito

1. Pregunta de a poco, sin suponer respuestas. Si trata datos personales: finalidad, base legal, datos sensibles, quién accede, conservación, eliminación y derechos de las personas (Ley 21.719, vigencia 15 de octubre de 2027, con validación legal).
2. Pregunta por la normativa y los datos de referencia: qué leyes, decretos, reglamentos, dictámenes o circulares definen la regla, qué listas oficiales usa y qué valores cambian en el tiempo. Regístralos según .claude/skills/arquitectura/datos-de-referencia.md.
3. Escribe criterios de aceptación comprobables con una prueba.
4. Actualiza el DRS, requisitos-proyecto.md y matriz-permisos.md, y espera aprobación.
