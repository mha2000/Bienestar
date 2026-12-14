# Plan del paso E1-P4 · Usuarios, perfiles y permisos

Estado: **aprobado por Mauricio el 14-12-2026, con D-P4-1 a D-P4-6** · Fecha: 14-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance (14-12-2026): P4.1 a P4.6 hechos y verificados con `mvn clean verify` (62 pruebas unitarias y 69 de integración en verde, regla de cobertura cumplida). Falta la prueba manual de la sección 1.

Ajustes al implementar:

- El RUT de la persona del usuario se guarda en `acceso.usuario.run`: la lista filtra por RUT sin consultar las tablas de persona (A-5). Por eso `run` ya no queda vacío hasta LDAP.
- El nombre de usuario no se cambia después de crearlo.
- Se agregó «Reactivar» para un usuario desactivado.
- El correo institucional es obligatorio para crear un usuario, porque ahí llega la contraseña temporal.
- Si no se define MAIL_REMITENTE, el remitente es bienestar@localhost.
- Finanzas queda con solo V en AFI en la semilla; el cambio de la cuenta de transferencia (C-07) se habilita en el módulo de afiliados.
- Exportación: CSV con BOM y punto y coma, y Excel con Apache POI 6.0.1.

Parte de docs/plan-E1.md (paso P4), de D-P3-1 (persona en P4), de la sección 4 del DRS y de la matriz de permisos 0.3.

## 1. Objetivo y comprobación

Que el Administrador registre usuarios a partir de la persona (por RUT), les asigne perfiles, apruebe su ingreso, los desbloquee y les entregue una contraseña temporal. Que administre los perfiles y sus permisos por módulo. Y que cada usuario vea y use solo lo que su perfil permite.

Se comprueba así:

- `mvn clean verify` en verde, con las pruebas de la sección 7 y cobertura de 80 % o más.
- Prueba manual: el primer Administrador crea un usuario Beneficios, aprueba su ingreso y le entrega la contraseña temporal. Ese usuario ingresa, cambia la contraseña y no ve Usuarios ni Perfiles. Una persona de la Jefatura de Bienestar ve la lista de usuarios, pero no puede modificarla.

## 2. Requisitos que cubre

| Requisito | Qué cubre P4 |
|---|---|
| RF-ACC-003 | Crear, modificar, desactivar, listar y exportar usuarios; persona identificada por RUT; login único; perfiles; contraseña temporal; aprobación del ingreso |
| RF-ACC-004 | Crear perfiles y asignar permisos por módulo; nombre único; no quitar el último Administrador |
| RF-ACC-001 | Completa la aceptación pendiente de P3: el usuario ve solo los módulos de su perfil |
| RN-001 | Solo ingresa quien fue aprobado por Bienestar |
| RN-039 | Desbloqueo anticipado por el Administrador |
| RN-047 | Recuperación con una nueva contraseña temporal |
| RN-032 | Eliminar un usuario equivale a desactivarlo |
| RF-ACC-005 | Auditoría de usuarios, perfiles y permisos, con valores anterior y nuevo |
| RNF-017 | RUT con dígito verificador |
| Matriz 0.3 | Perfiles del 14-12-2026, permisos P-01 a P-15 por defecto, condiciones C-04 y C-09 |

## 3. Módulos y límites

| Módulo | Cambio en P4 | Depende de |
|---|---|---|
| persona | Nuevo: persona mínima (tabla persona.persona) y validación de RUT. Interfaz pública `Personas` (buscar por RUT, registrar, actualizar) | auditoria |
| acceso | Usuarios, perfiles, permisos, autorización y menú | persona, auditoria |
| web | El menú lateral se arma con lo que el usuario puede ver | ninguno (recibe el menú ya filtrado) |

- `persona.direccion` y `persona.contacto` no se crean en P4: necesitan `catalogo.comuna` (P6) y los usa afiliados.
- `acceso.usuario.persona_id` pasa a tener clave foránea hacia `persona.persona`.

## 4. Pantallas

Referencia revisada el 14-12-2026 en staticv3: tablas con filas alternadas y orden por columna (tablas.html); menú lateral con grupos y títulos (menu-lateral.html); formularios con «Cerrar» (secundario) y «Guardar» (principal) (formulario-horizontal.html).

| Pantalla | Roles (matriz 0.3) | Permiso |
|---|---|---|
| Menú lateral (todas las pantallas con sesión) | Todos los internos | Lo que cada uno ve |
| PT-03 Usuarios: lista y ficha | ADM (todo); JBI (solo ver) | P-01 |
| PT-04 Perfiles: lista y matriz de permisos | ADM (todo); JBI (solo ver) | P-01 |
| Página «No tiene permiso» (403) | Todos | - |

### Menú lateral

```
+----------------------+---------------------------------------------+
| Inicio               | Estás en » Inicio » Usuarios                |
| ADMINISTRACIÓN       |                                             |
|   Usuarios           |   (contenido de la pantalla)                |
|   Perfiles           |                                             |
+----------------------+---------------------------------------------+
```

Solo aparecen los grupos y las pantallas ya construidos sobre los que el usuario tiene permiso de ver (V). Los demás módulos se agregan al menú a medida que se construyen.

### PT-03 Usuarios · Lista

```
Usuarios                                          [ + Nuevo usuario ] [ Exportar ▾ ]
+--------------------------------------------------------------------------------+
| RUT [__________]  Nombre o usuario [__________]  Perfil [Todos ▾]               |
| Estado [Todos ▾]  (Activo, Por aprobar, Bloqueado, Inactivo)     [ Buscar ]     |
+--------------------------------------------------------------------------------+
| RUT ↕        | Nombre ↕               | Usuario ↕   | Perfiles        | Estado   |
| 12.345.678-5 | Persona Inventada Uno  | pinventada  | Beneficios      | Activo   |
| 9.876.543-3  | Persona Inventada Dos  | pdos        | Finanzas        | Bloqueado|
+--------------------------------------------------------------------------------+
| Mostrando 1 a 20 de 37          « 1 2 »                                         |
```

- Filtros, orden y paginación de 20 en 20 en el servidor (skill ux-ui).
- «Nuevo usuario» solo para quien tiene C en P-01 (ADM); «Exportar» solo para quien tiene E en P-01 (JBI, D-P4-5).

### PT-03 Usuarios · Ficha

```
Usuario: Persona Inventada Uno                         Estado: [Por aprobar]
+-- Persona -------------------------------------------------------------------+
| RUT [12.345.678-5]  (al salir del campo valida el dígito y busca a la persona)|
| Nombres [__________]  Apellido paterno [________]  Apellido materno [________]|
| Correo institucional [______________________]                                 |
+-- Acceso ---------------------------------------------------------------------+
| Usuario [pinventada]   Cargo [______________]                                  |
| Perfiles  [x] Beneficios  [ ] Jefatura de Bienestar  [ ] Finanzas  ...         |
| Región    (ver D-P4-3)                                                         |
+--------------------------------------------------------------------------------+
| Acciones: [Aprobar ingreso] [Desbloquear] [Nueva contraseña temporal] [Desactivar]
|                                               [ Cerrar ]  [ Guardar ]           |
```

- Si el RUT ya es de una persona, se cargan sus datos; si no, se registra con los datos de la ficha.
- Cada acción pide confirmación con su efecto, por ejemplo: «El usuario deberá cambiar la contraseña temporal en su próximo ingreso».
- La contraseña temporal se envía por correo al correo institucional (D-P4-4), que pasa a ser obligatorio para crear un usuario. Si el correo no se puede enviar, la operación no se guarda y se muestra «No fue posible enviar el correo; intente nuevamente» [SUGERIDO].

Mensajes [SUGERIDO]:
- Errores de validación:
  - «El RUT no es válido».
  - «El nombre de usuario ya existe».
  - «El usuario ya está registrado» (DRS).
  - «Debe asignar al menos un perfil».
- Confirmaciones de acción:
  - «Usuario creado».
  - «Ingreso aprobado».
  - «Usuario desbloqueado».
  - «Usuario desactivado».

### PT-04 Perfiles · Matriz de permisos

```
Perfil: [Beneficios______]  Descripción [__________________________________]
+--------------------------------------------------------------------------+
| Módulo                       | Ver | Crear | Modificar | Anular | Aprobar | Exportar | Alcance |
| ACC Accesos y perfiles       | [ ] | [ ]   | [ ]       | [ ]    | [ ]     | [ ]      | [Total▾]|
| AFI Afiliados                | [x] | [x]   | [x]       | [ ]    | [ ]     | [ ]      | [Total▾]|
| ... (15 módulos)                                                                            |
+--------------------------------------------------------------------------+
|                                                   [ Cerrar ]  [ Guardar ] |
```

- Las columnas Aprobar, Exportar y Alcance dependen de D-P4-1.
- No se puede quitar el perfil Administrador al último Administrador activo, ni quitarle a ese perfil el permiso de modificar ACC: «Debe existir al menos un usuario Administrador activo» (DRS, C-04).

## 5. Base de datos (Flyway)

| Migración | Contenido |
|---|---|
| `V5__persona.sql` | Esquema `persona`; tabla `persona.persona` según la sección 10.4 del DRS (rut UK, nombres, apellidos, nombre_origen, fecha_nacimiento, sexo con CHECK F o M, correos), columnas de convención, índice por apellidos y nombres; FK `acceso.usuario.persona_id → persona.persona` |
| `V6__permisos.sql` | `acceso.modulo` con la semilla de los 15 módulos de la matriz; `acceso.perfil_permiso` (crear, consultar, modificar, eliminar y, según D-P4-1, aprobar, exportar y alcance); perfiles renombrados (Supervisor → Jefatura de Bienestar, Contador → Finanzas), nuevos (Beneficios, Jefe de Finanzas) y permisos por defecto de la matriz 0.3 |

- Se renombra en lugar de borrar: los usuarios que ya tienen esos perfiles los conservan.
- Coordinación regional no se siembra en P4: su alcance es por región, que llega con el catálogo en P6 [SUGERIDO].

## 6. Diseño

- **Permisos en la sesión:** al ingresar, los permisos de los perfiles del usuario se cargan como autorizaciones (`P-ACC-V`, `P-ACC-C`, etc.). Cada pantalla y acción se valida en el servidor; lo que no está permitido, se deniega (matriz, regla 1).
- **Cambios de permisos:** rigen desde el próximo ingreso del usuario [SUGERIDO]. Desactivar un usuario cierra de inmediato sus sesiones abiertas [SUGERIDO], usando el índice por usuario de Spring Session JDBC.
- **Estados del usuario** (derivados, no una columna nueva):
  - Por aprobar: sin `aprobado_en`.
  - Activo.
  - Bloqueado: `bloqueado_hasta` en el futuro.
  - Inactivo: `activo` falso.
- **RUT:** se valida el dígito verificador (módulo 11) y se guarda normalizado: sin puntos, con guion y K mayúscula. Se muestra con puntos.
- **Exportación (RN-030):** CSV y Excel de la lista filtrada, generados en el servidor, con los valores que Excel podría ejecutar como fórmula neutralizados (skill ux-ui). Excel con Apache POI, con versión fijada porque Spring Boot no la gestiona. Exportan las jefaturas (D-P4-5).
- **Auditoría:** crear, modificar, aprobar, desbloquear, nueva temporal y desactivar usuarios, y crear o modificar perfiles y permisos, con valores anterior y nuevo, sin claves ni hashes.

## 7. Pruebas

| Clase | Tipo | Qué prueba |
|---|---|---|
| `RutTest` | Unitaria | Dígito verificador, K, formatos con y sin puntos, normalización |
| `PersonasIT` | Integración | Registrar, buscar por RUT, RUT repetido, auditoría |
| `PermisosMatrizIT` | Integración | La semilla coincide con la matriz 0.3; cada permiso de P-01 permitido y denegado (ADM, JBI, BNF, FIN, JFI) |
| `UsuariosIT` | Integración, MockMvc, correo simulado | RF-ACC-003: crear con persona nueva y existente, correo enviado al correo institucional y fallo de envío, login repetido, sin perfiles, aprobar, desbloquear (RN-039), nueva temporal (RN-047), desactivar y cierre de sesiones, lista con filtros y paginación, exportación sin fórmulas |
| `PerfilesIT` | Integración, MockMvc | RF-ACC-004: crear, nombre repetido, marcar permisos, último Administrador (C-04), Finanzas sin anular (C-09), auditoría |
| `MenuIT` | Integración, MockMvc | RF-ACC-001: cada perfil ve solo sus pantallas; 403 al entrar directo sin permiso |
| `ModulosTest` | Unitaria | acceso depende de persona y auditoria; persona solo de auditoria |

Datos inventados, con RUT válidos generados en la prueba.

## 8. Seguridad y datos personales

- persona.persona tiene datos personales: solo ACC y, más adelante, AFI la consultan según la matriz.
- Los logs no llevan RUT, nombres ni correos.
- La contraseña temporal no se guarda en texto, no se audita y no aparece en los logs; solo va en el correo al usuario.
- La exportación de usuarios queda auditada (quién, cuándo y filtros).

## 9. Impacto en pipeline, operación y logs

- Dependencias nuevas: spring-boot-starter-mail (D-P4-4) y Apache POI (D-P4-5), que Dependency-Check debe analizar.
- Correo (INT-03): el pod necesita salida al servidor SMTP de cada ambiente.
- Sin cambios de infraestructura.

## 10. Rama y pull request

Rama `feature/E1-P4-usuarios-perfiles` desde `main`; un pull request que cita RF-ACC-003 y RF-ACC-004.

## 11. Reversa

Revertir el pull request. Los perfiles renombrados vuelven a sus nombres con una migración inversa solo si hiciera falta; en desarrollo, recrear la base.

## 12. Pasos

| Paso | Contenido |
|---|---|
| P4.1 | persona: V5, `Rut`, interfaz `Personas`, pruebas |
| P4.2 | Permisos: V6 (módulos, permisos, perfiles del 14-12 y semilla), carga de permisos al ingresar, 403 |
| P4.3 | Menú lateral según permisos |
| P4.4 | PT-04 Perfiles |
| P4.5 | PT-03 Usuarios: lista, ficha, aprobar, desbloquear, temporal, desactivar |
| P4.6 | Exportación de usuarios |
| P4.7 | Documentación y prueba manual |

Cada paso termina con `mvn clean verify` y un commit.

## 13. Por confirmar con esta aprobación

| N.º | Propuesta | Origen |
|---|---|---|
| D-P4-1 | `acceso.perfil_permiso` suma Aprobar (X), Exportar (E) y Alcance (T, R, P) al CRUD del modelo; PT-04 los muestra | Elegido el 14-12-2026; cambia el modelo aprobado |
| D-P4-2 | El Administrador crea el usuario, que queda «Por aprobar»; la Jefatura de Bienestar aprueba su ingreso. JBI recibe Aprobar en P-01 (VX:T) | Elegido el 14-12-2026 |
| D-P4-3 | La región del usuario se agrega en P6, con el catálogo de regiones | Elegido el 14-12-2026 |
| D-P4-4 | El sistema genera la contraseña temporal y la envía por correo (INT-03) al correo institucional del usuario. En desarrollo se usa el correo de prueba visible desde localhost. Los datos del servidor van en `.env` (MAIL_HOST, MAIL_PORT, MAIL_USERNAME, MAIL_PASSWORD) y en Vault en los demás ambientes, nunca en el repositorio ni en el chat | Elegido el 14-12-2026. En desarrollo es un servidor local sin usuario ni clave: MAIL_HOST y MAIL_PORT en `.env` |
| D-P4-5 | Exportan las jefaturas (Jefatura de Bienestar y Jefe de Finanzas), en los módulos que pueden ver: E para JBI donde tiene V, y para JFI en P-04 y P-07. El Administrador no exporta. Formatos CSV y Excel (RN-030), Excel con Apache POI | Elegido el 14-12-2026 |
| D-P4-6 | Los [SUGERIDO] de las secciones 4 a 9 | Este plan |

## 14. Pendientes

- Qué cuenta como «interés» en RN-057 (no afecta P4).
- Permisos del portal del afiliado (fase 2).
- `acceso.usuario.run`: se usará con LDAP; en P4 no se llena.
