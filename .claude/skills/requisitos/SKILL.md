---
name: requisitos
description: Levanta y documenta requisitos antes de diseñar o programar una función o un proyecto nuevo.
---

# Requisitos

No diseñes ni escribas código hasta que se aprueben los requisitos. Lee primero CLAUDE.md.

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
5. Guarda el resultado en docs/requisitos.md y espera aprobación.

## El documento incluye

Objetivo, usuarios, alcance y fuera de alcance, requisitos funcionales numerados, requisitos no funcionales, datos personales, criterios de aceptación, riesgos y pendientes.
