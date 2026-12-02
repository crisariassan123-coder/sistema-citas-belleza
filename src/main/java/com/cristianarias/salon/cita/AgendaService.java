package com.cristianarias.salon.cita;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cristianarias.salon.bloqueo.Bloqueo;
import com.cristianarias.salon.bloqueo.BloqueoService;
import com.cristianarias.salon.configuracion.ConfiguracionRepository;

/**
 * Agenda de la dueña: citas por día y por semana (HU-14), cambios de estado (HU-15)
 * y eliminación de citas canceladas (HU-19).
 */
@Service
@Transactional(readOnly = true)
public class AgendaService {

	private final CitaRepository citaRepository;
	private final ClientaRepository clientaRepository;
	private final BloqueoService bloqueoService;
	private final ConfiguracionRepository configuracionRepository;
	private final Clock clock;

	public AgendaService(CitaRepository citaRepository, ClientaRepository clientaRepository,
			BloqueoService bloqueoService, ConfiguracionRepository configuracionRepository, Clock clock) {
		this.citaRepository = citaRepository;
		this.clientaRepository = clientaRepository;
		this.bloqueoService = bloqueoService;
		this.configuracionRepository = configuracionRepository;
		this.clock = clock;
	}

	public LocalDate hoy() {
		return LocalDate.now(clock);
	}

	/**
	 * Resumen de un día: citas en orden de hora, bloqueos y totales.
	 * El ingreso estimado suma las citas que no están canceladas.
	 * Las canceladas se incluyen en el resumen; la vista decide si mostrarlas (HU-19).
	 */
	public AgendaDia dia(LocalDate fecha, boolean mostrarCanceladas) {
		List<CitaAgenda> citas = convertir(citaRepository.buscarEntre(fecha, fecha));
		List<Bloqueo> bloqueos = bloqueoService.bloqueosDelDia(fecha);
		long activas = citas.stream().filter(c -> c.estado().isActiva()).count();
		BigDecimal ingreso = citas.stream()
				.filter(c -> c.estado() != EstadoCita.CANCELADA)
				.map(CitaAgenda::precioValor)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new AgendaDia(fecha, fecha.equals(hoy()), citas, bloqueos, activas, ingreso, mostrarCanceladas);
	}

	/**
	 * Semana de lunes a domingo que contiene la fecha indicada, con las citas de cada día.
	 */
	public List<DiaSemana> semana(LocalDate fecha) {
		LocalDate lunes = fecha.with(DayOfWeek.MONDAY);
		LocalDate domingo = lunes.plusDays(6);
		Map<LocalDate, List<CitaAgenda>> porDia = convertir(citaRepository.buscarEntre(lunes, domingo)).stream()
				.collect(Collectors.groupingBy(CitaAgenda::fecha));

		LocalDate hoy = hoy();
		List<DiaSemana> dias = new ArrayList<>();
		for (int i = 0; i < 7; i++) {
			LocalDate dia = lunes.plusDays(i);
			dias.add(new DiaSemana(dia, dia.equals(hoy), porDia.getOrDefault(dia, List.of())));
		}
		return dias;
	}

	// Se cambia el estado respetando RN-12; la entidad valida la transición
	@Transactional
	public CitaAgenda cambiarEstado(Long id, EstadoCita nuevo) {
		Cita cita = citaRepository.findById(id).orElseThrow(() -> new CitaNoEncontradaException(id));
		cita.cambiarEstado(nuevo);
		return CitaAgenda.desde(cita, configuracionRepository.obtener().getNombreSalon());
	}

	/**
	 * Se elimina una cita cancelada (HU-19). Si la clienta ya no tiene otras citas, también se borran
	 * sus datos, lo que permite atender una solicitud de cancelación ARCO del aviso de privacidad.
	 * Se regresan los datos de la cita para armar el mensaje de confirmación.
	 */
	@Transactional
	public CitaAgenda eliminar(Long id) {
		Cita cita = citaRepository.findById(id).orElseThrow(() -> new CitaNoEncontradaException(id));
		if (!cita.getEstado().isEliminable()) {
			throw new CitaNoEliminableException(cita.getEstado());
		}
		CitaAgenda datos = CitaAgenda.desde(cita, configuracionRepository.obtener().getNombreSalon());
		Clienta clienta = cita.getClienta();

		citaRepository.delete(cita);
		// Se fuerza el borrado antes de consultar, así la cita eliminada ya no cuenta como "otra cita"
		citaRepository.flush();
		if (!citaRepository.existsByClientaId(clienta.getId())) {
			clientaRepository.delete(clienta);
		}
		return datos;
	}

	private List<CitaAgenda> convertir(List<Cita> citas) {
		String salon = configuracionRepository.obtener().getNombreSalon();
		return citas.stream().map(c -> CitaAgenda.desde(c, salon)).toList();
	}
}
