---
name: pruebas
description: Verifica cambios y gestiona vulnerabilidades; úsala al probar código o cuando falle un control.
---

# Pruebas

Versiones y criterios de bloqueo: ver CLAUDE.md. Usa el JUnit que gestiona Spring Boot.

## Niveles

- Unitarias: JUnit, Mockito y AssertJ; Maven Surefire; clases *Test.
- Integración: Testcontainers con PostgreSQL 16 y migraciones Flyway; clases *IT.
- Declara maven-failsafe-plugin en el pom.xml; sin él las clases *IT no se ejecutan.
- Límites: Spring Modulith.
- Trazabilidad: cada prueba de aceptación cita su requisito (RF-nn-nn) en @DisplayName o @Tag.
- Datos de prueba inventados o anonimizados, nunca archivos reales.
- Exportación según permiso, alcance y filtros, sin fórmulas ejecutables. Paginación en el servidor. Aviso y expiración de sesión.
- Permisos: cubre cada fila de .claude/skills/requisitos/matriz-permisos.md, permitido y denegado.
- Pantallas: con MockMvc, verifica vista, validaciones, permisos por rol y CSRF. Revisa a mano teclado y contraste.
- Seguridad: permisos, inicio de sesión con usuario y contraseña (o LDAP, si el proyecto lo usa), enrolamiento, códigos vencidos o reutilizados e intentos agotados.
- reCAPTCHA: simulando a Google, prueba respuesta válida (ingresa), inválida o ausente (rechaza) y servicio caído (ingresa con clave correcta y genera alerta).
- Intentos de clave: bloqueo al tercer fallo, reinicio del contador, desbloqueo y puntaje bajo de reCAPTCHA.
- Las pruebas de integración comparten un solo contexto de Spring y un solo contenedor de PostgreSQL:
  - Usa una anotación común (por ejemplo, @PruebaIntegracion) con @SpringBootTest, @AutoConfigureMockMvc y una sola configuración de prueba importada. No agregues configuración propia en cada clase.
  - Los servicios externos (correo, reCAPTCHA, API PDF, otros sistemas) se reemplazan con simulaciones @Primary declaradas en esa configuración común, que cada prueba puede ajustar (por ejemplo, hacer fallar el envío de correo).
  - Usa @MockitoBean solo cuando una prueba necesite un comportamiento que la simulación común no ofrece. Cada combinación distinta de @MockitoBean levanta otro contexto y vuelve lenta la suite.
- La base de las pruebas de integración es compartida y no se limpia entre clases:
  - Cada prueba crea sus propios datos, con valores que no choquen con otras pruebas ni con la semilla (por ejemplo, un contador o códigos con letras donde la semilla usa números).
  - Las verificaciones sobre listas filtran por los datos de la prueba; no suponen que la tabla está vacía ni cuentan el total.

## Errores frecuentes

Cada uno hace que una prueba pase sin probar lo que dice, o que una pantalla muestre datos equivocados:

- MockMvc: `.param(nombre, valor)` agrega un valor; no reemplaza el que ya estaba. Si el controlador recibe `@RequestParam Map<String, String>`, toma el primero. Para probar un valor inválido, arma la solicitud con ese valor desde el principio; no lo agregues a una solicitud que ya trae uno válido.
- Thymeleaf: `${mapa[variable]}` busca la clave literal «variable». Para usar el valor de una variable como clave, escribe `${mapa.get(variable)}`.
- Thymeleaf: los records, clases y métodos que usa una plantilla deben ser públicos, aunque estén en un paquete interno.
- Comprueba que la pantalla muestre lo guardado: después de guardar, abre la ficha y verifica que los valores aparezcan seleccionados o marcados, no solo que la respuesta sea una redirección.

## Cobertura

- jacoco-maven-plugin con versión fijada, para pruebas unitarias y de integración.
- Genera el reporte XML y comprueba que Sonar lo lea (sonar.coverage.jacoco.xmlReportPaths).
- Mínimo de 80 % sobre todo el proyecto. El Quality Gate por defecto de Sonar mira el código nuevo: usa uno propio con la condición de cobertura sobre el código total (Overall Code).

## Controles que deben bloquear

- Sonar: sonar.qualitygate.wait=true, para que Jenkins espere el resultado y falle.
- Dependency-Check: failBuildOnCVSS=7. Configura la clave de la API de NVD desde las credenciales de Jenkins.
- Trivy: trivy image --severity HIGH,CRITICAL --exit-code 1
- Trivy en una versión verificada y fijada por digest o suma de comprobación. Nunca 0.69.4, 0.69.5 ni 0.69.6, afectadas por un ataque en 2026. Si se ejecutaron, avisa para rotar los secretos.

## Verificación

1. mvn clean verify.
2. Confirma que se ejecutó la cantidad esperada de pruebas, incluidas las *IT.
3. Comprueba el cambio con la aplicación en ejecución (/verify y /run).
4. No desactives pruebas ni controles para que pase.

- Si fallan muchas pruebas a la vez o mvn clean no puede borrar archivos, revisa el entorno: ver entorno-local.md, en esta carpeta.

## Vulnerabilidades

- Críticas y altas: de inmediato, en rama aparte. Medias: dentro del sprint. Además, actualización mensual.
- Si la librería la gestiona Spring Boot, prefiere subir su parche. Si no basta, propón fijar solo esa librería y anota cuándo quitar el ajuste.
- En imágenes, actualiza la imagen base.
- Sin versión corregida: propón una excepción con motivo, mitigación, responsable y fecha. No la apliques sin aprobación.
