---
name: ux-ui
description: Diseña y revisa las pantallas Thymeleaf; úsala antes de crear o modificar una vista.
---

# UX/UI

Las pantallas se hacen con Thymeleaf y Bootstrap. Parte de .claude/skills/requisitos/requisitos-proyecto.md y de los pendientes de CLAUDE.md.

## Referencia gráfica

- Sigue la referencia del Mineduc, https://staticv3.mineduc.cl/, en colores, tipografía, encabezado, pie y componentes.
- Revísala antes de bocetar. Si no puedes abrirla, usa el navegador del usuario (Claude in Chrome) o pide capturas; no inventes el estilo.

Revisado el 08-12-2026 (versión 3.2.0 del sitio):

- Bootstrap 5.3.0, Bootstrap Icons, jQuery 3.5.1 y una hoja propia (css/main.css).
- Tipografía Museo Sans. Azules principales: #0058a4 y #0f69c4.
- Encabezado con logo del Ministerio, ruta «Estás en » Inicio » …» y pie institucional.
- Alertas: éxito, información, advertencia y error, con ícono y botón de cierre.
- Botones azules con ícono; modales para acciones puntuales.
- Tablas con DataTables (buscar, mostrar N registros, exportar) o con paginación de Spring.

Ejemplo a consultar según la pantalla (agrega el nombre a la dirección base):

- Formularios: formulario-horizontal.html, formulario-grid.html, formulario-panel-grid.html.
- Listas: tablas.html, tablas-datatables.html.
- Navegación: ficha.html, menu-lateral.html, encabezados.html.
- Mensajes y acciones: alertas.html, modal.html, toast.html, botones.html.
- Ingreso: login.html.
- Si la referencia y Bootstrap se contradicen, avisa y pregunta.

## Ingreso

- reCAPTCHA v3 (por puntaje). NUNCA desafíos de identificar imágenes: ni v2, ni como respaldo, ni claves con desafíos por política.
- Ante un ingreso fallido muestra «No fue posible ingresar», sin revelar si el usuario existe.

## Antes de programar

- Arma el mapa de pantallas por rol y regístralo en la sección «Pantallas por rol» de .claude/skills/requisitos/matriz-permisos.md.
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
- Listas con paginación, filtros y orden resueltos en el servidor.
- Un registro que no existe muestra «La página solicitada no existe» (404) en todas las pantallas, con un manejador común; nunca un error general ni el detalle técnico.
- Quien puede ver pero no modificar ve la ficha con los campos deshabilitados y un aviso («Puede ver este registro, pero no modificarlo»), sin el botón Guardar.
- Lo que se agrega con JavaScript también funciona sin él. Por ejemplo, una tabla editable trae filas en blanco, y una fila se quita vaciándola.

## Tablas paramétricas

- Usa una pantalla genérica para todas las tablas paramétricas simples: lista de tablas agrupadas, grilla con búsqueda, filtros, estado (activos o inactivos) y exportación, y una ficha armada con la descripción de cada tabla. No hagas una pantalla por tabla.
- Desactivar y reactivar en lugar de eliminar, con confirmación que indique el efecto.
- Las listas de selección ofrecen solo valores activos; si un registro ya tiene un valor inactivo, se muestra con la marca «(inactivo)».
- Criterio de los datos (fuente, semilla y vigencias): ver .claude/skills/arquitectura/datos-de-referencia.md.

## Exportación

- Se genera en el servidor y solo con el permiso E de la matriz.
- Respeta el alcance del usuario y los filtros aplicados.
- Neutraliza los valores que Excel pueda ejecutar como fórmula.
- Cada exportación queda auditada: quién, qué lista, filtros, formato y cantidad de filas.
- CSV con BOM y punto y coma, para que Excel en español lo abra bien; Excel (.xlsx) con encabezados en la primera fila.

## Sesión

- Expira tras 30 minutos sin actividad.
- Avisa 2 minutos antes y permite continuar, sin perder lo escrito.

## Errores

- Una página de error común, con el estilo del sistema y un mensaje por estado, sin traza, nombres de clase, SQL ni mensaje técnico:
  - 400: «La solicitud no es válida».
  - 403: «No tiene permiso para realizar esta operación».
  - 404 (dirección o registro que no existe) y 405: «La página solicitada no existe».
  - 413 (archivo demasiado grande): «El archivo supera el máximo de <n> MB», en la misma pantalla cuando sea posible.
  - 500: «No fue posible completar la operación. Intente nuevamente», con un código de seguimiento.
  - 503 (base de datos u otro servicio caído): «El servicio no está disponible; intente en unos minutos», con un código de seguimiento.
- Código de seguimiento: cada solicitud tiene un identificador que va en todos sus registros de log. La página de 500 y 503 lo muestra para que el usuario lo entregue a soporte.
- Cada error se registra una vez: ERROR para 500 y 503, con el código y la excepción; WARN para 403 y 413; los 404 comunes no se registran como error.
- Prueba la página de cada estado: mensaje, estado HTTP, ausencia de detalle técnico y código de seguimiento en la página y en el log.
- 502, 503 y 504 que produce el ingress cuando no hay pods disponibles no llegan a la aplicación: ver «Página de error del ingress» en la skill desplegar.

## Librerías gráficas

- Bootstrap, jQuery y demás librerías se incluyen con Maven (WebJars), no por CDN, para versionarlas y escanearlas.
- Bootstrap 5 no necesita jQuery: úsalo solo si otra librería lo exige.
- Comprueba que Dependency-Check las detecta.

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
