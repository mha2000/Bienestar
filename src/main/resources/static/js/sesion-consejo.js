// PT-16: agregar y quitar filas de integrantes de la sesión. Sin JavaScript, la ficha trae filas en blanco y un
// integrante se quita borrando su nombre y su representación.
(function () {
  'use strict';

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
