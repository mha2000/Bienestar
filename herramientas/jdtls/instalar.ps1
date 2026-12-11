<#
.SYNOPSIS
    Instala Eclipse JDT.LS (servidor de lenguaje Java de Claude Code) en este equipo, sin Python.

.DESCRIPTION
    Hace en este equipo los pasos 2 a 6 de docs\jdtls.md:
      1. Revisa que haya un JDK con la version de Java que exige JDT.LS.
      2. Descarga JDT.LS (o usa un archivo ya descargado) y verifica su SHA-256.
      3. Lo descomprime en %LOCALAPPDATA%\jdtls, reemplazando una instalacion anterior.
      4. Cambia los lanzadores oficiales (Python) por herramientas\jdtls\jdtls.bat.
      5. Agrega la carpeta bin al PATH del usuario y, si se indica, define JDTLS_JAVA_HOME.
    No necesita permisos de administrador. Cierra Claude Code antes de ejecutarlo.
    Despues hay que activar el plugin jdtls-lsp en Claude Code.

.PARAMETER Version
    1.64.0 (necesita JDK 25) o 1.61.0 (funciona con JDK 21). Por omision, 1.64.0.

.PARAMETER JavaHome
    Carpeta del JDK para el servidor. Con la 1.64.0, la del JDK 25. Si se indica, queda en la variable
    de usuario JDTLS_JAVA_HOME. Si no, se usa JDTLS_JAVA_HOME, luego JAVA_HOME y luego el java del PATH.

.PARAMETER Archivo
    Ruta a un .tar.gz de JDT.LS ya descargado (por ejemplo, copiado desde otro equipo). Igual se verifica.

.EXAMPLE
    .\herramientas\jdtls\instalar.ps1 -JavaHome 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot'

.EXAMPLE
    .\herramientas\jdtls\instalar.ps1 -Version 1.61.0
#>
[CmdletBinding()]
param(
    [ValidateSet('1.64.0', '1.61.0')]
    [string] $Version = '1.64.0',
    [string] $JavaHome,
    [string] $Archivo
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'   # En PowerShell 5.1 la barra de progreso hace muy lenta la descarga.

# Versiones conocidas: archivo, SHA-256 publicado por Eclipse y version minima de Java.
$versiones = @{
    '1.64.0' = @{ Archivo = 'jdt-language-server-1.64.0-202612071418.tar.gz'
                  Sha256  = '3621cbc4649c676873676bfde8bcf07bf3ed08da19e04bd98ab8aff5debdf6fd'
                  Java    = 25 }
    '1.61.0' = @{ Archivo = 'jdt-language-server-1.61.0-202609031315.tar.gz'
                  Sha256  = '338e7e73d61836651ba2453919a0d34fa763eb4e7c03342092309bffb8934c64'
                  Java    = 21 }
}
$elegida = $versiones[$Version]
$destino = Join-Path $env:LOCALAPPDATA 'jdtls'
$lanzador = Join-Path $PSScriptRoot 'jdtls.bat'

function Paso([string] $texto) { Write-Host "-> $texto" -ForegroundColor Cyan }

# Se lee el archivo «release» del JDK en vez de ejecutar «java -version»: en PowerShell 5.1, con
# ErrorActionPreference = Stop, lo que java escribe por stderr se toma como error.
function Get-VersionJdk([string] $ruta) {
    if (-not $ruta) { return $null }
    $release = Join-Path $ruta 'release'
    if (-not (Test-Path (Join-Path $ruta 'bin\java.exe')) -or -not (Test-Path $release)) { return $null }
    $linea = Get-Content $release | Where-Object { $_ -match '^JAVA_VERSION="(\d+)' } | Select-Object -First 1
    if ($linea -match '^JAVA_VERSION="(\d+)') { return [int] $Matches[1] }
    return $null
}

# 0. Requisitos de este equipo
if (-not (Test-Path $lanzador)) { throw "No se encontró $lanzador. Ejecuta el script desde el repositorio del arquetipo." }
if (-not (Get-Command tar.exe -ErrorAction SilentlyContinue)) { throw 'Falta tar.exe (viene con Windows 10 1803 o superior).' }

# 1. Java para el servidor
Paso "JDT.LS $Version necesita Java $($elegida.Java) o superior para el servidor."
$javaServidor = $null
$origen = $null
if ($JavaHome) {
    $javaServidor = $JavaHome.TrimEnd('\'); $origen = 'parámetro -JavaHome'
} elseif ($env:JDTLS_JAVA_HOME) {
    $javaServidor = $env:JDTLS_JAVA_HOME; $origen = 'JDTLS_JAVA_HOME'
} elseif ($env:JAVA_HOME) {
    $javaServidor = $env:JAVA_HOME; $origen = 'JAVA_HOME'
} else {
    $comando = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($comando) { $javaServidor = Split-Path (Split-Path $comando.Source -Parent) -Parent; $origen = 'java del PATH' }
}
$versionJava = Get-VersionJdk $javaServidor
if (-not $versionJava) {
    throw "No se encontró un JDK válido ($origen = '$javaServidor'). Indica la carpeta del JDK con -JavaHome."
}
if ($versionJava -lt $elegida.Java) {
    throw ("El JDK de $origen es Java $versionJava, y JDT.LS $Version necesita Java $($elegida.Java). " +
           "Instala ese JDK e indícalo con -JavaHome, o usa -Version 1.61.0 (funciona con Java 21).")
}
Write-Host "   Java $versionJava en $javaServidor ($origen)."

# 2. Descarga y verificación
$tar = $Archivo
if (-not $tar) {
    $tar = Join-Path $env:TEMP $elegida.Archivo
    $url = "https://download.eclipse.org/jdtls/milestones/$Version/$($elegida.Archivo)"
    Paso "Descargando $url"
    [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest $url -OutFile $tar -UseBasicParsing
}
if (-not (Test-Path $tar)) { throw "No existe el archivo $tar." }
Paso 'Verificando SHA-256'
$hash = (Get-FileHash $tar -Algorithm SHA256).Hash.ToLowerInvariant()
if ($hash -ne $elegida.Sha256) {
    throw "El SHA-256 no coincide (esperado $($elegida.Sha256), obtenido $hash). No se instaló nada."
}
Write-Host '   Coincide con el publicado por Eclipse.'

# Si JDT.LS está corriendo (Claude Code abierto), sus archivos están en uso y no se pueden reemplazar.
$enUso = Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" -ErrorAction SilentlyContinue |
        Where-Object { $_.CommandLine -like '*org.eclipse.jdt.ls*' }
if ($enUso) { throw 'JDT.LS está en uso. Cierra Claude Code (y cualquier «jdtls» abierto) y vuelve a ejecutar el script.' }

# 3. Descomprimir (reemplaza una instalación anterior)
if (Test-Path $destino) {
    Paso "Quitando la instalación anterior de $destino"
    Remove-Item -Recurse -Force $destino
}
Paso "Descomprimiendo en $destino"
New-Item -ItemType Directory -Force $destino | Out-Null
& tar.exe -xzf $tar -C $destino
if ($LASTEXITCODE -ne 0) { throw 'tar no pudo descomprimir el archivo.' }

# 4. Lanzador sin Python
Paso 'Reemplazando los lanzadores de Python por jdtls.bat'
$bin = Join-Path $destino 'bin'
foreach ($nombre in 'jdtls', 'jdtls.py', 'jdtls.bat') {
    $ruta = Join-Path $bin $nombre
    if (Test-Path $ruta) { Remove-Item -Force $ruta }
}
Copy-Item $lanzador $bin

# 5. Variables de usuario
if ($JavaHome) {
    Paso "JDTLS_JAVA_HOME = $javaServidor"
    [Environment]::SetEnvironmentVariable('JDTLS_JAVA_HOME', $javaServidor, 'User')
}
$pathUsuario = [Environment]::GetEnvironmentVariable('Path', 'User')
$entradas = @($pathUsuario -split ';' | Where-Object { $_ } | ForEach-Object { $_.TrimEnd('\') })
if ($entradas -notcontains $bin.TrimEnd('\')) {
    Paso "Agregando $bin al PATH del usuario"
    $nuevo = if ($pathUsuario) { $pathUsuario.TrimEnd(';') + ';' + $bin } else { $bin }
    [Environment]::SetEnvironmentVariable('Path', $nuevo, 'User')
} else {
    Write-Host "   $bin ya estaba en el PATH."
}

Write-Host ''
Write-Host "JDT.LS $Version instalado." -ForegroundColor Green
Write-Host 'Falta, en este equipo:'
Write-Host '  1. Cerrar y volver a abrir la terminal (para tomar el PATH nuevo).'
Write-Host '  2. Probar: en la carpeta de un proyecto, ejecutar «jdtls». Debe quedar esperando sin mostrar nada (Ctrl+C para salir).'
Write-Host '  3. En Claude Code: /plugin, instalar jdtls-lsp (Anthropic) y reiniciar Claude Code.'
