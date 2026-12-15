# Documentación técnica generada

La documentación escrita a mano (requisitos, DRS, diseño, planes y decisiones) explica el porqué. La generada desde el código muestra cómo está construido el sistema hoy, y no se desactualiza.

## Qué se genera

- Arquitectura: Spring Modulith Documenter, en la misma prueba que verifica los módulos (ApplicationModules.verify()). Genera el diagrama de módulos y sus dependencias, y una ficha por módulo con su API pública, eventos y beans.
- Base de datos: SchemaSpy, sobre una base creada solo con las migraciones Flyway (por ejemplo, con Testcontainers). Genera tablas, columnas, claves, índices y diagramas. Sirve para comparar con el diccionario de datos del diseño.
- Código: Javadoc de las interfaces públicas de cada módulo.
- Calidad: los reportes de JaCoCo y de los escaneos que ya produce el pipeline.
- API: OpenAPI, solo si el sistema expone una API.

## Cómo se guarda y se publica

- Lo generado no se sube al repositorio: queda en target/ y lo produce el pipeline en cada versión (ver «Versiones» en la skill desplegar), así coincide con la etiqueta.
- Dónde se publica depende del repositorio:
  - Proyecto del Ministerio: solo en un sitio interno (por ejemplo, un servidor web interno que actualiza Jenkins). Nunca en GitHub Pages ni en otro sitio público, aunque el repositorio sea público.
  - Repositorio genérico sin datos ni reglas del Ministerio (por ejemplo, el arquetipo): puede publicarse en GitHub Pages u otro sitio público.
- GitHub ya muestra los .md del repositorio y sus diagramas Mermaid; no hace falta duplicarlos en otro sitio.

## Revisión

- Si el diagrama de módulos generado muestra una dependencia que el diseño no tiene, se corrige el código o se actualiza el diseño, con su decisión.
- Si SchemaSpy muestra una diferencia con el diccionario de datos, prevalece la migración aplicada y se corrige el diseño.
