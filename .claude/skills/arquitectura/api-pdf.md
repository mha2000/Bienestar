# API PDF del Mineduc

Servicio del Ministerio para generar PDF a partir de plantillas HTML. Todo PDF que emita un sistema (comprobantes, certificados, liquidaciones, resoluciones) se genera con esta API, salvo que CLAUDE.md del proyecto registre otra decisión.

Fuente: documentación Swagger 2.0 de «api-pdf API», versión 1.0.0, revisada el 14-12-2026.

- Interfaz: https://webdockerdesa.mineduc.cl/api-pdf/swagger-ui.html
- Definición: https://webdockerdesa.mineduc.cl/api-pdf/v2/api-docs?group=api-pdf

## Ambientes

| Ambiente | URL base | Acceso |
|---|---|---|
| Desarrollo local | https://webdockerdesa.mineduc.cl/api-pdf | Desde el PC de desarrollo |
| QA | https://webdockerdesa.mineduc.cl/api-pdf | La misma de desarrollo |
| Producción | Pendiente | Tiene su propia URL; la entrega el responsable del proyecto |

La URL se configura por ambiente (archivo `.env` en desarrollo, configuración del despliegue en los demás), nunca fija en el código.

## Flujo

1. Se registra la plantilla HTML del documento con `POST /pdf`, una vez por cambio de la plantilla.
2. Cada vez que se emite un documento, se llama a `POST /pdf/obtener-pdf` (devuelve el PDF) o a `POST /pdf/generar` (devuelve un JSON), con el sistema, el nombre y la versión de la plantilla y los datos del documento.

## Operaciones

### POST /pdf · Guardar una plantilla

`multipart/form-data`. Todos los campos son obligatorios.

| Campo | Tipo | Contenido |
|---|---|---|
| sistema | texto | Sistema dueño de la plantilla |
| nombre | texto | Nombre de la plantilla |
| descripcion | texto | Qué documento genera |
| descripcionCambio | texto | Qué cambió en esta versión |
| plantillaHtml | archivo | La plantilla HTML |

Responde 200 con un JSON; la documentación no describe su contenido.

### POST /pdf/generar · Generar un PDF (respuesta JSON)

Cuerpo JSON `PDFRequest`:

| Campo | Tipo | Contenido |
|---|---|---|
| sistema | texto | Sistema dueño de la plantilla |
| nombre | texto | Nombre de la plantilla |
| version | entero | Versión de la plantilla |
| parametros | objeto | Datos para formar el PDF |

Responde 200 con `PDFResponse`: `id` (texto) y `pdf` (texto).

### POST /pdf/obtener-pdf · Obtener el PDF

Mismo cuerpo `PDFRequest`. Responde 200 con `application/pdf`.

Ejemplo de cuerpo, con datos inventados:

```json
{
  "sistema": "nombre-del-sistema",
  "nombre": "comprobante",
  "version": 1,
  "parametros": {
    "folio": "2026-000123",
    "fecha": "14-12-2026",
    "total": 150000
  }
}
```

## Cómo integrarla

- Un cliente en la capa de integraciones del módulo que emite el documento, detrás de una interfaz propia, para poder probar sin la API.
- `RestClient` con tiempos de espera de conexión y de lectura configurados.
- Plantillas HTML versionadas en el repositorio del sistema, junto al código que las usa; registrar una plantilla nueva es parte del despliegue del cambio.
- Pruebas con `MockRestServiceServer`: ninguna prueba llama a la API real.
- Los `parametros` salen del sistema: envía solo los datos que el documento muestra y no los registres en los logs.
- Si la API no responde o devuelve un error, informa al usuario que no fue posible generar el documento y registra el error; no generes el PDF con otra herramienta sin aprobación.
- Si el PDF emitido debe conservarse, guárdalo como documento del sistema con su huella, en lugar de volver a generarlo.

## Pendientes (no suponer respuestas)

- URL de producción.
- Autenticación: la documentación no declara ninguna.
- Sintaxis de las plantillas: motor, cómo se usan los `parametros` y cómo se incluyen imágenes, estilos y fuentes.
- Cómo se asigna y se consulta la versión de una plantilla, y qué devuelve `POST /pdf`.
- Formato del campo `pdf` de `/pdf/generar` (por ejemplo, Base64) y para qué sirve el `id`.
- Límites de tamaño, tiempos de respuesta y disponibilidad.
- Quién registra las plantillas en cada ambiente.
