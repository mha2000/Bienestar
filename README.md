# Sistema de Bienestar

Reglas del proyecto en CLAUDE.md; requisitos y diseño en docs/.

## Requisitos para desarrollar

Java 21, Maven 3.9 y Docker en ejecución.

## Primera vez

1. Copie `.env.example` como `.env` y defina al menos `DB_PASSWORD`, `ADMIN_LOGIN` y `ADMIN_CLAVE_TEMPORAL`
   (12 caracteres o más).
2. Levante la base: `docker compose up -d`
3. Verifique: `mvn clean verify`
4. Ejecute desde la carpeta del proyecto: `mvn spring-boot:run` y abra http://localhost:8080
5. Ingrese con `ADMIN_LOGIN` y la clave temporal: el sistema pide cambiarla. El primer Administrador se crea
   una sola vez, cuando no existe ninguno.

Para crear usuarios, el sistema envía la contraseña temporal por correo: defina `MAIL_HOST` y `MAIL_PORT` del servidor
de correo de prueba local en `.env`.

Sin claves de reCAPTCHA v3 para localhost, use el modo simulado (solo desarrollo): `RECAPTCHA_MODO_SIMULADO=true`
en `.env` y ejecute con el perfil local: `mvn spring-boot:run -Dspring-boot.run.profiles=local`. Con otro perfil la
aplicación no parte en modo simulado.

**Aviso:** si la carpeta del proyecto está en OneDrive, `.env` se sincroniza a la nube aunque no vaya a Git.
Use ahí solo claves de desarrollo, nunca de pruebas compartidas ni de producción.

Los documentos adjuntos se guardan en la carpeta `DOCUMENTOS_DIR` (por defecto `almacen-documentos`, fuera de Git);
las pruebas usan `target/almacen-documentos-pruebas`.

Si `mvn clean` falla porque un archivo de `target` está en uso, suele ser OneDrive sincronizando: reintente.

## Errores y código de seguimiento

Cada solicitud lleva un código de seguimiento (por ejemplo, `7F3A-21C9`) en el encabezado `X-Codigo-Seguimiento` y
en cada línea del log JSON, campo `codigo_seguimiento`. Ante un error 500 o 503, la página lo muestra como «Código para
soporte». Para encontrar el error:

- En desarrollo: busque el código en la salida de `mvn spring-boot:run`.
- En los ambientes con Loki: `{app="bienestar"} | json | codigo_seguimiento="7F3A-21C9"` (el nombre de la etiqueta
  de la aplicación depende de la configuración de Alloy).

Las fuentes oficiales de las semillas de catálogos (territorio, AFP e Isapres) están en `docs/fuentes/`, con su
huella SHA-256 en `docs/fuentes/README.md`. Nemónicos, beneficios, códigos contables, reglas y parámetros no tienen
semilla: se cargan en Catálogos » Beneficios. Para emitir folios, primero se abre el año en Catálogos » Procesos anuales.

El sistema envía dos tipos de correo: contraseñas temporales y avisos a una persona cuando cambian sus datos
personales. En desarrollo use un servidor de correo local de prueba. Si un aviso no se puede enviar, el cambio
se guarda igual y queda un log con `evento=AVISO_CAMBIO_NO_ENVIADO`.

La página que el ingress debe mostrar cuando la aplicación no responde (502, 503 y 504) está en
`despliegue/ingress/`.

La base de desarrollo usa el puerto 5433. La clave de la base queda fijada al crear el volumen: cambiar
`DB_PASSWORD` después no la modifica.
