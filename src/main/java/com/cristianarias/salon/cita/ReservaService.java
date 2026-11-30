package com.cristianarias.salon.cita;

import java.time.format.DateTimeFormatter;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cristianarias.salon.configuracion.Configuracion;
import com.cristianarias.salon.configuracion.ConfiguracionRepository;
import com.cristianarias.salon.disponibilidad.Disponibilidad;
import com.cristianarias.salon.disponibilidad.DisponibilidadService;
import com.cristianarias.salon.servicio.Servicio;

/**
 * Registra la cita que agenda una clienta desde el sitio público (HU-11).
 */
@Service
public class ReservaService {

	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

	private final DisponibilidadService disponibilidadService;
	private final ClientaRepository clientaRepository;
	private final CitaRepository citaRepository;
	private final ConfiguracionRepository configuracionRepository;

	public ReservaService(DisponibilidadService disponibilidadService, ClientaRepository clientaRepository,
			CitaRepository citaRepository, ConfiguracionRepository configuracionRepository) {
		this.disponibilidadService = disponibilidadService;
		this.clientaRepository = clientaRepository;
		this.citaRepository = citaRepository;
		this.configuracionRepository = configuracionRepository;
	}

	@Transactional
	public CitaConfirmada reservar(ReservaForm form) {
		Servicio servicio = disponibilidadService.obtenerServicioReservable(form.getServicioId());

		// 1. Se vuelve a calcular la disponibilidad en el servidor (RN-13): no se confía en lo que
		//    mostró la pantalla, porque otra clienta pudo tomar el horario mientras se llenaban los datos
		Disponibilidad disponibilidad = disponibilidadService.consultar(servicio.getId(), form.getFecha());
		if (!disponibilidad.horarios().contains(HORA.format(form.getHora()))) {
			throw new HorarioNoDisponibleException();
		}

		// 2. Se reutiliza la clienta si su teléfono ya existe; si no, se registra (RN-11)
		Clienta clienta = clientaRepository.findByTelefono(form.getTelefono())
				.orElseGet(() -> clientaRepository.save(new Clienta(form.getNombre().strip(), form.getTelefono())));

		// 3. Se guarda la cita con el precio vigente del servicio (RN-08).
		//    saveAndFlush envía el INSERT en este momento: si dos reservas llegan al mismo tiempo,
		//    la restricción citas_sin_empalmes de PostgreSQL rechaza la segunda (RNF-06)
		Cita cita;
		try {
			cita = citaRepository.saveAndFlush(new Cita(clienta, servicio, form.getFecha(), form.getHora()));
		} catch (DataIntegrityViolationException e) {
			throw new HorarioNoDisponibleException();
		}

		Configuracion config = configuracionRepository.obtener();
		return CitaConfirmada.desde(cita, config.getNombreSalon(), config.getWhatsapp());
	}
}
