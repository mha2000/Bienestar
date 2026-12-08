# Plan de migración · <nombre del sistema>

Úsalo cuando el sistema reemplaza planillas u otro sistema. Aprueba: <responsable>.

## 1. Origen
Archivos o sistemas, volumen, dueño y datos personales.

## 2. Correspondencia

| Origen (hoja y columna) | Destino (entidad y campo) | Transformación | Si falla |
|---|---|---|---|
| <columna> | <campo> | <regla> | <rechazar o corregir> |

## 3. Ensayos
Carga repetible, sin duplicados, probada con datos anonimizados. Reporte de rechazados con motivo.

## 4. Conciliación
Totales y muestras comparados entre origen y destino; quién los aprueba.

## 5. Paso a producción
Fecha de congelamiento del origen, carga final, verificación y comunicación a usuarios.

## 6. Reversa
Condición para volver al origen, quién decide y qué pasa con lo ingresado en el sistema nuevo.

## 7. Cierre
El origen queda en solo lectura; indicar cuánto se conserva.
