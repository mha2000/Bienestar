// PT-03: al salir del campo RUT, valida el dígito en el servidor y, si la persona ya existe, completa sus datos.
(function () {
  'use strict';

  var campo = document.getElementById('rut');
  if (!campo || campo.readOnly || !campo.dataset.urlPersona) {
    return;
  }
  var error = document.getElementById('error-rut-js');

  function completar(id, valor) {
    var elemento = document.getElementById(id);
    if (elemento && valor) {
      elemento.value = valor;
    }
  }

  campo.addEventListener('blur', function () {
    if (!campo.value.trim()) {
      return;
    }
    var url = campo.dataset.urlPersona + '?rut=' + encodeURIComponent(campo.value);
    window.fetch(url, { credentials: 'same-origin', headers: { 'Accept': 'application/json' } })
      .then(function (respuesta) { return respuesta.ok ? respuesta.json() : null; })
      .then(function (datos) {
        if (!datos) {
          return;
        }
        if (!datos.valido) {
          campo.classList.add('is-invalid');
          error.textContent = datos.mensaje;
          return;
        }
        campo.classList.remove('is-invalid');
        error.textContent = '';
        campo.value = datos.rut;
        if (datos.existe) {
          completar('nombres', datos.nombres);
          completar('apellidoPaterno', datos.apellidoPaterno);
          completar('apellidoMaterno', datos.apellidoMaterno);
          completar('correoInstitucional', datos.correoInstitucional);
        }
      })
      .catch(function () { /* sin conexión: el servidor valida al guardar */ });
  });
})();
