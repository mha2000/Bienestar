# Servidor de lenguaje Java (JDT.LS) para Claude Code

Con el plugin **jdtls-lsp** (de Anthropic), Claude Code usa Eclipse JDT.LS para ver errores de compilación y navegar el código Java después de cada cambio, sin esperar a `mvnw verify`.

Esta guía es para **Windows**. La instalación es **manual** y **sin Python**: la política del Mineduc no permite Python ni ejecutar archivos de script de PowerShell. Los comandos de abajo se escriben o pegan en la consola de PowerShell, uno por uno.

Se instala **una vez por computador** donde se use Claude Code, y sirve para todos los proyectos de ese equipo.

## Versión: JDT.LS 1.64.0 con JDK 25

| | |
|---|---|
| Versión | **1.64.0** (07-12-2026) |
| Archivo | `jdt-language-server-1.64.0-202612071418.tar.gz` |
| SHA-256 | `3621cbc4649c676873676bfde8bcf07bf3ed08da19e04bd98ab8aff5debdf6fd` |
| Java para el servidor | **JDK 25**, en la variable `JDTLS_JAVA_HOME` |

- **El JDK 25 es solo para el servidor.** Los proyectos siguen en Java 21 (ver «Stack» en `CLAUDE.md`), y `JAVA_HOME` sigue apuntando al JDK 21. JDT.LS compila según lo que indique el `pom.xml`.
- **Desde la 1.62.0, JDT.LS exige Java 25:** con Java 21 no arranca (comprobado).
- **La 1.64.0 con Java 25 aún no está probada.** Si funciona en tu equipo (paso 6), avisa al equipo para registrarlo en esta guía.
- **Si un computador no puede tener el JDK 25,** ver «Alternativa: 1.61.0 con Java 21» al final.

## Requisitos

- Windows 10 (1803 o superior) u 11. Para descomprimir se usa `tar`, que viene con Windows.
- **JDK 25** instalado (por ejemplo, Temurin 25). Si lo instalaste con el instalador MSI, revisa que **no** haya cambiado `JAVA_HOME` ni el PATH.
- **JDK 21**, el de los proyectos, en `JAVA_HOME`.

## Pasos

### 1. Indicar el JDK 25 para JDT.LS

Reemplaza la ruta por la carpeta real donde quedó tu JDK 25. La que tenga las carpetas `bin` y `lib`, y el archivo `release`.

```powershell
[Environment]::SetEnvironmentVariable('JDTLS_JAVA_HOME', 'C:\Program Files\Eclipse Adoptium\jdk-25…', 'User')
```

Cierra y vuelve a abrir la consola. Comprueba:

```powershell
& "$env:JDTLS_JAVA_HOME\bin\java.exe" -version
& "$env:JAVA_HOME\bin\java.exe" -version
```

- El primero debe mostrar `25`.
- El segundo, `21`: el de los proyectos, sin cambios.

### 2. Descargar y verificar

```powershell
Invoke-WebRequest https://download.eclipse.org/jdtls/milestones/1.64.0/jdt-language-server-1.64.0-202612071418.tar.gz -OutFile $env:TEMP\jdtls.tar.gz
Get-FileHash $env:TEMP\jdtls.tar.gz -Algorithm SHA256
```

El resultado debe ser **exactamente** `3621CBC4649C676873676BFDE8BCF07BF3ED08DA19E04BD98AB8AFF5DEBDF6FD` (Windows lo muestra en mayúsculas). Si no coincide, no sigas.

**Con varios computadores:** puedes descargarlo una vez y copiar el `.tar.gz` a los demás. Verifica el SHA-256 en cada uno.

### 3. Descomprimir

Cierra Claude Code antes de seguir: si JDT.LS está en uso, sus archivos no se pueden reemplazar.

Si había otra versión en esa carpeta, se borra primero:

```powershell
Remove-Item -Recurse -Force $env:LOCALAPPDATA\jdtls -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $env:LOCALAPPDATA\jdtls
tar -xzf $env:TEMP\jdtls.tar.gz -C $env:LOCALAPPDATA\jdtls
```

La instalación va en `%LOCALAPPDATA%`, fuera de OneDrive, para que no se sincronice entre equipos.

### 4. Cambiar los lanzadores de Python por el del arquetipo

Los lanzadores oficiales llaman a Python. Se borran y se copia `herramientas\jdtls\jdtls.bat` de este repositorio. Ejecuta los comandos desde la raíz del repositorio:

```powershell
Remove-Item $env:LOCALAPPDATA\jdtls\bin\jdtls, $env:LOCALAPPDATA\jdtls\bin\jdtls.py, $env:LOCALAPPDATA\jdtls\bin\jdtls.bat
Copy-Item .\herramientas\jdtls\jdtls.bat $env:LOCALAPPDATA\jdtls\bin\
```

El lanzador busca Java en este orden: `JDTLS_JAVA_HOME`, luego `JAVA_HOME` y luego el `java` del PATH. Usa las mismas opciones que el lanzador oficial y, a diferencia de este, no termina con `pause`, que podía dejar el proceso colgado.

### 5. Agregar al PATH (una sola vez por computador)

```powershell
[Environment]::SetEnvironmentVariable('Path', [Environment]::GetEnvironmentVariable('Path','User') + ";$env:LOCALAPPDATA\jdtls\bin", 'User')
```

Cierra y vuelve a abrir la consola.

### 6. Comprobar

```powershell
where.exe jdtls
```

Debe mostrar `…\jdtls\bin\jdtls.bat`.

Luego, desde la carpeta de un proyecto, ejecuta `jdtls`. Si arranca bien, **se queda esperando sin mostrar nada**: es lo correcto, porque espera mensajes de Claude Code. Ciérralo con `Ctrl+C`.

Si muestra «An error has occurred», revisa «Problemas comunes».

### 7. Activar el plugin en Claude Code

En Claude Code, escribe `/plugin`, busca **jdtls-lsp** (autor Anthropic), instálalo y reinicia Claude Code.

La primera vez que abres un proyecto Maven, JDT.LS tarda en indexarlo; el plugin le da hasta 2 minutos.

## Archivos que crea en el proyecto

Al abrir el proyecto, JDT.LS crea `.project`, `.classpath`, `.settings/` y `.factorypath` en la raíz, y Maven crea `target/`. El `.gitignore` del arquetipo ya los ignora; revisa que tu proyecto también lo haga.

## Problemas comunes

| Síntoma | Causa y solución |
|---|---|
| `jdtls` muestra «An error has occurred» y en `%LOCALAPPDATA%\jdtls\configuration\*.log` aparece `Require-Capability: osgi.ee … version=25` | El servidor arrancó con un Java menor que 25. Revisa `JDTLS_JAVA_HOME` (paso 1) y abre una consola nueva |
| `jdtls` no se reconoce como comando | Falta el paso 5, o la consola se abrió antes de cambiar el PATH |
| Los proyectos compilan con Java 25 | `JAVA_HOME` quedó apuntando al JDK 25. Debe apuntar al JDK 21; el 25 va solo en `JDTLS_JAVA_HOME` |
| Claude Code dice que no encuentra `jdtls` | Revisa `where.exe jdtls` en una consola nueva y reinicia Claude Code. Si sigue igual, informa al equipo: aún no se ha comprobado en Windows que Claude Code ejecute el `.bat` |
| La política no permite ejecutar archivos `.bat` | Esta vía no sirve. Consulta con el equipo antes de buscar otra |

## Alternativa: 1.61.0 con Java 21

Solo para un computador que no pueda tener el JDK 25.

- Versión: `jdt-language-server-1.61.0-202609031315.tar.gz`
- SHA-256: `338e7e73d61836651ba2453919a0d34fa763eb4e7c03342092309bffb8934c64`
- Probada: abrió un proyecto Maven (Spring Boot 4.1.3) y detectó un error de compilación.

Sigue los pasos 2 a 7 con esa versión (cambia `1.64.0` en la URL) y sin el paso 1. El mismo `jdtls.bat` sirve: sin `JDTLS_JAVA_HOME`, usa el Java 21 de `JAVA_HOME`.

## Actualizar o quitar

- **Actualizar:** revisa antes qué Java exige la nueva versión. Comprueba el SHA-256 en el archivo `.sha256` publicado por Eclipse, actualiza esta guía en una rama con pull request y repite los pasos 2 a 4 en cada computador.
- **Quitar:** desinstala el plugin con `/plugin`, borra `%LOCALAPPDATA%\jdtls` y `%APPDATA%\jdtls`, y quita la entrada del PATH y la variable `JDTLS_JAVA_HOME`.
