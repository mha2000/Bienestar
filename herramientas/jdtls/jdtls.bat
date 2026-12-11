@echo off
setlocal
rem Lanza Eclipse JDT.LS 1.61.0 (servidor de lenguaje Java) solo con Java 21, sin Python.
rem Reemplaza a bin\jdtls.bat, bin\jdtls y bin\jdtls.py de la distribucion oficial. Guia: docs\jdtls.md
rem Nada debe escribir en la consola: Claude Code y el servidor conversan por esa salida.

set "JDTLS_HOME=%~dp0.."

rem Java 21: el de JAVA_HOME o, si no esta definido, el del PATH.
if defined JAVA_HOME (
  set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else (
  set "JAVA_EXE=java"
)

for %%F in ("%JDTLS_HOME%\plugins\org.eclipse.equinox.launcher_*.jar") do set "LAUNCHER=%%~fF"

rem Un espacio de trabajo por proyecto, como hace el script oficial
for %%D in ("%CD%") do set "PROYECTO=%%~nxD"
set "DATA=%APPDATA%\jdtls\%PROYECTO%"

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
  -jar "%LAUNCHER%" ^
  -data "%DATA%" %*
