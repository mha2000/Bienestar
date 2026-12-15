# Entorno de desarrollo local

Problemas del computador de cada persona, no del código. Revísalos antes de suponer que una prueba falla por el cambio.

## Carpeta del proyecto

- No pongas el proyecto en una carpeta sincronizada (OneDrive, Google Drive, Dropbox):
  - El archivo .env, con claves de desarrollo, se sube a la nube aunque Git lo ignore.
  - La sincronización bloquea archivos de target/ y hace fallar mvn clean.
- Si no hay alternativa:
  - Usa en .env solo claves de desarrollo.
  - Si mvn clean falla por archivos bloqueados, borra target/ (en PowerShell, Remove-Item target -Recurse -Force) y vuelve a ejecutar.

## Docker

- Las pruebas de integración usan Testcontainers: Docker Desktop (o el motor de Docker) debe estar en ejecución.
- Si todas las clases *IT fallan al mismo tiempo, revisa primero que Docker esté activo.

## Finales de línea

- El repositorio define los finales de línea en .gitattributes (* text=auto). No cambies core.autocrlf para un solo proyecto.
- Al editar con scripts, conserva el final de línea que ya tiene cada archivo.

## Pull requests sin la CLI de GitHub

- Si gh no está instalado, sube la rama y abre el pull request con el enlace de comparación ya completo:
  https://github.com/<organización>/<repositorio>/compare/main...<rama>?expand=1&title=<título>&body=<descripción>
  Título y descripción van codificados para URL.
- Después de integrarlo, verifica que main tenga los commits de la rama y no haya diferencias de contenido.
