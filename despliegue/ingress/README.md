# Página de error del ingress

`no-disponible.html` es la página que el ingress de Kubernetes debe entregar cuando no hay pods disponibles o se agota el tiempo (502, 503 y 504), en lugar de la página por omisión del proxy (plan E1-ERR, skill desplegar).

- Es autónoma: estilos y logo incluidos en el archivo, sin cargar nada de la aplicación.
- La aplicación no la sirve: se configura en el ingress junto con los manifiestos, que aún son un pendiente de CLAUDE.md (YAML, Kustomize o Helm). Por ejemplo, con ingress-nginx: un backend de errores por omisión y `custom-http-errors: 502,503,504`.
- Los errores 4xx y 500 que sí llegan a la aplicación los muestra su propia página de error (`templates/error.html`), con el código de seguimiento en 500 y 503.
