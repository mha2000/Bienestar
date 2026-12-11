@echo off
setlocal
rem Lanza Eclipse JDT.LS (servidor de lenguaje Java) solo con Java, sin Python.
rem Reemplaza a bin\jdtls.bat, bin\jdtls y bin\jdtls.py de la distribucion oficial. Guia: docs\jdtls.md
rem Nada debe escribir en la consola: Claude Code y el servidor conversan por esa salida.

set "JDTLS_HOME=%~dp0.."

rem Java para el servidor: JDTLS_JAVA_HOME si existe (JDT.LS 1.62 o superior necesita Java 25);
rem si no, JAVA_HOME; si no, el java del PATH.
if defined JDTLS_JAVA_HOME (
  set "JAVA_EXE=%JDTLS_JAVA_HOME%\bin\java.exe"
) else if defined JAVA_HOME (
  set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else (
  set "JAVA_EXE=java"
)

for %%F in ("%JDTLS_HOME%\plugins\org.eclipse.equinox.launcher_*.jar") do set "LAUNCHER=%%~fF"

rem Un espacio de trabajo por proyecto, como hace el script oficial
for %%D in ("%CD%") do set "PROYECTO=%%~nxD"
set "DATA=%APPDATA%\jdtls\%PROYECTO%"

rem Las dos opciones -Djdk.xml.* las agrega el script oficial desde Java 24; con Java 21 no son necesarias.
"%JAVA_EXE%" ^
  -Declipse.application=org.eclipse.jdt.ls.core.id1 ^
  -Dosgi.bundles.defaultStartLevel=4 ^
  -Declipse.product=org.eclipse.jdt.ls.core.product ^
  -Dosgi.checkConfiguration=true ^
  "-Dosgi.sharedConfiguration.area=%JDTLS_HOME%\config_win" ^
  -Dosgi.sharedConfiguration.area.readOnly=true ^
  -Dosgi.configuration.cascaded=true ^
  -Xms1G ^
  --add-modules=ALL-SYSTEM ^
  --add-opens java.base/java.util=ALL-UNNAMED ^
  --add-opens java.base/java.lang=ALL-UNNAMED ^
  -Djdk.xml.maxGeneralEntitySizeLimit=0 ^
  -Djdk.xml.totalEntitySizeLimit=0 ^
  -jar "%LAUNCHER%" ^
  -data "%DATA%" %*
