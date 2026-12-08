---
name: ux-ui
description: Diseña y revisa las pantallas Thymeleaf; úsala antes de crear o modificar una vista.
---

# UX/UI

Las pantallas se hacen con Thymeleaf y Bootstrap. Parte de .claude/skills/requisitos/requisitos-proyecto.md y de los pendientes de CLAUDE.md.

## Referencia gráfica

- Usa la referencia o manual de marca indicado en CLAUDE.md: colores, tipografía, encabezado, pie y componentes.
- Revísalo antes de bocetar. Si no está definido o no puedes abrirlo, pregunta; no inventes el estilo.
- Si la referencia y Bootstrap se contradicen, avisa y pregunta.

## Ingreso

- reCAPTCHA v3 (por puntaje). NUNCA desafíos de identificar imágenes: ni v2, ni como respaldo, ni claves con desafíos por política.
- Ante un ingreso fallido muestra «No fue posible ingresar», sin revelar si el usuario existe.

## Antes de programar

- Define el flujo por rol: qué ve, qué hace y qué pasa si falla, según .claude/skills/requisitos/matriz-permisos.md.
- Presenta un boceto de cada pantalla y espera aprobación.
- No inventes campos, acciones ni reglas.

## Supuestos provisionales

Sin confirmar. Revísalos con el usuario antes de dar por aprobado un diseño.

- Uso principal en computador, adaptable a tablet y celular.
- Recarga normal de página, sin HTMX.

## Diseño

- Usa los componentes y la grilla de Bootstrap; ajustes de estilo en una sola hoja común.
- Plantilla común y fragmentos reutilizables para menú, tablas, formularios y mensajes.
- Mismos nombres, botones y ubicación en todas las pantallas.
- Validación junto a cada campo, conservando lo ya escrito.
- Estados claros: éxito, error, sin datos y procesando.
- Confirmación antes de anular, cargar datos o ejecutar procesos irreversibles, indicando el efecto.
- Listas con paginación, filtros y orden.

## Accesibilidad

- Objetivo propuesto: WCAG 2.2 AA (pendiente de confirmar).
- Etiquetas en los campos, uso con teclado, contraste suficiente y no depender solo del color.

## Thymeleaf y seguridad

- Dependencia: spring-boot-starter-thymeleaf.
- Plantillas ordenadas por módulo, sin lógica de negocio.
- Usa th:text. No uses th:utext con datos del usuario.
- Mantén la protección CSRF; envía los formularios con th:action y método POST.
- Redirige después de cada POST exitoso, para no repetir el envío.
- Ocultar un botón no es un permiso: valida el rol y su alcance en el servidor.
- Valida en el servidor, aunque también se valide en el navegador.

## Google Analytics

- Usa GA4, cargado desde un fragmento común de Thymeleaf.
- Mide pantallas visitadas, uso de las funciones principales, errores y dispositivos; nada más sin aprobación.
- No lo actives en producción sin la revisión legal pendiente en CLAUDE.md.
- NUNCA envíes datos personales (nombre, RUT, correo, usuario) en eventos, direcciones ni títulos de página.
- Tampoco envíes datos del negocio ni lo que el usuario escribe en formularios o búsquedas.
- ID de medición configurable por ambiente; activo solo en producción.
- La aplicación debe funcionar igual si el navegador lo bloquea.

## Antes de liberar

- Prueba cada flujo con usuarios reales de cada rol y registra los hallazgos.
