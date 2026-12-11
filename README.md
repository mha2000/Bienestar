# Sistema de Bienestar

Reglas del proyecto en CLAUDE.md; requisitos y diseño en docs/.

## Requisitos para desarrollar

Java 21, Maven 3.9 y Docker en ejecución.

## Primera vez

1. Copie `.env.example` como `.env` y defina al menos `DB_PASSWORD`.
2. Levante la base: `docker compose up -d`
3. Verifique: `mvn clean verify`
4. Ejecute desde la carpeta del proyecto: `mvn spring-boot:run`

**Aviso:** si la carpeta del proyecto está en OneDrive, `.env` se sincroniza a la nube aunque no vaya a Git.
Use ahí solo claves de desarrollo, nunca de pruebas compartidas ni de producción.

La base de desarrollo usa el puerto 5433. La clave de la base queda fijada al crear el volumen: cambiar
`DB_PASSWORD` después no la modifica.
