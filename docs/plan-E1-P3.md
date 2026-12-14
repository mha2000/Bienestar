# Plan del paso E1-P3 · Ingreso y cambio de contraseña

Estado: **aprobado por Mauricio el 11-12-2026, con los bocetos de la sección 4, D-P3-1 a D-P3-4 y los [SUGERIDO] (D-P3-5)** · Fecha: 11-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance (11-12-2026): P3.1 a P3.5 hechos y verificados con `mvn clean verify` (45 pruebas unitarias y 38 de integración en verde, regla de cobertura cumplida). Falta la prueba manual de la sección 1.

Ajustes al implementar:

- Spring Security revisa cuenta bloqueada y cuenta deshabilitada antes que la contraseña. El usuario ve el mismo mensaje en todos los casos; solo cambia el motivo en la auditoría.
- Al bloquear, el contador vuelve a cero: pasado el bloqueo hay otros 3 intentos.
- Mensaje nuevo «La contraseña es demasiado larga» cuando la contraseña tiene 64 caracteres o menos pero más de 72 bytes, por ejemplo con muchas tildes. bcrypt no admite más de 72 bytes.
- Las reglas de contraseña se validan sin spring-boot-starter-validation, que no se agregó.
- La caída de Google queda en la auditoría con la acción `ALERTA_RECAPTCHA`.
- Un formulario enviado sin token CSRF ni sesión válida lleva a PT-01 con «Su sesión expiró», en vez de responder 403. La solicitud se rechaza igual.
- Las pruebas fijan sus propios valores de reCAPTCHA, para no depender del `.env` de quien desarrolla.

Parte de docs/plan-E1.md (paso P3), del diseño aprobado (.claude/skills/arquitectura/diseno-proyecto.md) y de la skill ux-ui.

## 1. Objetivo y comprobación

Que un usuario interno ingrese con usuario y contraseña propios, con reCAPTCHA v3 y bloqueo por intentos, y que quien tiene una contraseña temporal deba cambiarla antes de hacer cualquier otra cosa.

Se comprueba así:

- `mvn clean verify` en verde, con las pruebas de la sección 7 y cobertura de 80 % o más.
- Con la aplicación en ejecución y un `.env` propio: el primer Administrador ingresa con su clave temporal, la cambia, cierra sesión y vuelve a ingresar con la nueva.

## 2. Requisitos que cubre

| Requisito | Qué cubre P3 |
|---|---|
| RF-ACC-001 | Ingreso con usuario y contraseña (hash), reCAPTCHA v3, bloqueo, mensaje único de fallo, usuario activo y aprobado. **El menú según perfil queda para P4**, junto con los permisos |
| RF-ACC-006 | Cambio obligatorio de la contraseña temporal antes de cualquier otra operación |
| RN-001 | Solo ingresa un usuario activo y aprobado |
| RN-039 | Bloqueo de 15 minutos al tercer fallo; desbloqueo automático; contador reiniciado al ingresar bien. El desbloqueo por el Administrador llega con la pantalla de usuarios (P4) |
| RN-047 | Contraseña de 12 caracteres o más; temporal en el primer ingreso; sin caducidad |
| RF-ACC-005 | Auditoría de ingresos, fallos, bloqueos, cambios de contraseña y salidas, sin claves |
| RNF-004 | Autenticación, reCAPTCHA y bloqueo; sin doble factor en el MVP |
| A-4 | Sesiones en PostgreSQL con Spring Session JDBC |

Criterio de terminado: el de CLAUDE.md.

## 3. Módulos y límites

| Módulo | Cambio en P3 | Depende de |
|---|---|---|
| acceso | Nuevo: usuarios, ingreso, contraseña, sesión, reCAPTCHA y primer Administrador | auditoria (persona y catalogo, cuando existan) |
| auditoria | Sin cambios; acceso implementa `UsuarioActual` con el usuario de la sesión | - |
| web común | Nuevo paquete `cl.mineduc.bienestar.web` (no es módulo de negocio): plantilla, encabezado, pie, mensajes y aviso de sesión | - |

- **persona:** ver D-P3-1. El plan E1 decía «acceso con persona mínima», pero el ingreso no necesita persona: `acceso.usuario.persona_id` admite nulo y el primer Administrador no tiene RUT.
- `acceso.usuario.region_id` queda sin clave foránea hasta que exista `catalogo.region` (P6), que la agrega.

## 4. Pantallas

Referencia gráfica revisada el 11-12-2026 en https://staticv3.mineduc.cl/login.html: tarjeta centrada «Inicio de Sesión», encabezado con logo, ruta «Estás en » Inicio » …», botón azul con ícono y sello de reCAPTCHA. **Se dejan fuera** de esa referencia tres elementos:

- El widget de reCAPTCHA v2, porque solo se usa v3, sin desafíos.
- La casilla «No cerrar Sesión», porque la sesión expira a los 30 minutos.
- El enlace «¿Olvidó su Contraseña?», porque RN-047 dice que la recuperación es con una temporal que entrega el Administrador.

| Pantalla | Roles | Permiso |
|---|---|---|
| PT-01 Ingreso | Todos | P-01 |
| PT-17 Cambio de contraseña temporal [SUGERIDO código] | Todos, con contraseña temporal | P-01 |
| Inicio provisional (la PT-02 completa llega después) | Todos los que ingresan | - |

### PT-01 Ingreso

```
+--------------------------------------------------------------------------+
| [Logo Ministerio de Educación]                Sistema de Bienestar       |
+--------------------------------------------------------------------------+
| Estás en » Ingreso                                                       |
+--------------------------------------------------------------------------+
|                    +--------------------------------+                    |
|                    |        Inicio de Sesión        |                    |
|                    |                                |                    |
|                    | (!) No fue posible ingresar    |  <- solo si falló  |
|                    |                                |                    |
|                    | Nombre de usuario              |                    |
|                    | [____________________________] |                    |
|                    | Contraseña                     |                    |
|                    | [____________________________] |                    |
|                    |                                |                    |
|                    | [ -> Ingresar ]                |                    |
|                    |                                |                    |
|                    | Si olvidó su contraseña,       |  [SUGERIDO]        |
|                    | solicite una temporal al       |                    |
|                    | Administrador.                 |                    |
|                    +--------------------------------+          [sello  |
|                                                                reCAPTCHA]|
+--------------------------------------------------------------------------+
| Pie institucional                                                        |
+--------------------------------------------------------------------------+
```

- Mensajes (alerta de error, con ícono y cierre):
  - Fallo de cualquier tipo: «No fue posible ingresar» (CLAUDE.md).
  - Puntaje bajo: «No fue posible ingresar. Intente nuevamente en 30 segundos.» [SUGERIDO]
  - Sesión expirada (alerta de información): «Su sesión expiró. Ingrese nuevamente.» [SUGERIDO]
  - Salida (alerta de éxito): «Cerró su sesión.» [SUGERIDO]
- El usuario escrito se conserva tras un fallo; la contraseña nunca.
- Al pulsar «Ingresar», el navegador pide el token de reCAPTCHA (acción `ingreso`) y envía el formulario con POST y CSRF.

### PT-17 Cambio de contraseña temporal

```
| Estás en » Cambio de contraseña                                           |
|                    +--------------------------------+                    |
|                    |     Cambio de contraseña       |                    |
|                    | (i) Debe cambiar su contraseña |                    |
|                    |     temporal para continuar.   |                    |
|                    | Nueva contraseña               |                    |
|                    | [____________________________] |                    |
|                    | Al menos 12 caracteres.        |                    |
|                    | Repita la nueva contraseña     |                    |
|                    | [____________________________] |                    |
|                    | [ Guardar ]   [ Cerrar sesión ]|                    |
|                    +--------------------------------+                    |
```

- Validación junto a cada campo:
  - «La contraseña debe tener al menos 12 caracteres» (DRS).
  - «La contraseña admite hasta 64 caracteres» [SUGERIDO]; bcrypt solo usa los primeros 72 bytes.
  - «La nueva contraseña debe ser distinta de la temporal» (DRS, [SUGERIDO]).
  - «Las contraseñas no coinciden» [SUGERIDO].
- Al guardar: alerta de éxito «Su contraseña fue cambiada» [SUGERIDO] y paso al inicio.
- Mientras la contraseña sea temporal, cualquier otra dirección lleva a esta pantalla.

### Inicio provisional y aviso de sesión

```
| [Logo]                       Sistema de Bienestar   Nombre del usuario  [Cerrar sesión] |
| Estás en » Inicio                                                                      |
|   Bienvenido(a), Nombre del usuario.                                                   |
|   (i) Los módulos de su perfil estarán disponibles en una próxima versión.  <- hasta P4 |
```

Aviso de sesión (modal, 2 minutos antes de expirar, sin recargar la página):

```
+---------------------------------------------+
| Su sesión está por expirar                  |
| Por seguridad, la sesión se cerrará en      |
| 2 minutos por inactividad.                  |
|        [ Cerrar sesión ]  [ Continuar ]     |
+---------------------------------------------+
```

«Continuar» renueva la sesión con una llamada al servidor, sin perder lo escrito. Al expirar, se va a PT-01 con el aviso de sesión expirada.

## 5. Base de datos (Flyway)

| Migración | Contenido |
|---|---|
| `V3__acceso.sql` | Esquema `acceso`. Tabla `usuario` según la sección 10.4 del DRS (login UK, clave_hash, intentos_fallidos, bloqueado_hasta, debe_cambiar_clave, run UK, nombre, cargo, region_id, activo, aprobado_en, aprobado_por) más columnas de convención. Tablas `perfil` y `usuario_perfil`, con la semilla de perfiles confirmados: Administrador, Supervisor y Contador (sección 10.8) |
| `V4__sesion.sql` | Esquema `sesion` con las tablas de Spring Session JDBC para PostgreSQL |

- `acceso.modulo` y `acceso.perfil_permiso` se crean en P4, con la matriz de permisos.
- `usuario.creado_por` admite nulo solo para el primer Administrador, que crea el sistema [SUGERIDO].
- Primeras migraciones del esquema acceso: no hay versión anterior que respetar.

## 6. Diseño del ingreso

- **Spring Security**, con estas reglas:
  - Todo exige sesión, salvo PT-01, los recursos estáticos y la página de error.
  - Formulario propio en `/ingreso`; salida con POST en `/salir`.
  - CSRF activo y protección contra fijación de sesión.
  - Cookie de sesión HttpOnly y SameSite=Lax, y Secure fuera de desarrollo.
- **Contraseñas:** `PasswordEncoder` de Spring Security con bcrypt (cabe en `clave_hash varchar(100)`). Con un usuario inexistente se compara igual contra un hash ficticio, para no revelar por el tiempo de respuesta si el usuario existe.
- **Orden de verificación:**
  1. reCAPTCHA.
  2. Cuenta bloqueada.
  3. Contraseña.
  4. Usuario activo y aprobado.
  5. Contraseña temporal.

  Cualquier fallo muestra el mismo mensaje.
- **Bloqueo (RN-039):** el contador está en la base y se incrementa con una sola sentencia SQL, para que funcione con varias réplicas. En el tercer fallo se fija `bloqueado_hasta` = ahora + 15 min y se audita `BLOQUEAR`. Al ingresar bien, el contador vuelve a 0.
- **reCAPTCHA v3:**
  - El servidor llama a `siteverify` con tiempos de espera de 2 s para conectar y 3 s para leer [SUGERIDO].
  - Exige `success`, acción `ingreso` y puntaje de 0,5 o más (CLAUDE.md).
  - Respuesta inválida o token ausente: rechazo.
  - Puntaje bajo: rechazo, y la misma sesión no puede reintentar antes de 30 segundos. No suma intentos fallidos de clave, porque la contraseña no se llega a comprobar [SUGERIDO].
  - Google no responde (error de red, tiempo agotado o error 5xx; lo determina el servidor): se sigue con la contraseña y el límite de intentos, y se genera la alerta (D-P3-3).
- **Contraseña temporal:** un filtro redirige a PT-17 mientras `debe_cambiar_clave` sea verdadero. Al cambiarla se audita `CAMBIAR_CLAVE`, sin valores de clave.
- **Primer Administrador (D-5):** al partir, si no hay ningún usuario activo con perfil Administrador y `ADMIN_LOGIN` y `ADMIN_CLAVE_TEMPORAL` tienen valor:
  - Crea ese usuario, activo y aprobado, con contraseña temporal, y lo audita.
  - Si las variables están vacías, solo deja una advertencia en el log.
  - Si arrancan dos réplicas a la vez, el login único evita el duplicado.
- **Sesión:** Spring Session JDBC (A-4), con 30 minutos de inactividad. El aviso de 2 minutos usa JavaScript propio y una dirección que renueva la sesión.
- **`UsuarioActual`:** acceso lo implementa con el usuario de la sesión, así que la auditoría y los documentos registran a quien opera.
- **Recursos gráficos:** Bootstrap 5.3.0 y Bootstrap Icons con WebJars (D-1), con versión fijada porque Spring Boot no las gestiona. Logo y hoja propia: D-P3-4.
- **Encabezados de seguridad:** [SUGERIDO] Content-Security-Policy que solo admite scripts propios y los de Google reCAPTCHA (google.com y gstatic.com).

## 7. Pruebas

| Clase | Tipo | Qué prueba |
|---|---|---|
| `IngresoIT` | Integración, MockMvc | RF-ACC-001: <br>• Clave correcta: entra. <br>• Clave incorrecta, usuario inexistente, inactivo o sin aprobar: mismo mensaje. <br>• RN-039: bloqueo al tercer fallo, aun con la clave correcta; desbloqueo pasado el plazo; contador reiniciado. <br>• Auditoría de cada caso. <br>• CSRF obligatorio |
| `RecaptchaIngresoIT` | Integración, Google simulado | Respuesta válida: entra. Inválida o ausente: rechaza. Puntaje bajo: rechaza y exige esperar 30 s. Google caído: entra con la clave correcta, genera la alerta y mantiene el límite de intentos |
| `CambioClaveIT` | Integración, MockMvc | RF-ACC-006: no accede a nada hasta cambiarla; menos de 12 o más de 64 caracteres; igual a la temporal; no coinciden; cambio correcto y auditado |
| `PrimerAdministradorIT` | Integración | D-5: lo crea una sola vez, con contraseña temporal y perfil Administrador |
| `SesionIT` | Integración | La sesión queda en PostgreSQL; la salida la invalida; la renovación responde; la sesión expirada vuelve a PT-01 |
| `VerificadorRecaptchaTest` | Unitaria, servidor simulado | Interpretación de respuestas, tiempos de espera y errores de Google |
| `ReglasClaveTest` | Unitaria | Largo mínimo y máximo, distinta de la temporal, confirmación |
| `ModulosTest` | Unitaria | Límites: acceso depende solo de auditoria |

- Google se simula en todas las pruebas: ninguna llama a Google ni usa claves reales.
- Las pantallas se prueban con MockMvc: vista, validaciones, CSRF y mensajes. El uso con teclado y el contraste se revisan a mano.
- Usuarios y contraseñas inventados, creados por la misma prueba.

## 8. Seguridad y datos personales

- Sin doble factor en el MVP (PA-06).
- Ni las contraseñas, ni los hashes, ni los tokens de reCAPTCHA llegan a los logs ni a la auditoría; `NuevoEvento` ya rechaza esos campos.
- Un fallo de un usuario inexistente se audita sin el texto escrito, para no guardar por error una contraseña tecleada en el campo de usuario [SUGERIDO].
- La clave secreta de reCAPTCHA se lee de `RECAPTCHA_SECRET_KEY` (`.env` en desarrollo, Vault después). Nunca va al repositorio ni a un chat.
- Sin Google Analytics en E1 (D-4).

## 9. Impacto en pipeline, operación y logs

- Dependencias nuevas, todas gestionadas por Spring Boot salvo las WebJars:
  - spring-boot-starter-security, -thymeleaf, -validation y -session-jdbc.
  - thymeleaf-extras-springsecurity6.
  - WebJars de Bootstrap 5.3.0 y Bootstrap Icons.
  - Para pruebas: spring-boot-starter-security-test.
- Dependency-Check debe detectar las WebJars (P7).
- El pod necesita salida HTTPS hacia www.google.com (reCAPTCHA).
- Log JSON con `evento=RECAPTCHA_NO_DISPONIBLE` para la alerta (D-P3-3).
- Las sesiones en PostgreSQL permiten varias réplicas.
- `.env.example`: ya trae las variables RECAPTCHA_* y ADMIN_*; se agregan RECAPTCHA_PUNTAJE_MINIMO (0,5) y el modo de desarrollo, según D-P3-2.

## 10. Rama y pull request

Rama `feature/E1-P3-ingreso` desde `main`; un pull request que cita RF-ACC-001, RF-ACC-006, RN-039 y RN-047.

## 11. Reversa

Revertir el pull request. En desarrollo, recrear la base. No hay datos reales.

## 12. Pasos

| Paso | Contenido | Verificación |
|---|---|---|
| P3.1 | V3 y V4; usuario y perfiles; primer Administrador; `UsuarioActual` | `mvn clean verify` |
| P3.2 | Spring Security, PT-01 sin reCAPTCHA todavía, bloqueo, auditoría de ingresos, salida, plantilla común e inicio provisional | `mvn clean verify` |
| P3.3 | reCAPTCHA v3: cliente, verificación, puntaje, reintento a los 30 s, caída y alerta | `mvn clean verify` |
| P3.4 | PT-17 y obligación de cambiar la contraseña temporal | `mvn clean verify` |
| P3.5 | Sesión de 30 minutos, aviso y renovación | `mvn clean verify` |
| P3.6 | Documentación: «Pantallas por rol» (PT-17), CLAUDE.md, plan-E1.md y README. Prueba manual con la aplicación | Prueba manual de la sección 1 |

Un commit por paso.

## 13. Por confirmar con esta aprobación

| N.º | Propuesta | Origen |
|---|---|---|
| D-P3-1 | persona se crea en P4, con la administración de usuarios, que identifica a las personas por RUT (RF-ACC-003) | Elegido el 11-12-2026; cambia plan-E1.md |
| D-P3-2 | Modo simulado de reCAPTCHA solo con el perfil `local`: si se activa con otro perfil, la aplicación no parte; al partir con él deja una advertencia en el log | Elegido el 11-12-2026 |
| D-P3-3 | Alerta por caída de Google: log JSON de nivel ERROR con `evento=RECAPTCHA_NO_DISPONIBLE` y evento de auditoría. La regla en Grafana (desde Loki) y la métrica se configuran con el monitoreo | Elegido el 11-12-2026 |
| D-P3-4 | Se copia solo `logo_mineduc.svg` de staticv3; hoja propia con los azules #0058a4 y #0f69c4; fuente del sistema hasta confirmar la licencia de Museo Sans | Elegido el 11-12-2026 |
| D-P3-5 | Los [SUGERIDO] de las secciones 4, 5, 6 y 8 | Este plan |

## 14. Pendientes

- Claves reales de reCAPTCHA v3 para localhost y para cada ambiente (las entrega el responsable del proyecto).
- static3 o static4 como referencia gráfica (CLAUDE.md).
- Qué hacer si el navegador no carga reCAPTCHA y el servidor sí llega a Google (CLAUDE.md). Mientras tanto se rechaza, porque falta el token.
- Menú según perfil y desbloqueo por el Administrador: P4.
