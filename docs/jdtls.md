# Servidor de lenguaje Java (JDT.LS) para Claude Code

Con el plugin **jdtls-lsp** (de Anthropic), Claude Code usa Eclipse JDT.LS para ver errores de compilación y navegar el código Java después de cada cambio, sin esperar a `mvnw verify`.

Esta guía instala JDT.LS en **Windows, sin Python** (la política del Mineduc no permite Python), con un lanzador `.bat` propio. Se instala **una vez por equipo** y sirve para todos los proyectos.

## Qué versión instalar

| Versión | Java para el servidor | Estado |
|---|---|---|
| **1.64.0** (07-12-2026) | **JDK 25** | La más reciente. Desde la 1.62.0, JDT.LS exige Java 25: con Java 21 no arranca (comprobado). **Su funcionamiento con Java 25 no se ha probado.** |
| **1.61.0** (03-09-2026) | JDK 21, el mismo del proyecto | **Probada:** abrió un proyecto Maven (Spring Boot 4.1.3, Java 21) en 6 segundos, con las dependencias ya descargadas, y detectó un error de compilación. |

- El Java del servidor **no** cambia la versión del proyecto: el proyecto sigue en Java 21 (ver «Stack» en `CLAUDE.md`). JDT.LS compila según lo que indique el `pom.xml`.
- **Si no puedes instalar un JDK 25**, usa la 1.61.0.
- Instalar un JDK nuevo puede requerir aprobación interna.

| Versión | Archivo | SHA-256 |
|---|---|---|
| 1.64.0 | `jdt-language-server-1.64.0-202612071418.tar.gz` | `3621cbc4649c676873676bfde8bcf07bf3ed08da19e04bd98ab8aff5debdf6fd` |
| 1.61.0 | `jdt-language-server-1.61.0-202609031315.tar.gz` | `338e7e73d61836651ba2453919a0d34fa763eb4e7c03342092309bffb8934c64` |

Ambas están en `https://download.eclipse.org/jdtls/milestones/<versión>/`. Usa siempre las versiones estables (*milestones*), no los *snapshots*.

## Instalación con el script (recomendada)

`herramientas\jdtls\instalar.ps1` hace los pasos 2 a 6 en el equipo donde se ejecuta: descarga, verifica el SHA-256, descomprime, cambia el lanzador y agrega al PATH. Repítelo en cada equipo donde uses Claude Code; no necesita administrador.

1. Si vas a usar la 1.64.0, instala antes el JDK 25 (paso 1 de abajo).
2. Cierra Claude Code.
3. Desde la raíz del repositorio:

```powershell
.\herramientas\jdtls\instalar.ps1 -JavaHome 'C:\Program Files\Eclipse Adoptium\jdk-25…'
```

Para la 1.61.0 con el JDK 21 del proyecto:

```powershell
.\herramientas\jdtls\instalar.ps1 -Version 1.61.0
```

- **Sin repetir la descarga:** si ya descargaste el `.tar.gz` en otro equipo, cópialo y agrega `-Archivo <ruta>`. El script lo verifica igual.
- **Al terminar:** abre una terminal nueva y activa el plugin (paso 7).
- **Si Windows responde que la ejecución de scripts está deshabilitada:** no cambies la política por tu cuenta. Consulta a soporte, o sigue los pasos manuales.
- **Si bajaste el repositorio como .zip en vez de clonarlo,** Windows puede marcar el script como descargado de internet y bloquearlo. Clónalo con Git.

## Pasos manuales (PowerShell)

### 1. Solo para la 1.64.0: JDK 25 para el servidor

- Instala **Temurin 25** (JDK, no JRE) desde adoptium.net. Si usas el instalador MSI, **desmarca** «Set JAVA_HOME» y «Add to PATH»: `JAVA_HOME` sigue apuntando al JDK 21 del proyecto.
- Crea una variable propia con la ruta real donde quedó el JDK 25:

```powershell
[Environment]::SetEnvironmentVariable('JDTLS_JAVA_HOME', 'C:\Program Files\Eclipse Adoptium\jdk-25…', 'User')
```

Con la 1.61.0 no hace falta: el lanzador usa `JAVA_HOME` (JDK 21).

### 2. Descargar y verificar

```powershell
Invoke-WebRequest https://download.eclipse.org/jdtls/milestones/1.64.0/jdt-language-server-1.64.0-202612071418.tar.gz -OutFile $env:TEMP\jdtls.tar.gz
Get-FileHash $env:TEMP\jdtls.tar.gz -Algorithm SHA256
```

El resultado debe ser **exactamente** el de la tabla. Si no coincide, no sigas.

### 3. Descomprimir

Si había otra versión en esa carpeta, se borra primero:

```powershell
Remove-Item -Recurse -Force $env:LOCALAPPDATA\jdtls -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $env:LOCALAPPDATA\jdtls
tar -xzf $env:TEMP\jdtls.tar.gz -C $env:LOCALAPPDATA\jdtls
```

### 4. Reemplazar los lanzadores de Python por el del arquetipo

Los lanzadores oficiales llaman a Python. Se borran y se copia `herramientas\jdtls\jdtls.bat` de este repositorio:

```powershell
Remove-Item $env:LOCALAPPDATA\jdtls\bin\jdtls, $env:LOCALAPPDATA\jdtls\bin\jdtls.py, $env:LOCALAPPDATA\jdtls\bin\jdtls.bat
Copy-Item .\herramientas\jdtls\jdtls.bat $env:LOCALAPPDATA\jdtls\bin\
```

El lanzador usa Java en este orden: `JDTLS_JAVA_HOME`, luego `JAVA_HOME` y luego el `java` del PATH. A diferencia del original, no termina con `pause`, que podía dejar el proceso colgado.

### 5. Agregar al PATH (una sola vez)

```powershell
[Environment]::SetEnvironmentVariable('Path', [Environment]::GetEnvironmentVariable('Path','User') + ";$env:LOCALAPPDATA\jdtls\bin", 'User')
```

Cierra y vuelve a abrir la terminal.

### 6. Comprobar

```powershell
where.exe jdtls
& "$env:JDTLS_JAVA_HOME\bin\java.exe" -version
```

- El primer comando debe mostrar `…\jdtls\bin\jdtls.bat`.
- El segundo debe mostrar la versión 25. Solo aplica a la 1.64.0.

Luego, desde la carpeta de un proyecto, ejecuta `jdtls`. Si arranca bien, **se queda esperando sin mostrar nada**: es lo correcto, porque espera mensajes de Claude Code. Ciérralo con `Ctrl+C`.

### 7. Activar el plugin en Claude Code

En Claude Code, escribe `/plugin`, busca **jdtls-lsp** (autor Anthropic), instálalo y reinicia Claude Code.

La primera vez que abres un proyecto Maven, JDT.LS tarda en indexarlo; el plugin le da hasta 2 minutos.

## Archivos que crea en el proyecto

Al abrir el proyecto, JDT.LS crea `.project`, `.classpath`, `.settings/` y `.factorypath` en la raíz, y Maven crea `target/`. El `.gitignore` del arquetipo ya los ignora; revisa que tu proyecto también lo haga.

## Problemas comunes

| Síntoma | Causa y solución |
|---|---|
| En `%LOCALAPPDATA%\jdtls\configuration\*.log` aparece `Require-Capability: osgi.ee … version=25` | El servidor arrancó con un Java menor que 25. Revisa `JDTLS_JAVA_HOME`, o usa la 1.61.0 |
| `jdtls` no se reconoce como comando | Falta el paso 5, o la terminal se abrió antes de cambiar el PATH |
| Claude Code dice que no encuentra `jdtls` | No se ha comprobado que Claude Code en Windows ejecute el `.bat` al pedir `jdtls`. Revisa `where.exe jdtls` en una terminal nueva. Si sigue fallando, usa Claude Code dentro de WSL con JDT.LS instalado ahí |
| La política no permite ejecutar archivos `.bat` | Esta vía no sirve. Una alternativa solo con Java es el plugin Spring Tools Language Server, que también requiere aprobación: descarga su JAR desde cdn.spring.io y ejecuta un hook después de cada edición |

## Actualizar o quitar

- **Actualizar:** agrega la nueva versión a la tabla `$versiones` de `instalar.ps1` (nombre del archivo, SHA-256 del `.sha256` publicado por Eclipse y Java mínimo) y a la tabla de esta guía, en una rama con pull request. Luego ejecuta el script en cada equipo. Antes, revisa qué Java exige: la versión mínima está en los manifiestos de sus módulos.
- **Quitar:** desinstala el plugin con `/plugin`, borra `%LOCALAPPDATA%\jdtls` y `%APPDATA%\jdtls`, y quita la entrada del PATH y la variable `JDTLS_JAVA_HOME`.
