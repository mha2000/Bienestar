# Datos de referencia y normativa

Criterio para las tablas paramétricas que vienen de fuentes oficiales (AFP, Isapres, territorio, bancos y otras) y para las normas que definen reglas del sistema (leyes, decretos, reglamentos, dictámenes y circulares). Lo aplican las skills requisitos, arquitectura y planificar.

## Tablas paramétricas de fuente oficial

- Toma cada lista de su fuente oficial. Por ejemplo:
  - AFP e IPS: Superintendencia de Pensiones.
  - Fonasa e Isapres: Superintendencia de Salud.
  - Regiones, provincias y comunas con su código CUT: SUBDERE.
  - Bancos: CMF.
- Si no hay fuente oficial, márcala [SUGERIDO] y regístrala como pendiente en CLAUDE.md. No completes una lista de memoria.
- Siembra solo datos públicos y sin datos personales. Los datos de las personas llegan por la migración (plantilla-migracion.md), nunca como semilla.
- Siembra con una migración Flyway que cite en su comentario el organismo, el título del documento o página, la dirección y la fecha de consulta.
- No modifiques una migración ya aplicada. Un cambio posterior (una Isapre nueva, una fusión de AFP) va en una migración nueva o por pantalla, con auditoría.
- Toda tabla paramétrica tiene `activo`. Un valor se desactiva, no se borra: no se ofrece al registrar, pero se sigue viendo en los registros anteriores.
- Si el valor cambia en el tiempo (topes, tasas, porcentajes, montos):
  - La tabla lleva vigencia (`vigente_desde` y `vigente_hasta`), sin períodos superpuestos.
  - Cada valor indica el acto que lo aprueba.
  - Cada registro guarda el valor que se le aplicó; cambiar la tabla no altera lo ya calculado.
- No siembres los valores que cambian a diario o cada mes (UF, UTM, IPC, dólar). Obténlos de su fuente oficial por integración, o regístralos como parámetro con fecha, y guarda en cada cálculo el valor y la fecha usados.
- Una prueba de integración comprueba la semilla: totales, por ejemplo 16 regiones y 346 comunas, y la coherencia de los códigos.

## Normativa que afecta al sistema

- Registra cada norma en requisitos-proyecto.md, sección «Normativa», con estos datos:
  - Tipo, número y año.
  - Organismo y fecha de publicación.
  - Artículos que aplican.
  - Reglas de negocio (RN) que origina.
  - Dirección oficial (Ley Chile, Diario Oficial o el organismo) y fecha de consulta.
- Cada regla de negocio indica su origen. Si viene de una norma, cita la norma y el artículo.
- Si la norma no es clara o su aplicación es discutible, márcala [VALIDAR] y pide la revisión del área jurídica.
- Cuando una norma cambia o se publica una nueva: revisa las reglas afectadas, registra la decisión en CLAUDE.md y planifica el cambio con la skill planificar.
- Las normas con fecha de entrada en vigencia futura (por ejemplo, la Ley 21.719 desde el 15-10-2027) se diseñan desde ahora y se anotan con esa fecha.

## Respaldo de las fuentes

- Guarda una copia de cada fuente usada en docs/fuentes/, tal como se descargó: planilla, PDF o página HTML.
- Nombra el archivo con el organismo, el título y la fecha: superdesalud-registro-isapres-2026-12-15.html.
- Registra cada archivo en docs/fuentes/README.md: organismo y título, dirección, fecha de consulta, dónde se usó y huella SHA-256.
- Los archivos de docs/fuentes/ se guardan byte a byte (.gitattributes), para que la huella se pueda comprobar con sha256sum o Get-FileHash.
- La única excepción a «nunca subir planillas» es docs/fuentes/*.xls, solo para fuentes oficiales públicas registradas en el README. Cualquier otra planilla sigue bloqueada.
- Descargar una fuente requiere la aprobación del responsable del proyecto: indica el archivo, el sitio y el tamaño antes de descargarlo.

## Revisión periódica

- Las listas oficiales y la normativa cambian: una Isapre se fusiona, aparece una AFP nueva, se dicta una circular.
- El responsable y la frecuencia de revisión se definen en cada proyecto y se registran en CLAUDE.md. Mientras no se definan, son un pendiente.
