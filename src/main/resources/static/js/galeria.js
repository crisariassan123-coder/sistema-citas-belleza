/*
 * Galería de fotos de los servicios (HU-18).
 * Al tocar la foto de un servicio se abre un <dialog> con sus fotos en tamaño grande.
 * Se navega con las flechas, el teclado o deslizando el dedo; se cierra con la X, Esc o tocando fuera.
 */
(function () {
	'use strict';

	const dialogo = document.getElementById('galeria');
	if (!dialogo) {
		return;
	}
	const imagen = dialogo.querySelector('.galeria-imagen');
	const titulo = dialogo.querySelector('.galeria-titulo');
	const contador = dialogo.querySelector('.galeria-contador');
	const anterior = dialogo.querySelector('.galeria-anterior');
	const siguiente = dialogo.querySelector('.galeria-siguiente');
	const base = dialogo.dataset.base; // URL base de las fotos, por ejemplo "/fotos/"

	let fotos = [];
	let actual = 0;
	let nombre = '';

	function mostrar(indice) {
		actual = (indice + fotos.length) % fotos.length;
		imagen.src = base + fotos[actual];
		imagen.alt = 'Foto ' + (actual + 1) + ' de ' + fotos.length + ' de ' + nombre;
		contador.textContent = (actual + 1) + ' / ' + fotos.length;
		const varias = fotos.length > 1;
		anterior.hidden = !varias;
		siguiente.hidden = !varias;
		contador.hidden = !varias;
	}

	document.querySelectorAll('.foto-servicio').forEach(boton => {
		boton.addEventListener('click', () => {
			fotos = boton.dataset.fotos.split(',');
			nombre = boton.dataset.titulo;
			titulo.textContent = nombre;
			mostrar(0);
			dialogo.showModal();
		});
	});

	anterior.addEventListener('click', () => mostrar(actual - 1));
	siguiente.addEventListener('click', () => mostrar(actual + 1));
	dialogo.querySelector('.galeria-cerrar').addEventListener('click', () => dialogo.close());

	dialogo.addEventListener('keydown', evento => {
		if (evento.key === 'ArrowLeft') {
			mostrar(actual - 1);
		} else if (evento.key === 'ArrowRight') {
			mostrar(actual + 1);
		}
	});

	// Se cierra al tocar el fondo oscuro (el clic cae en el propio <dialog>, no en su contenido)
	dialogo.addEventListener('click', evento => {
		if (evento.target === dialogo) {
			dialogo.close();
		}
	});

	// Se cambia de foto deslizando el dedo en el celular
	let inicioX = null;
	imagen.addEventListener('touchstart', evento => {
		inicioX = evento.changedTouches[0].clientX;
	}, { passive: true });
	imagen.addEventListener('touchend', evento => {
		if (inicioX === null || fotos.length < 2) {
			return;
		}
		const distancia = evento.changedTouches[0].clientX - inicioX;
		if (Math.abs(distancia) > 50) {
			mostrar(distancia < 0 ? actual + 1 : actual - 1);
		}
		inicioX = null;
	});
})();
