# Fuentes de datos de referencia

Copias de las fuentes oficiales públicas de donde salen las semillas de los catálogos (D-P6-2). No tienen datos personales. Se guardan tal como se descargaron, para poder demostrar qué decía cada fuente el día en que se consultó. Las páginas HTML se descargaron sin sus imágenes ni hojas de estilo; el texto con los datos está completo.

Para comprobar que un archivo no cambió: `sha256sum docs/fuentes/<archivo>` (o `Get-FileHash` en PowerShell) y comparar con la tabla.

| Archivo | Fuente | Consultada | Usada en | SHA-256 |
|---|---|---|---|---|
| `subdere-CUT_2018_v04.xls` | SUBDERE, «Códigos Únicos Territoriales - Actualizado al 2018», Decreto Exento N.º 1.115 de 2018 del Ministerio del Interior (incluye la región de Ñuble): https://www.subdere.gov.cl/documentacion/c%C3%B3digos-%C3%BAnicos-territoriales-actualizados-al-06-de-septiembre-2018 | 15-12-2026 | `V9__territorio.sql`: 16 regiones, 56 provincias y 346 comunas con su CUT | `d1b7fc3abb93cea3d115861579297d8bbdc9a7c762c958e646cd01b804df1ea0` |
| `spensiones-fiscalizacion-y-regulacion-2026-12-15.html` | Superintendencia de Pensiones, «Fiscalización y Regulación», lista de entidades fiscalizadas: https://www.spensiones.cl/portal/institucional/594/w3-propertyname-579.html | 14-12-2026 (copia guardada el 15-12-2026) | `V8__catalogo.sql`: AFP Capital, Cuprum, Habitat, Modelo, PlanVital, ProVida y Uno | `94aa79e22cea8a013f5b366d0f55b16895541d6d1cdb28d49b4a0536e59026ed` |
| `superdesalud-registro-isapres-2026-12-15.html` | Superintendencia de Salud, «Isapres» (registro de entidades reguladas): https://www.superdesalud.gob.cl/registro/isapres/ | 14-12-2026 (copia guardada el 15-12-2026) | `V8__catalogo.sql`: Isapres abiertas Banmédica, Colmena Golden Cross, Consalud, Cruz Blanca, Esencial, Nueva Masvida y Vida Tres (S-3: las cerradas Isalud, Cruz del Norte y Fundación se agregan por pantalla) | `b3d2162a9b9db3cabb6f4fa8eca07efc71aac6863e207e339f7b011394c36d0a` |
| `cmf-bancos-2026-12-18.html` | Comisión para el Mercado Financiero, «Bancos» (entidades fiscalizadas, con su código SBIF): https://www.cmfchile.cl/cmf/principal/Entidades-Fiscalizadas/Bancos-e-Instituciones-Financieras/Bancos/ | 18-12-2026 | `V19__banco.sql`: 18 bancos con su código SBIF (la página muestra 62 y 63 sin el cero inicial) | `e05ee5a145bcb0b0ddf519e9fabb953155ef8abc82d484474e4388f96d524ebc` |

Fuentes sin archivo:

- Instituciones (`V8__catalogo.sql`): las cinco de la sección 3.5 del DRS, que está en este repositorio.
- IPS (Instituto de Previsión Social): régimen previsional del Estado, sin lista que consultar.

Al agregar una fuente nueva, guarde el archivo con la fecha en el nombre y agregue su fila con la huella.
