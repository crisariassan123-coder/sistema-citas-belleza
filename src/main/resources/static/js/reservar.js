/*
 * Flujo de reserva por pasos (HU-10, HU-11).
 * Se usa JavaScript sin frameworks: cada paso es una <section> que se muestra u oculta,
 * y los datos de disponibilidad se piden a la API del servidor con fetch.
 */
(function () {
	'use strict';

	var form = document.getElementById('form-reserva');
	if (!form) {
		return;
	}

	var API = form.dataset.api;
	var HOY = form.dataset.hoy;          // yyyy-MM-dd, en la zona horaria del salón
	var ULTIMO = form.dataset.ultimo;    // último día que se puede reservar (RN-06)
	var HAY_ERRORES = form.dataset.errores === 'true';

	var campoServicio = document.getElementById('servicioId');
	var campoFecha = document.getElementById('fecha');
	var campoHora = document.getElementById('hora');

	var formatoMes = new Intl.DateTimeFormat('es-MX', { month: 'long', year: 'numeric' });
	var formatoDia = new Intl.DateTimeFormat('es-MX', { weekday: 'long', day: 'numeric', month: 'long' });

	// Se guarda lo que la clienta va eligiendo
	var estado = { servicio: null, anio: 0, mes: 0 };

	// --- Utilidades de fechas (se trabaja con textos yyyy-MM-dd para evitar desfases de zona horaria) ---

	function aFecha(texto) {
		var p = texto.split('-');
		return new Date(Number(p[0]), Number(p[1]) - 1, Number(p[2]));
	}

	function aTexto(anio, mes, dia) {
		return anio + '-' + String(mes).padStart(2, '0') + '-' + String(dia).padStart(2, '0');
	}

	function fechaLegible(texto) {
		var t = formatoDia.format(aFecha(texto));
		return t.charAt(0).toUpperCase() + t.slice(1);
	}

	// Se compara año y mes como un solo número (2026 * 12 + 12) para saber si se puede avanzar o retroceder
	function claveMes(anio, mes) {
		return anio * 12 + mes;
	}

	// --- Navegación entre pasos ---

	function irA(paso) {
		document.querySelectorAll('.paso').forEach(function (s) {
			s.hidden = Number(s.dataset.paso) !== paso;
		});
		document.querySelectorAll('.paso-item').forEach(function (li) {
			var n = Number(li.dataset.paso);
			li.classList.toggle('actual', n === paso);
			li.classList.toggle('hecho', n < paso);
			if (n === paso) {
				li.setAttribute('aria-current', 'step');
			} else {
				li.removeAttribute('aria-current');
			}
		});
		window.scrollTo({ top: 0, behavior: 'smooth' });
	}

	document.querySelectorAll('[data-ir]').forEach(function (boton) {
		boton.addEventListener('click', function () {
			var paso = Number(boton.dataset.ir);
			if (paso === 2) {
				cargarMes();
			} else if (paso === 3) {
				cargarHoras();
			}
			irA(paso);
		});
	});

	// --- Paso 1: servicio ---

	function elegirServicio(boton) {
		estado.servicio = {
			id: boton.dataset.id,
			nombre: boton.dataset.nombre,
			duracion: boton.dataset.duracion,
			precio: boton.dataset.precio
		};
		campoServicio.value = estado.servicio.id;
		document.querySelectorAll('.opcion-servicio').forEach(function (b) {
			b.classList.toggle('elegida', b === boton);
		});
		document.getElementById('servicio-elegido').textContent =
			estado.servicio.nombre + ' · ' + estado.servicio.duracion + ' min · ' + estado.servicio.precio;
	}

	document.querySelectorAll('.opcion-servicio').forEach(function (boton) {
		boton.addEventListener('click', function () {
			elegirServicio(boton);
			// Se reinician el día y la hora porque dependen del servicio (su duración)
			campoFecha.value = '';
			campoHora.value = '';
			var hoy = aFecha(HOY);
			estado.anio = hoy.getFullYear();
			estado.mes = hoy.getMonth() + 1;
			cargarMes();
			irA(2);
		});
	});

	// --- Paso 2: calendario (HU-10) ---

	var MOTIVOS = {
		FUERA_DE_RANGO: 'Fuera de las fechas para reservar',
		DIA_NO_LABORABLE: 'No se trabaja este día',
		DIA_BLOQUEADO: 'Cerrado este día',
		SIN_ESPACIO: 'Ya no hay espacio'
	};

	var calendario = document.getElementById('calendario');
	var botonAnterior = document.getElementById('mes-anterior');
	var botonSiguiente = document.getElementById('mes-siguiente');

	botonAnterior.addEventListener('click', function () {
		cambiarMes(-1);
	});
	botonSiguiente.addEventListener('click', function () {
		cambiarMes(1);
	});

	function cambiarMes(delta) {
		var fecha = new Date(estado.anio, estado.mes - 1 + delta, 1);
		estado.anio = fecha.getFullYear();
		estado.mes = fecha.getMonth() + 1;
		cargarMes();
	}

	function mensaje(contenedor, texto) {
		contenedor.innerHTML = '';
		var p = document.createElement('p');
		p.className = 'text-secundario small text-center my-3 calendario-mensaje';
		p.textContent = texto;
		contenedor.appendChild(p);
	}

	function cargarMes() {
		if (!estado.servicio) {
			return;
		}
		var hoy = aFecha(HOY);
		var ultimo = aFecha(ULTIMO);
		var actual = claveMes(estado.anio, estado.mes);

		// Se pone en mayúscula solo la primera letra ("Diciembre de 2026"); text-capitalize cambiaba también el "de"
		var titulo = formatoMes.format(new Date(estado.anio, estado.mes - 1, 1));
		document.getElementById('titulo-mes').textContent = titulo.charAt(0).toUpperCase() + titulo.slice(1);
		// No se permite ir antes del mes actual ni después del último mes reservable
		botonAnterior.disabled = actual <= claveMes(hoy.getFullYear(), hoy.getMonth() + 1);
		botonSiguiente.disabled = actual >= claveMes(ultimo.getFullYear(), ultimo.getMonth() + 1);

		mensaje(calendario, 'Buscando días disponibles…');
		var url = API + '/mes?servicioId=' + encodeURIComponent(estado.servicio.id)
			+ '&anio=' + estado.anio + '&mes=' + estado.mes;

		fetch(url, { headers: { Accept: 'application/json' } })
			.then(function (r) {
				if (!r.ok) {
					throw new Error('HTTP ' + r.status);
				}
				return r.json();
			})
			.then(pintarMes)
			.catch(function () {
				mensaje(calendario, 'No se pudieron cargar los días. Revisa tu conexión e intenta de nuevo.');
			});
	}

	function pintarMes(dias) {
		calendario.innerHTML = '';
		// Se dejan huecos antes del día 1 para que caiga en su día de la semana (la semana empieza en lunes)
		var primerDia = new Date(estado.anio, estado.mes - 1, 1).getDay();
		var huecos = (primerDia + 6) % 7;
		for (var i = 0; i < huecos; i++) {
			calendario.appendChild(document.createElement('span'));
		}

		dias.forEach(function (dia) {
			var boton = document.createElement('button');
			boton.type = 'button';
			boton.className = 'dia';
			boton.textContent = String(Number(dia.fecha.slice(8)));
			boton.disabled = !dia.disponible;
			boton.setAttribute('aria-label', fechaLegible(dia.fecha)
				+ (dia.disponible ? ', con espacio' : ', ' + (MOTIVOS[dia.motivo] || 'sin espacio')));
			if (!dia.disponible) {
				boton.title = MOTIVOS[dia.motivo] || '';
			}
			if (dia.fecha === HOY) {
				boton.classList.add('dia-hoy');
			}
			if (dia.fecha === campoFecha.value) {
				boton.classList.add('elegido');
			}
			boton.addEventListener('click', function () {
				campoFecha.value = dia.fecha;
				campoHora.value = '';
				cargarHoras();
				irA(3);
			});
			calendario.appendChild(boton);
		});
	}

	// --- Paso 3: horas ---

	var contenedorHoras = document.getElementById('horas');

	function cargarHoras() {
		if (!estado.servicio || !campoFecha.value) {
			return;
		}
		document.getElementById('dia-elegido').textContent =
			fechaLegible(campoFecha.value) + ' · ' + estado.servicio.nombre;
		mensaje(contenedorHoras, 'Buscando horarios…');

		var url = API + '?servicioId=' + encodeURIComponent(estado.servicio.id)
			+ '&fecha=' + encodeURIComponent(campoFecha.value);
		fetch(url, { headers: { Accept: 'application/json' } })
			.then(function (r) {
				if (!r.ok) {
					throw new Error('HTTP ' + r.status);
				}
				return r.json();
			})
			.then(function (datos) {
				pintarHoras(datos.horarios);
			})
			.catch(function () {
				mensaje(contenedorHoras, 'No se pudieron cargar los horarios. Revisa tu conexión e intenta de nuevo.');
			});
	}

	function pintarHoras(horarios) {
		contenedorHoras.innerHTML = '';
		if (horarios.length === 0) {
			mensaje(contenedorHoras, 'Ya no quedan horarios este día. Elige otro, por favor.');
			return;
		}
		// Se agrupan en mañana y tarde para que la lista sea fácil de recorrer en el celular
		var grupos = [
			{ titulo: 'Mañana', horas: horarios.filter(function (h) { return h < '12:00'; }) },
			{ titulo: 'Tarde', horas: horarios.filter(function (h) { return h >= '12:00'; }) }
		];
		grupos.forEach(function (grupo) {
			if (grupo.horas.length === 0) {
				return;
			}
			var titulo = document.createElement('div');
			titulo.className = 'small fw-semibold text-secundario mb-2 mt-3';
			titulo.textContent = grupo.titulo;
			contenedorHoras.appendChild(titulo);

			var lista = document.createElement('div');
			lista.className = 'horas-grid';
			grupo.horas.forEach(function (hora) {
				var boton = document.createElement('button');
				boton.type = 'button';
				boton.className = 'chip-hora';
				boton.textContent = hora;
				boton.addEventListener('click', function () {
					campoHora.value = hora;
					pintarResumen();
					irA(4);
					document.getElementById('nombre').focus({ preventScroll: true });
				});
				lista.appendChild(boton);
			});
			contenedorHoras.appendChild(lista);
		});
	}

	// --- Paso 4: resumen y datos ---

	function filaResumen(icono, texto) {
		var fila = document.createElement('div');
		fila.className = 'd-flex align-items-center gap-2 py-1';
		var i = document.createElement('i');
		i.className = 'bi ' + icono + ' text-primario';
		var span = document.createElement('span');
		span.textContent = texto;
		fila.appendChild(i);
		fila.appendChild(span);
		return fila;
	}

	function pintarResumen() {
		var resumen = document.getElementById('resumen');
		resumen.innerHTML = '';
		resumen.appendChild(filaResumen('bi-scissors', estado.servicio.nombre + ' · ' + estado.servicio.precio));
		resumen.appendChild(filaResumen('bi-calendar-event', fechaLegible(campoFecha.value)));
		resumen.appendChild(filaResumen('bi-clock', campoHora.value + ' (' + estado.servicio.duracion + ' min)'));
	}

	// --- Estado inicial ---
	// Se retoma el paso que corresponde según lo que ya venga lleno (catálogo, horario ocupado o errores)

	function iniciar() {
		var boton = campoServicio.value
			? document.querySelector('.opcion-servicio[data-id="' + campoServicio.value + '"]')
			: null;
		if (!boton) {
			irA(1);
			return;
		}
		elegirServicio(boton);
		var base = aFecha(campoFecha.value || HOY);
		estado.anio = base.getFullYear();
		estado.mes = base.getMonth() + 1;

		if (HAY_ERRORES && campoFecha.value && campoHora.value) {
			pintarResumen();
			irA(4);
		} else if (campoFecha.value) {
			cargarHoras();
			irA(3);
		} else {
			cargarMes();
			irA(2);
		}
	}

	iniciar();
})();
