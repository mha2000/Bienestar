# Servidor de lenguaje Java (JDT.LS) para Claude Code

Con el plugin **jdtls-lsp** (de Anthropic), Claude Code usa Eclipse JDT.LS para ver errores de compilación y navegar el código Java después de cada cambio, sin esperar a `mvnw verify`.

Esta guía es para **Windows**. La instalación es **manual** y **sin Python**: la política del Mineduc no permite Python ni ejecutar archivos de script de PowerShell. Los comandos de abajo se escriben o pegan en la consola de PowerShell, uno por uno.

Se instala **una vez por computador** donde se use Claude Code, y sirve para todos los proyectos de ese equipo.

## Versión: JDT.LS 1.61.0 con Java 21

| | |
|---|---|
| Versión | **1.61.0** (03-09-2026) |
| Archivo | `jdt-language-server-1.61.0-202609031315.tar.gz` |
| SHA-256 | `338e7e73d61836651ba2453919a0d34fa763eb4e7c03342092309bffb8934c64` |
| Java para el servidor | **JDK 21**, el mismo de los proyectos (ver «Stack» en `CLAUDE.md`) |

- **No uses una versión más nueva.** Desde la 1.62.0, JDT.LS exige Java 25, y el estándar del equipo es Java 21. Con Java 21, la 1.64.0 no arranca (comprobado).
- **Para cambiar de versión** hace falta aprobar antes el Java que exija.
- **Probada:** la 1.61.0 con Java 21 abrió un proyecto Maven (Spring Boot 4.1.3) en 6 segundos, con las dependencias ya descargadas, y detectó un error de compilación.

## Requisitos

- Windows 10 (1803 o superior) u 11. Para descomprimir se usa `tar`, que viene con Windows.
- JDK 21 instalado. Si no lo tienes, solicita a soporte la instalación de **Temurin 21 (JDK)**.
- Que `JAVA_HOME` apunte al JDK 21; si no está definido, se usa el `java` del PATH. Compruébalo:

```powershell
& "$env:JAVA_HOME\bin\java.exe" -version
```

Debe mostrar `21`.

## Pasos

### 1. Descargar y verificar

```powershell
Invoke-WebRequest https://download.eclipse.org/jdtls/milestones/1.61.0/jdt-language-server-1.61.0-202609031315.tar.gz -OutFile $env:TEMP\jdtls.tar.gz
Get-FileHash $env:TEMP\jdtls.tar.gz -Algorithm SHA256
```

El resultado debe ser **exactamente** `338E7E73D61836651BA2453919A0D34FA763EB4E7C03342092309BFFB8934C64` (Windows lo muestra en mayúsculas). Si no coincide, no sigas.

**Con varios computadores:** puedes descargarlo una vez y copiar el `.tar.gz` a los demás. Verifica el SHA-256 en cada uno.

### 2. Descomprimir

Cierra Claude Code antes de seguir: si JDT.LS está en uso, sus archivos no se pueden reemplazar.

Si había otra versión en esa carpeta, se borra primero:

```powershell
Remove-Item -Recurse -Force $env:LOCALAPPDATA\jdtls -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $env:LOCALAPPDATA\jdtls
tar -xzf $env:TEMP\jdtls.tar.gz -C $env:LOCALAPPDATA\jdtls
```

La instalación va en `%LOCALAPPDATA%`, fuera de OneDrive, para que no se sincronice entre equipos.

### 3. Cambiar los lanzadores de Python por el del arquetipo

Los lanzadores oficiales llaman a Python. Se borran y se copia `herramientas\jdtls\jdtls.bat` de este repositorio. Ejecuta los comandos desde la raíz del repositorio:

```powershell
Remove-Item $env:LOCALAPPDATA\jdtls\bin\jdtls, $env:LOCALAPPDATA\jdtls\bin\jdtls.py, $env:LOCALAPPDATA\jdtls\bin\jdtls.bat
Copy-Item .\herramientas\jdtls\jdtls.bat $env:LOCALAPPDATA\jdtls\bin\
```

El lanzador usa el Java de `JAVA_HOME` (o el del PATH) con las mismas opciones del lanzador oficial. A diferencia del original, no termina con `pause`, que podía dejar el proceso colgado.

### 4. Agregar al PATH (una sola vez por computador)

```powershell
[Environment]::SetEnvironmentVariable('Path', [Environment]::GetEnvironmentVariable('Path','User') + ";$env:LOCALAPPDATA\jdtls\bin", 'User')
```

Cierra y vuelve a abrir la consola.

### 5. Comprobar

```powershell
where.exe jdtls
```

Debe mostrar `…\jdtls\bin\jdtls.bat`.

Luego, desde la carpeta de un proyecto, ejecuta `jdtls`. Si arranca bien, **se queda esperando sin mostrar nada**: es lo correcto, porque espera mensajes de Claude Code. Ciérralo con `Ctrl+C`.

### 6. Activar el plugin en Claude Code

En Claude Code, escribe `/plugin`, busca **jdtls-lsp** (autor Anthropic), instálalo y reinicia Claude Code.

La primera vez que abres un proyecto Maven, JDT.LS tarda en indexarlo; el plugin le da hasta 2 minutos.

## Archivos que crea en el proyecto

Al abrir el proyecto, JDT.LS crea `.project`, `.classpath`, `.settings/` y `.factorypath` en la raíz, y Maven crea `target/`. El `.gitignore` del arquetipo ya los ignora; revisa que tu proyecto también lo haga.

## Problemas comunes

| Síntoma | Causa y solución |
|---|---|
| `jdtls` no arranca y en `%LOCALAPPDATA%\jdtls\configuration\*.log` aparece `Require-Capability: osgi.ee … version=25` | Se instaló una versión 1.62.0 o superior. Reinstala la 1.61.0 |
| Error de Java al arrancar | `JAVA_HOME` no apunta a un JDK 21. Revísalo con el comando de «Requisitos» |
| `jdtls` no se reconoce como comando | Falta el paso 4, o la consola se abrió antes de cambiar el PATH |
| Claude Code dice que no encuentra `jdtls` | Revisa `where.exe jdtls` en una consola nueva y reinicia Claude Code. Si sigue igual, informa al equipo: aún no se ha comprobado en Windows que Claude Code ejecute el `.bat` |
| La política no permite ejecutar archivos `.bat` | Esta vía no sirve. Consulta con el equipo antes de buscar otra |

## Actualizar o quitar

- **Actualizar:** solo con una versión compatible con el Java aprobado. Comprueba en la página de descargas de Eclipse el SHA-256 publicado (`.sha256`), actualiza esta guía en una rama con pull request y repite los pasos 1 a 3 en cada computador.
- **Quitar:** desinstala el plugin con `/plugin`, borra `%LOCALAPPDATA%\jdtls` y `%APPDATA%\jdtls`, y quita la entrada del PATH.
