# Configuración del repositorio en GitHub

Se aplica al crear el repositorio y se revisa antes de cada etapa. La configura quien administra el repositorio, en Settings; Claude no cambia la configuración, solo informa qué falta.

## Visibilidad

- Un proyecto del Ministerio es privado, o interno de la organización. Público solo si el responsable del proyecto lo aprueba y lo registra en «Decisiones del proyecto»: el DRS, los planes y las reglas de negocio quedan a la vista de cualquiera.
- El arquetipo y otros repositorios genéricos, sin datos ni reglas del Ministerio, pueden ser públicos.
- El repositorio pertenece a una organización del equipo, no a una cuenta personal, para que el acceso no dependa de una sola persona.

## Rama principal protegida (Settings › Branches o Rules)

- Solo se integra por pull request; sin push directo, sin push forzado y sin borrado de la rama.
- Exigir una aprobación, y que se pierda si llegan commits nuevos. Si la aprobación no puede quedar en GitHub (ver «Aprobación del código en GitHub» en CLAUDE.md), no se exige y la revisión se registra en el pull request.
- Exigir la revisión de los dueños del código («Require review from Code Owners», ver .github/CODEOWNERS) cuando la aprobación pueda quedar en GitHub.
- Exigir que las verificaciones automáticas estén en verde (estado que reporta Jenkins) cuando el pipeline exista.
- Exigir que la rama esté al día con la rama principal antes de integrar.

## Integración

- Integrar con «Create a merge commit»: conserva un commit por paso del plan. Desactivar «Squash» y «Rebase» para que todos integren igual.
- Activar «Automatically delete head branches»: la rama se borra al integrar.

## Seguridad

- Activar el escaneo de secretos con bloqueo al subir (Secret scanning y Push protection). Es gratis en repositorios públicos; en privados requiere GitHub Secret Protection. Si no está disponible, queda como pendiente y se mantienen las reglas de CLAUDE.md y .gitignore.
- Alertas de dependencias (Dependabot alerts) como aviso adicional; el control que bloquea sigue siendo Dependency-Check en Jenkins.

## Archivos del repositorio

- .github/pull_request_template.md: plantilla de pull request.
- .github/CODEOWNERS: revisión obligatoria de archivos sensibles.
