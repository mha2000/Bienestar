// Avisa antes de enviar un archivo mayor que el máximo; el servidor lo valida igual (E1-ERR)
(function () {
  'use strict';

  document.querySelectorAll('input[type="file"][data-max-bytes]').forEach(function (archivo) {
    if (!archivo.form) {
      return;
    }
    archivo.form.addEventListener('submit', function (evento) {
      var maximo = parseInt(archivo.getAttribute('data-max-bytes'), 10);
      var elegido = archivo.files && archivo.files[0];
      var error = archivo.parentElement.querySelector('.invalid-feedback');
      var excede = Boolean(elegido && maximo && elegido.size > maximo);
      archivo.classList.toggle('is-invalid', excede);
      error.textContent = excede ? 'El archivo supera el máximo de 10 MB' : '';
      if (excede) {
        evento.preventDefault();
        evento.stopImmediatePropagation();
        archivo.focus();
      }
    }, true);
  });
})();
