/*
 * Subida de fotos del panel (HU-18).
 * Antes de enviar el formulario se reduce la foto en el navegador (máx. 1600 px, JPEG):
 * una foto de celular de 4 MB baja a unos 300 KB y sube mucho más rápido con datos móviles.
 * El servidor vuelve a validar y procesar la imagen, así que si algo falla aquí se envía la original.
 */
(function () {
	'use strict';

	const LADO_MAXIMO = 1600;
	const CALIDAD = 0.85;

	async function reducir(archivo) {
		// createImageBitmap respeta la orientación EXIF, así que la foto ya llega derecha
		const imagen = await createImageBitmap(archivo, { imageOrientation: 'from-image' });
		const escala = Math.min(1, LADO_MAXIMO / Math.max(imagen.width, imagen.height));
		const lienzo = document.createElement('canvas');
		lienzo.width = Math.round(imagen.width * escala);
		lienzo.height = Math.round(imagen.height * escala);
		const ctx = lienzo.getContext('2d');
		// Se pinta un fondo blanco para que la transparencia de un PNG no quede negra en el JPEG
		ctx.fillStyle = '#fff';
		ctx.fillRect(0, 0, lienzo.width, lienzo.height);
		ctx.drawImage(imagen, 0, 0, lienzo.width, lienzo.height);
		imagen.close();
		const blob = await new Promise(resolver => lienzo.toBlob(resolver, 'image/jpeg', CALIDAD));
		if (!blob) {
			throw new Error('No se pudo convertir la foto');
		}
		return new File([blob], 'foto.jpg', { type: 'image/jpeg' });
	}

	document.querySelectorAll('.form-subir-foto').forEach(formulario => {
		formulario.addEventListener('submit', async evento => {
			const campo = formulario.querySelector('input[type=file]');
			const boton = formulario.querySelector('button[type=submit]');
			if (!campo.files.length || formulario.dataset.listo) {
				return;
			}
			evento.preventDefault();
			boton.disabled = true;
			boton.textContent = 'Subiendo…';
			try {
				const reducida = await reducir(campo.files[0]);
				const lista = new DataTransfer();
				lista.items.add(reducida);
				campo.files = lista.files;
			} catch (e) {
				// Navegador antiguo o formato que no puede leer: se envía el archivo tal cual
			}
			formulario.dataset.listo = 'si';
			formulario.submit();
		});
	});
})();
