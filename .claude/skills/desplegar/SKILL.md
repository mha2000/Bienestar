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

## Jenkins

- Credenciales de Portainer en el almacén de Jenkins, con permisos mínimos.
- Jobs separados para pruebas y producción, con acceso restringido al segundo.
- El job falla si los pods no quedan listos.

## Publicación

1. Construir una sola imagen, escanearla y subirla al registro.
2. Desplegar en pruebas y verificar.
3. DevOps aprueba.
4. A producción pasa la misma imagen, sin reconstruirla.

## Después

- Revisar pods, reinicios y eventos en Portainer; errores, tiempos y logs en Grafana.
- Si falla, proponer redesplegar la versión anterior desde Jenkins. Eso no deshace las migraciones.
- Registrar versión, fecha y quién aprobó.
