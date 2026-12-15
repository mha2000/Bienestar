// PT-16: agregar y quitar filas de integrantes de la sesión. Sin JavaScript, la ficha trae filas en blanco y un
// integrante se quita borrando su nombre y su representación.
(function () {
  'use strict';

  // Acta: avisa antes de enviar un archivo mayor que el máximo; el servidor lo valida igual (E1-ERR)
  var archivo = document.getElementById('archivo');
  if (archivo && archivo.form) {
    archivo.form.addEventListener('submit', function (evento) {
      var maximo = parseInt(archivo.getAttribute('data-max-bytes'), 10);
      var elegido = archivo.files && archivo.files[0];
      var error = document.getElementById('error-archivo');
      if (elegido && maximo && elegido.size > maximo) {
        evento.preventDefault();
        evento.stopImmediatePropagation();
        archivo.classList.add('is-invalid');
        error.textContent = 'El archivo supera el máximo de 10 MB';
        archivo.focus();
      } else {
        archivo.classList.remove('is-invalid');
        error.textContent = '';
      }
    }, true);
  }

  var tabla = document.getElementById('tabla-integrantes');
  var agregar = document.getElementById('agregar-integrante');
  if (!tabla || !agregar) {
    return;
  }
  var cuerpo = tabla.querySelector('tbody');

  function siguienteIndice() {
    var maximo = -1;
    cuerpo.querySelectorAll('input[name^="integrantes["]').forEach(function (campo) {
      var indice = parseInt(campo.name.substring(12), 10);
      if (indice > maximo) {
        maximo = indice;
      }
    });
    return maximo + 1;
  }

  function limpiar(fila) {
    fila.querySelectorAll('input').forEach(function (campo) {
      if (campo.type === 'checkbox') {
        campo.checked = false;
      } else {
        campo.value = '';
      }
    });
  }

  cuerpo.addEventListener('click', function (evento) {
    var boton = evento.target.closest('.quitar-integrante');
    if (!boton) {
      return;
    }
    var fila = boton.closest('tr');
    if (cuerpo.querySelectorAll('tr').length > 1) {
      fila.remove();
    } else {
      limpiar(fila);
    }
  });

  agregar.addEventListener('click', function () {
    var modelo = cuerpo.querySelector('tr:last-child');
    var fila = modelo.cloneNode(true);
    var indice = siguienteIndice();
    fila.querySelectorAll('input').forEach(function (campo) {
      campo.name = campo.name.replace(/^integrantes\[\d+]/, 'integrantes[' + indice + ']');
      var etiqueta = campo.getAttribute('aria-label');
      if (etiqueta) {
        campo.setAttribute('aria-label', etiqueta.replace(/\d+$/, String(indice + 1)));
      }
    });
    limpiar(fila);
    cuerpo.appendChild(fila);
    fila.querySelector('input[type="text"]').focus();
  });
})();
