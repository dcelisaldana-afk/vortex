/* VORTEX · comportamiento del navegador (solo Bootstrap 5, sin librerias extra) */
(function () {
    'use strict';

    // 1. Modal de eliminar: el boton trae data-url (ruta POST) y data-nombre
    var modal = document.getElementById('modalEliminar');
    if (modal) {
        modal.addEventListener('show.bs.modal', function (e) {
            var boton = e.relatedTarget;
            document.getElementById('formEliminar').setAttribute('action', boton.getAttribute('data-url'));
            document.getElementById('nombreEliminar').textContent = boton.getAttribute('data-nombre');
        });
    }

    // 2. Avisos: se cierran con la X; los verdes desaparecen solos a los 5 segundos
    document.querySelectorAll('.aviso').forEach(function (aviso) {
        var cerrar = aviso.querySelector('.aviso-cerrar');
        if (cerrar) {
            cerrar.addEventListener('click', function () { aviso.remove(); });
        }
        if (aviso.classList.contains('aviso-ok')) {
            setTimeout(function () { aviso.remove(); }, 5000);
        }
    });

    // 3. Boton para ver u ocultar la contraseña
    document.querySelectorAll('[data-ver-clave]').forEach(function (boton) {
        boton.addEventListener('click', function () {
            var campo = document.getElementById(boton.getAttribute('data-ver-clave'));
            var visible = campo.type === 'text';
            campo.type = visible ? 'password' : 'text';
            boton.innerHTML = visible ? '<i class="bi bi-eye"></i>' : '<i class="bi bi-eye-slash"></i>';
        });
    });

    // 4. Contador de caracteres de los textarea con data-contador
    document.querySelectorAll('[data-contador]').forEach(function (area) {
        var salida = document.getElementById(area.getAttribute('data-contador'));
        var actualizar = function () { salida.textContent = area.value.length; };
        area.addEventListener('input', actualizar);
        actualizar();
    });

    // 5. Formulario de usuarios: el campo Estudio solo se muestra si el rol es Publicador
    var rol = document.getElementById('rolId');
    var campoEstudio = document.getElementById('campoEstudio');
    if (rol && campoEstudio) {
        var idPublicador = rol.getAttribute('data-rol-publicador');
        var mostrar = function () { campoEstudio.hidden = rol.value !== idPublicador; };
        rol.addEventListener('change', mostrar);
        mostrar();
    }

    // ---------------- Sprint 2 ----------------

    // 6. Evita que el boton de confirmar compra se pulse dos veces
    document.querySelectorAll('[data-un-clic]').forEach(function (boton) {
        boton.form.addEventListener('submit', function () {
            boton.disabled = true;
            boton.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Procesando...';
        });
    });

    // 7. Imprimir comprobante
    document.querySelectorAll('[data-imprimir]').forEach(function (boton) {
        boton.addEventListener('click', function () { window.print(); });
    });

    // 8. Selects que envian su formulario al cambiar (orden de la biblioteca)
    document.querySelectorAll('[data-enviar-al-cambiar]').forEach(function (select) {
        select.addEventListener('change', function () { select.form.submit(); });
    });

    // 9. Boton "Jugar" de la biblioteca (simulado: los juegos son ficticios)
    document.querySelectorAll('[data-jugar]').forEach(function (boton) {
        boton.addEventListener('click', function () {
            var aviso = document.createElement('div');
            aviso.className = 'toast-vortex';
            aviso.setAttribute('role', 'status');
            aviso.textContent = 'Iniciando ' + boton.getAttribute('data-titulo') + '... (simulado)';
            document.body.appendChild(aviso);
            setTimeout(function () { aviso.remove(); }, 2500);
        });
    });

    // 10. Paginacion (Sprint 3): cada boton conserva los filtros actuales y solo cambia "pagina"
    document.querySelectorAll('[data-pagina]').forEach(function (enlace) {
        if (enlace.classList.contains('deshabilitado')) {
            enlace.removeAttribute('href');
            enlace.setAttribute('aria-disabled', 'true');
            return;
        }
        var params = new URLSearchParams(window.location.search);
        params.set('pagina', enlace.getAttribute('data-pagina'));
        enlace.setAttribute('href', window.location.pathname + '?' + params.toString());
    });

    // 11. Carriles de juegos de la portada: desplazar con la rueda del mouse en horizontal
    document.querySelectorAll('.carril').forEach(function (carril) {
        carril.addEventListener('wheel', function (e) {
            if (Math.abs(e.deltaY) > Math.abs(e.deltaX) && carril.scrollWidth > carril.clientWidth) {
                var alInicio = carril.scrollLeft <= 0 && e.deltaY < 0;
                var alFinal = carril.scrollLeft + carril.clientWidth >= carril.scrollWidth - 1 && e.deltaY > 0;
                if (!alInicio && !alFinal) {
                    e.preventDefault();
                    carril.scrollLeft += e.deltaY;
                }
            }
        }, { passive: false });
    });
})();
