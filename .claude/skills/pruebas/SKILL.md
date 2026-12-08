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
- En pruebas con contexto de Spring usa @MockitoBean.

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

## Vulnerabilidades

- Críticas y altas: de inmediato, en rama aparte. Medias: dentro del sprint. Además, actualización mensual.
- Si la librería la gestiona Spring Boot, prefiere subir su parche. Si no basta, propón fijar solo esa librería y anota cuándo quitar el ajuste.
- En imágenes, actualiza la imagen base.
- Sin versión corregida: propón una excepción con motivo, mitigación, responsable y fecha. No la apliques sin aprobación.
