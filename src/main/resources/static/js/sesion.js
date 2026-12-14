// Aviso de expiración de sesión (skill ux-ui): 2 minutos antes muestra el aviso; «Continuar» renueva la sesión
// con una llamada al servidor, sin recargar la página. Al expirar, va al inicio y el servidor lleva a PT-01.
(function () {
  'use strict';

  var aviso = document.getElementById('aviso-sesion');
  if (!aviso || typeof window.bootstrap === 'undefined') {
    return;
  }
  var segundos = parseInt(aviso.getAttribute('data-segundos'), 10);
  var avisoAntes = 120;
  var margen = 5;
  var modal = new window.bootstrap.Modal(aviso, { backdrop: 'static', keyboard: false });
  var temporizadorAviso;
  var temporizadorFin;

  function irAlInicio() {
    window.location.href = aviso.getAttribute('data-url-inicio');
  }

  function programar() {
    window.clearTimeout(temporizadorAviso);
    window.clearTimeout(temporizadorFin);
    temporizadorAviso = window.setTimeout(function () { modal.show(); }, Math.max(segundos - avisoAntes, 0) * 1000);
    temporizadorFin = window.setTimeout(irAlInicio, (segundos + margen) * 1000);
  }

  document.getElementById('continuar-sesion').addEventListener('click', function () {
    var encabezados = {};
    encabezados[aviso.getAttribute('data-csrf-encabezado')] = aviso.getAttribute('data-csrf-token');
    window.fetch(aviso.getAttribute('data-url-continuar'), {
      method: 'POST',
      headers: encabezados,
      credentials: 'same-origin',
      redirect: 'manual'
    }).then(function (respuesta) {
      if (respuesta.status === 204) {
        modal.hide();
        programar();
      } else {
        irAlInicio();
      }
    }, irAlInicio);
  });

  programar();
})();
