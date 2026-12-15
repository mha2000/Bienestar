---
name: desplegar
description: Prepara la publicación en Kubernetes desde Jenkins con Portainer; úsala antes de desplegar.
---

# Desplegar

Nunca lances el job de producción ni cambies ese clúster por tu cuenta. Lo hace DevOps o quien autorice.

## Antes

1. Pull request aprobado e integrado.
2. Pruebas, Quality Gate y escaneos en verde, o con excepción aprobada.
3. Cambios de base de datos, manifiestos, configuración y secretos listados.
4. Plan de despliegue y reversa, con versión actual y nueva.
   Si es la primera entrega: migración aprobada, soporte definido y usuarios capacitados (skill operacion).
5. Para producción: existe un responsable de respaldos. Si no, decláralo como riesgo a DevOps.

## Manifiestos

- Versionados en Git; sin cambios hechos solo a mano en Portainer.
- Imagen con versión explícita, nunca latest.
- Sondas de inicio, disponibilidad y vida con Actuator, por acceso interno.
- Requests y limits. Secretos desde Vault.
- Apagado ordenado (server.shutdown=graceful) y actualización gradual, para que un despliegue no corte solicitudes en curso.
- Página de error del ingress: cuando no hay pods disponibles o se agota el tiempo (502, 503 y 504), el ingress responde con una página estática con el estilo del sistema, «El sistema no está disponible en este momento. Intente en unos minutos», nunca con la página por omisión del proxy. La página se versiona con los manifiestos.

## Jenkins

- Credenciales de Portainer en el almacén de Jenkins, con permisos mínimos.
- Jobs separados para pruebas y producción, con acceso restringido al segundo.
- El job falla si los pods no quedan listos.

## Versiones

- Cada entrega que pueda llegar a un ambiente compartido (QA u operaciones) lleva una etiqueta de Git en la rama principal, con versión semántica: v<mayor>.<menor>.<parche>, por ejemplo v0.1.0 al cerrar la etapa E1.
  - Mayor: cambio incompatible para los usuarios o para otros sistemas.
  - Menor: funciones nuevas (por ejemplo, una etapa o un paso con pantallas nuevas).
  - Parche: solo correcciones.
- La etiqueta es anotada (git tag -a) y su mensaje resume lo que incluye y cita los pull requests.
- La versión del pom.xml, la etiqueta de Git y la de la imagen de contenedor son la misma; así una imagen en un ambiente lleva al commit exacto. Nunca latest.
- Jenkins construye la imagen desde la etiqueta, no desde una rama.
- Antes de las etiquetas de versión, y mientras el pipeline no exista, se puede marcar el cierre de cada paso con su pull request integrado; la etiqueta se crea al cerrar la etapa.

## Publicación

1. Construir una sola imagen, escanearla y subirla al registro.
2. Desplegar en pruebas y verificar.
3. DevOps aprueba.
4. A producción pasa la misma imagen, sin reconstruirla.

## Después

- Revisar pods, reinicios y eventos en Portainer; errores, tiempos y logs en Grafana.
- Si falla, proponer redesplegar la versión anterior desde Jenkins. Eso no deshace las migraciones.
- Registrar versión, fecha y quién aprobó.
