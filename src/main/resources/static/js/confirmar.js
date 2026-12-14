// Confirmación antes de acciones con efecto (skill ux-ui): los formularios con data-confirmar muestran el texto
// en un modal y se envían solo si se acepta. Sin JavaScript, el formulario se envía directamente.
(function () {
  'use strict';

  var modal = document.getElementById('confirmacion');
  if (!modal || typeof window.bootstrap === 'undefined') {
    return;
  }
  var dialogo = new window.bootstrap.Modal(modal);
  var texto = document.getElementById('texto-confirmacion');
  var aceptar = document.getElementById('aceptar-confirmacion');
  var pendiente = null;

  document.querySelectorAll('form[data-confirmar]').forEach(function (formulario) {
    formulario.addEventListener('submit', function (evento) {
      if (formulario.dataset.confirmado === 'si') {
        return;
      }
      evento.preventDefault();
      pendiente = formulario;
      texto.textContent = formulario.getAttribute('data-confirmar');
      dialogo.show();
    });
  });

  aceptar.addEventListener('click', function () {
    if (pendiente) {
      pendiente.dataset.confirmado = 'si';
      dialogo.hide();
      pendiente.submit();
    }
  });
})();
