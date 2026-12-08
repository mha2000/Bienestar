# Matriz de permisos

Plantilla reutilizable. Reemplaza lo que está entre < > y borra los ejemplos.
Estado: <Borrador | Aprobada> · Versión: <n> · Fecha: <dd-mm-aaaa> · Aprueba: <responsable>

## Reglas

- Lo que no está permitido aquí, está denegado.
- El permiso se valida en el servidor; ocultar un botón no basta.
- Si un usuario tiene varios roles, suma los permisos, cada uno solo dentro de su alcance.
- Nada se borra físicamente: se anula con motivo.
- No inventes permisos. Lo que falte queda como pendiente.

## 1. Roles

| Código | Rol | Qué hace | Quién lo asigna |
|---|---|---|---|
| ADM | <Administrador> | <descripción> | <responsable> |

## 2. Alcances

| Código | Alcance | Qué registros incluye |
|---|---|---|
| T | Total | Todos |
| O | Organización | Los de su institución o división |
| U | Unidad | Los de su unidad |
| A | Asignados | Los que tiene asignados |
| P | Propio | Solo los suyos |

## 3. Acciones

| Código | Acción |
|---|---|
| V | Ver |
| C | Crear |
| M | Modificar |
| N | Anular o desactivar |
| E | Exportar |
| X | Ejecutar un proceso (carga, cierre, aprobación) |

## 4. Matriz

Cada celda: acciones y alcance, separados por «:». Sin acceso: «—». Ejemplo: VCM:U

| ID | Módulo o recurso | <ADM> | <ROL2> | <ROL3> |
|---|---|---|---|---|
| P-01 | <Usuarios> (ejemplo) | VCMN:T | — | — |
| P-02 | <Registros> (ejemplo) | VCMNE:T | VCME:U | VM:A |

## 5. Condiciones especiales

Reglas que limitan lo anterior según estado, fecha o campo.

| ID | Permiso | Condición |
|---|---|---|
| C-01 | P-02 | <ejemplo: un período cerrado queda en solo lectura para todos> |

## 6. Pantallas por rol

| Pantalla | Roles que entran | Permisos |
|---|---|---|
| <pantalla> | <roles> | <P-nn> |

## 7. Pruebas

Por cada permiso: una prueba que permite y otra que deniega, incluido un registro fuera del alcance. Cita el ID (P-nn o C-nn) en la prueba.

## 8. Pendientes

- <dudas por resolver>
