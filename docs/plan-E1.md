# Plan de la etapa E1 · Sistema de Bienestar

Estado: **aprobado por Mauricio el 10-12-2026, incluidas D-1 a D-5** · Fecha: 10-12-2026 · Aprueba: Mauricio (etapa MVP)

Avance: P1 verificado el 11-12-2026 con `mvn clean verify` (BUILD SUCCESS: ModulosTest y BaseDeDatosIT en verde, regla de cobertura cumplida) e integrado en `main`. P2 implementado el 11-12-2026 en la rama `feature/E1-P2-auditoria-documento`; su plan y avance están en docs/plan-E1-P2.md, e integrado en `main`. P3 implementado el 11-12-2026 en la rama `feature/E1-P3-ingreso`; su plan y avance están en docs/plan-E1-P3.md, e integrado en `main`. P4 implementado el 14-12-2026 en la rama `feature/E1-P4-usuarios-perfiles`; su plan y avance están en docs/plan-E1-P4.md, e integrado en `main`. P5 implementado el 14-12-2026 en la rama `feature/E1-P5-consejo`; su plan y avance están en docs/plan-E1-P5.md, e integrado en `main`. Paso adicional E1-ERR (manejo de errores en ejecución) implementado el 15-12-2026 en la rama `feature/E1-ERR-errores`; su plan y avance están en docs/plan-E1-ERR.md. P6A (catálogos simples, territorio y región del usuario) implementado el 15-12-2026 en `feature/E1-P6A-catalogos`; su plan y avance están en docs/plan-E1-P6A.md. P6B (nemónicos, beneficios, códigos contables, reglas y topes, parámetros, proceso anual y folios) implementado el 15-12-2026 en `feature/E1-P6B-reglas`; su plan y avance están en docs/plan-E1-P6B.md. P6C (prestaciones, coberturas e importación, RF-CAT-003) tendrá su propio plan cuando llegue el formato del archivo (PA-11, D-P6B-1).

Cambios del 11-12-2026 (aprobados por Mauricio): el pom exige 80 % de cobertura de líneas en `mvn verify`, sumando pruebas unitarias y de integración y excluyendo la clase de arranque `BienestarApplication`; las decisiones D-1 a D-5 quedaron registradas en CLAUDE.md.

## 1. Objetivo y comprobación

Dejar la base del proyecto funcionando en un computador de desarrollo, con ingreso seguro, usuarios, perfiles, auditoría, catálogos y registro del Consejo.

Se comprueba así:

- `mvn clean verify` termina bien, con pruebas unitarias y de integración y cobertura de 80 % o más.
- La aplicación parte con los datos de su archivo `.env` contra PostgreSQL 16.
- Un Administrador ingresa, cambia su contraseña temporal, crea un usuario con un perfil y ese usuario ve solo sus módulos.

## 2. Requisitos que cubre

| Módulo | Requisitos |
|---|---|
| ACC | RF-ACC-001, 003, 004, 005 y 006; RN-039 y RN-047 |
| CAT | RF-CAT-001 a 004 |
| CSJ | RF-CSJ-001 y 002 |

RF-ACC-002 (doble factor) queda fuera del MVP. Criterio de terminado: el de CLAUDE.md.

## 3. Módulos y límites

| Módulo | Depende de | Contenido en E1 |
|---|---|---|
| auditoria | ninguno | Registro de eventos, solo inserción |
| documento | auditoria | Adjuntar y descargar el acta firmada |
| consejo | documento, auditoria | Sesiones, actas y acuerdos |
| catalogo | consejo, auditoria | Catálogos, reglas, topes y parámetros |
| persona | catalogo, auditoria | Datos mínimos para identificar usuarios |
| acceso | persona, catalogo, auditoria | Ingreso, usuarios, perfiles y permisos |

Se agrega **documento** a la lista de E1 del diseño, porque consejo depende de él. Cada módulo expone solo su interfaz pública; una prueba con `ApplicationModules.verify()` lo controla.

## 4. Configuración y archivo `.env`

- La aplicación lee `.env` con la importación de configuración de Spring Boot, sin librerías adicionales. Docker Compose lee el mismo archivo.
- Se sube al repositorio `.env.example`, con los nombres y sin valores secretos. Usted lo copia como `.env` y completa los valores.
- Antes de crear cualquier `.env`, se agregan a `.gitignore` las líneas `.env` y `.env.*`, con la excepción `!.env.example`. Hecho en P1.
- Formato: `NOMBRE=valor`, sin comillas. Evite la barra invertida en los valores.

| Variable | Uso | Valor en `.env.example` |
|---|---|---|
| DB_HOST | Servidor de la base | localhost |
| DB_PORT | Puerto (5432 está ocupado por otro proyecto) | 5433 |
| DB_NAME | Base de datos | bienestar |
| DB_USER | Usuario de la base | bienestar |
| DB_PASSWORD | Clave de la base | vacío |
| RECAPTCHA_SITE_KEY | Clave pública de reCAPTCHA v3 | vacío |
| RECAPTCHA_SECRET_KEY | Clave secreta de reCAPTCHA v3 | vacío |
| ADMIN_LOGIN | [SUGERIDO] Primer Administrador | vacío |
| ADMIN_CLAVE_TEMPORAL | [SUGERIDO] Su contraseña temporal | vacío |

Las contraseñas de los usuarios se guardan solo como hash en la base. Las dos variables ADMIN se usan una sola vez, cuando no existe ningún Administrador, y obligan a cambiar la clave.

**Aviso:** la carpeta del proyecto está en OneDrive, por lo que `.env` se sincroniza a la nube aunque no vaya a Git. Use ahí solo claves de desarrollo, nunca de pruebas compartidas ni de producción.

## 5. Pantallas

Cada boceto se presenta para su aprobación antes de programar la pantalla, según la skill ux-ui.

| Pantalla | Roles | Paso |
|---|---|---|
| PT-01 Ingreso | Todos | P3 |
| Cambio de contraseña temporal (sin código PT; [SUGERIDO] PT-17) | Todos | P3 |
| PT-03 Usuarios | ADM, SUP según matriz | P4 |
| PT-04 Perfiles | ADM, SUP según matriz | P4 |
| PT-16 Consejo | ADM, SUP, CON, REG según matriz | P5 |
| PT-05 Catálogos | ADM, SUP, CON, REG, COO según matriz | P6 |

## 6. Base de datos

Una migración Flyway nueva por módulo, con las tablas de las secciones 10.4 y 10.5 del DRS: auditoria.evento, documento.documento, consejo.*, catalogo.*, persona.* y acceso.* (con debe_cambiar_clave). Las sesiones web usan Spring Session JDBC (A-4). Datos semilla de la sección 10.8. No se carga ningún dato real.

## 7. Seguridad y datos personales

- Spring Security, contraseña con hash (bcrypt), CSRF activo y permisos validados en el servidor.
- reCAPTCHA v3, bloqueo de 15 minutos al tercer fallo, mensaje «No fue posible ingresar» y alerta si Google no responde.
- Sesión de 30 minutos, con aviso 2 minutos antes.
- Logs en JSON, sin contraseñas, tokens ni datos personales. Actuator no se publica.
- Pruebas solo con datos inventados.

## 8. Pruebas

- Unitarias (`*Test`) e integración (`*IT`) con Testcontainers y PostgreSQL 16; se declara maven-failsafe-plugin.
- Cada permiso de la matriz, permitido y denegado.
- Ingreso: clave correcta e incorrecta, bloqueo, desbloqueo, clave temporal, y reCAPTCHA válido, inválido y caído (simulado).
- Cada prueba cita su requisito con el formato RF-XXX-nnn.

## 9. Pasos

Cada paso es una rama y un pull request, y termina con `mvn clean verify`.

| Paso | Contenido | Verificación |
|---|---|---|
| P1 | `.gitignore`, `.env.example`, `docker-compose.yml` (PostgreSQL 16 en 5433), proyecto Maven vacío con Spring Modulith y JaCoCo | Compila, parte y conecta a la base |
| P2 | auditoria y documento | Pruebas de inserción y de adjuntos |
| P3 | acceso (ingreso y cambio de clave); persona pasa a P4 (D-P3-1) | Pruebas de ingreso |
| P4 | Usuarios, perfiles y permisos, con persona mínima (D-P3-1) | Pruebas de la matriz |
| P5 | consejo | Pruebas de sesiones y acuerdos |
| P6 | catalogo | Pruebas de topes por año |
| P7 | Pipeline en Jenkins con Sonar, Dependency-Check y Trivy | El pipeline bloquea ante un fallo |

**Quién ejecuta:** en esta sesión no hay acceso a la red para descargar las dependencias de Maven ni una terminal en su computador. Yo escribo los archivos en la carpeta del proyecto; usted ejecuta `mvn clean verify` y los comandos de Git, y me envía la salida. Nada se dará por probado sin esa salida.

## 10. Impacto en pipeline y operación

P7 necesita datos que CLAUDE.md deja pendientes: cómo valida Jenkins los pull requests, dirección de Sonar y registro de imágenes. P1 a P6 no dependen de ellos. El despliegue en Kubernetes no es parte de E1.

## 11. Reversa

Cada paso se revierte con el pull request correspondiente. En desarrollo, la base se puede recrear desde cero; no hay datos reales ni producción.

## 12. Por confirmar con esta aprobación

| N.º | Propuesta | Origen |
|---|---|---|
| D-1 | Bootstrap 5.3.0 incluido con WebJars | Referencia gráfica y skill ux-ui |
| D-2 | Recarga normal de página, sin HTMX | Supuesto de la skill ux-ui |
| D-3 | Ramas `feature/E1-Pn-nombre` hacia `main` | [SUGERIDO] |
| D-4 | Accesibilidad WCAG 2.2 AA y sin Google Analytics en E1 (PA-29) | [SUGERIDO] |
| D-5 | Primer Administrador desde `.env` | [SUGERIDO] |

## 13. Pendientes que pueden detener un paso

- P3: claves de reCAPTCHA v3 para `localhost`. Las pruebas automáticas no las necesitan.
- P4: qué perfil corresponde a cada cargo (PA-03). Se usan los permisos [SUGERIDO] de la matriz, editables.
- P7: datos de Jenkins, Sonar y registro de imágenes.
- Pull requests: CLAUDE.md exige la aprobación de otra persona. Si los archivos los escribo yo, usted puede aprobarlos; lo que usted modifique requiere otro revisor.
