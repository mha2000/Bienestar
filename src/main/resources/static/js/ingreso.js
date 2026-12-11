// PT-01: antes de enviar, pide a reCAPTCHA v3 un token para la acción de ingreso. Sin desafíos de imágenes.
// Si reCAPTCHA no carga o no responde, envía sin token: el servidor decide (nunca el navegador).
(function () {
  'use strict';

  var formulario = document.getElementById('formulario-ingreso');
  if (!formulario) {
    return;
  }
  var claveSitio = formulario.getAttribute('data-clave-sitio');
  var accion = formulario.getAttribute('data-accion');
  var campoToken = document.getElementById('recaptcha');
  var enviando = false;

  function enviar() {
    if (!enviando) {
      enviando = true;
      formulario.submit();
    }
  }

  formulario.addEventListener('submit', function (evento) {
    if (!claveSitio || typeof window.grecaptcha === 'undefined') {
      return;
    }
    evento.preventDefault();
    var espera = window.setTimeout(enviar, 5000);
    window.grecaptcha.ready(function () {
      window.grecaptcha.execute(claveSitio, { action: accion }).then(function (token) {
        window.clearTimeout(espera);
        campoToken.value = token;
        enviar();
      }, function () {
        window.clearTimeout(espera);
        enviar();
      });
    });
  });
})();
