# Ahorro de tokens

Cada llamada de Claude vuelve a leer toda la conversación. El costo crece con el largo del chat, no con lo que devuelven las herramientas. En Bienestar (7 días, 2 chats) el 63 % del costo fue lectura de caché y el 22 %, escritura de caché; el contexto medio por llamada fue de unos 525.000 tokens.

## Reglas

1. Un chat por paso del plan (plan, implementación y pull request). El estado vive en el repositorio (estado del proyecto, planes, decisiones), no en el chat.
2. Con más de ~250.000 tokens de contexto, abrir un chat nuevo o compactar.
3. Antes de una pausa larga (almuerzo, noche, fin de semana) con contexto grande, cerrar el chat. Retomarlo reescribe todo el contexto en caché.
4. Opus para planificar y decidir; Sonnet para implementar pasos mecánicos (la mitad del precio por token).
5. Escribir menos: editar en lugar de reescribir archivos completos, planes y explicaciones breves, y la verificación completa al cerrar el paso.
6. Mantener liviano lo que se carga en cada llamada: CLAUDE.md solo con reglas y pendientes; las decisiones fechadas van en docs/decisiones.md.
7. Desactivar los conectores que el proyecto no usa.

## Cómo medirlo

Los registros de la sesión guardan el uso por llamada. Compara el costo por paso entre pasos hechos con y sin estas reglas.
