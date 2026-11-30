package com.cristianarias.salon.disponibilidad;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cristianarias.salon.bloqueo.Bloqueo;
import com.cristianarias.salon.bloqueo.BloqueoService;
import com.cristianarias.salon.configuracion.Configuracion;
import com.cristianarias.salon.configuracion.ConfiguracionRepository;
import com.cristianarias.salon.horario.HorarioSemanal;
import com.cristianarias.salon.horario.HorarioSemanalRepository;
import com.cristianarias.salon.servicio.Servicio;
import com.cristianarias.salon.servicio.ServicioNoEncontradoException;
import com.cristianarias.salon.servicio.ServicioService;

/**
 * Calcula los horarios que una clienta puede reservar para un servicio en una fecha (HU-09)
 * y el resumen de un mes para el calendario (HU-10).
 * Reúne los datos de la BD y delega el cálculo a CalculadoraHorarios.
 */
@Service
@Transactional(readOnly = true)
public class DisponibilidadService {

	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

	private final ServicioService servicioService;
	private final HorarioSemanalRepository horarioRepository;
	private final BloqueoService bloqueoService;
	private final CitasOcupadasRepository citasOcupadas;
	private final ConfiguracionRepository configuracionRepository;
	private final Clock clock;

	public DisponibilidadService(ServicioService servicioService, HorarioSemanalRepository horarioRepository,
			BloqueoService bloqueoService, CitasOcupadasRepository citasOcupadas,
			ConfiguracionRepository configuracionRepository, Clock clock) {
		this.servicioService = servicioService;
		this.horarioRepository = horarioRepository;
		this.bloqueoService = bloqueoService;
		this.citasOcupadas = citasOcupadas;
		this.configuracionRepository = configuracionRepository;
		this.clock = clock;
	}

	// Se trata un servicio desactivado como inexistente: la clienta no puede reservarlo
	public Servicio obtenerServicioReservable(Long servicioId) {
		Servicio servicio = servicioService.obtener(servicioId);
		if (!servicio.isActivo()) {
			throw new ServicioNoEncontradoException(servicioId);
		}
		return servicio;
	}

	public Disponibilidad consultar(Long servicioId, LocalDate fecha) {
		Servicio servicio = obtenerServicioReservable(servicioId);
		return calcular(servicio, configuracionRepository.obtener(), LocalDateTime.now(clock), fecha);
	}

	// Se resume cada día del mes en "disponible o no" y su motivo, para pintar el calendario (HU-10).
	// El servicio, la configuración y la hora actual se leen una sola vez para todo el mes
	public List<DiaCalendario> consultarMes(Long servicioId, YearMonth mes) {
		Servicio servicio = obtenerServicioReservable(servicioId);
		Configuracion config = configuracionRepository.obtener();
		LocalDateTime ahora = LocalDateTime.now(clock);

		List<DiaCalendario> dias = new ArrayList<>();
		for (int dia = 1; dia <= mes.lengthOfMonth(); dia++) {
			Disponibilidad disponibilidad = calcular(servicio, config, ahora, mes.atDay(dia));
			dias.add(new DiaCalendario(disponibilidad.fecha(), !disponibilidad.horarios().isEmpty(),
					disponibilidad.motivo()));
		}
		return dias;
	}

	public LocalDate hoy() {
		return LocalDate.now(clock);
	}

	public LocalDate ultimoDiaReservable() {
		return hoy().plusDays(configuracionRepository.obtener().getDiasMaxReserva());
	}

	private Disponibilidad calcular(Servicio servicio, Configuracion config, LocalDateTime ahora, LocalDate fecha) {
		Long servicioId = servicio.getId();
		int duracion = servicio.getDuracionMin();

		// 1. Se valida que la fecha esté dentro de la ventana de reserva (RN-06).
		//    Se revisa antes que nada para no consultar la BD en días fuera de rango
		LocalDate hoy = ahora.toLocalDate();
		if (fecha.isBefore(hoy) || fecha.isAfter(hoy.plusDays(config.getDiasMaxReserva()))) {
			return Disponibilidad.sinHorarios(fecha, servicioId, duracion, MotivoSinHorarios.FUERA_DE_RANGO);
		}

		// 2. Se revisa que la dueña trabaje ese día de la semana
		HorarioSemanal horario = horarioRepository.findByDiaSemana(fecha.getDayOfWeek().getValue())
				.orElseThrow(() -> new IllegalStateException("Falta el horario del día " + fecha.getDayOfWeek()));
		if (!horario.isLaborable()) {
			return Disponibilidad.sinHorarios(fecha, servicioId, duracion, MotivoSinHorarios.DIA_NO_LABORABLE);
		}

		// 3. Se revisan los bloqueos: uno de día completo cierra el día; los de horas se suman a lo ocupado
		List<Intervalo> ocupados = new ArrayList<>();
		for (Bloqueo bloqueo : bloqueoService.bloqueosDelDia(fecha)) {
			if (bloqueo.isTodoElDia()) {
				return Disponibilidad.sinHorarios(fecha, servicioId, duracion, MotivoSinHorarios.DIA_BLOQUEADO);
			}
			ocupados.add(new Intervalo(bloqueo.getHoraInicio(), bloqueo.getHoraFin()));
		}

		// 4. Se agregan las citas activas del día (RN-04)
		ocupados.addAll(citasOcupadas.buscarPorFecha(fecha));

		// 5. Se calcula la hora más temprana permitida por la anticipación mínima (RN-05)
		LocalDateTime limite = ahora.plusHours(config.getAnticipacionMinHoras());
		if (limite.toLocalDate().isAfter(fecha)) {
			return Disponibilidad.sinHorarios(fecha, servicioId, duracion, MotivoSinHorarios.SIN_ESPACIO);
		}
		LocalTime minimoInicio = limite.toLocalDate().equals(fecha) ? limite.toLocalTime() : null;

		// 6. Se calculan los horarios libres
		List<String> horarios = CalculadoraHorarios
				.calcular(horario.getHoraInicio(), horario.getHoraFin(), duracion, config.getIntervaloMin(),
						ocupados, minimoInicio)
				.stream().map(HORA::format).toList();

		return new Disponibilidad(fecha, servicioId, duracion, horarios,
				horarios.isEmpty() ? MotivoSinHorarios.SIN_ESPACIO : null);
	}
}
