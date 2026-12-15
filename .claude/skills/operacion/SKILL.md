---
name: operacion
description: Prepara soporte, atención de incidentes y capacitación; úsala antes de entregar un sistema y cuando ocurra un incidente.
---

# Operación

Lee CLAUDE.md. No inventes responsables, plazos ni contactos: pregunta.

## Soporte

- Define canal de contacto, horario, responsable de cada nivel y a quién escalar.
- Entrega una guía de problemas frecuentes y los tableros y alertas a revisar.
- Pide al usuario el código de seguimiento que muestra la página de error; con él se encuentra en Loki el registro del error y la solicitud completa.

## Incidentes

| Severidad | Ejemplo | Plazo de respuesta |
|---|---|---|
| Crítica | Sistema caído o datos expuestos | <por definir> |
| Alta | Función principal sin alternativa | <por definir> |
| Media o baja | Falla con alternativa o detalle visual | <por definir> |

1. Registra qué pasó, desde cuándo y a quién afecta.
2. Contiene el daño; una reversa la decide el responsable definido en CLAUDE.md.
3. Si hay secretos o datos personales expuestos, avisa de inmediato a seguridad y al área legal.
4. Cierra con causa, corrección, prueba que lo cubre y acción preventiva, sin buscar culpables.

## Capacitación

- Guía breve por rol, según la matriz de permisos.
- Sesión práctica en ambiente de pruebas, con datos anonimizados, antes de producción.
- Registra asistentes y dudas, y actualiza la guía.
