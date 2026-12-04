package com.cristianarias.salon.cita;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Agenda de la dueña en el panel (HU-14, HU-15, HU-16, HU-19).
 * La ruta /admin/** ya está protegida por SecurityConfig con el rol ADMIN.
 */
@Controller
@RequestMapping("/admin/agenda")
public class AdminAgendaController {

	private static final Locale ES = Locale.forLanguageTag("es-MX");
	private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("d 'de' MMMM", ES);
	private static final DateTimeFormatter DIA_MES_ANIO = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ES);

	private final AgendaService agendaService;

	public AdminAgendaController(AgendaService agendaService) {
		this.agendaService = agendaService;
	}

	// Vista del día; sin fecha se muestra hoy. Ejemplo: /admin/agenda?fecha=2026-12-02
	// Las citas canceladas se ocultan salvo que se pida canceladas=true (HU-19)
	@GetMapping
	public String dia(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
			@RequestParam(defaultValue = "false") boolean canceladas, Model model) {
		LocalDate dia = fecha != null ? fecha : agendaService.hoy();
		model.addAttribute("dia", agendaService.dia(dia, canceladas));
		return "admin/agenda/dia";
	}

	// Vista de la semana (lunes a domingo) que contiene la fecha indicada
	@GetMapping("/semana")
	public String semana(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
			Model model) {
		LocalDate referencia = fecha != null ? fecha : agendaService.hoy();
		List<DiaSemana> dias = agendaService.semana(referencia);
		model.addAttribute("dias", dias);
		LocalDate lunes = dias.getFirst().fecha();
		model.addAttribute("rango", DIA_MES.format(lunes) + " al " + DIA_MES_ANIO.format(lunes.plusDays(6)));
		model.addAttribute("semanaAnterior", lunes.minusWeeks(1));
		model.addAttribute("semanaSiguiente", lunes.plusWeeks(1));
		model.addAttribute("totalActivas", dias.stream().mapToLong(DiaSemana::getActivas).sum());
		return "admin/agenda/semana";
	}

	// Cambio de estado (HU-15); se regresa al mismo día de la agenda
	@PostMapping("/citas/{id}/estado")
	public String cambiarEstado(@PathVariable Long id, @RequestParam EstadoCita estado,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
			@RequestParam(defaultValue = "false") boolean canceladas, RedirectAttributes redirect) {
		try {
			CitaAgenda cita = agendaService.cambiarEstado(id, estado);
			redirect.addFlashAttribute("mensaje", mensaje(cita));
		} catch (TransicionNoPermitidaException e) {
			redirect.addFlashAttribute("error", e.getMessage());
		}
		return regresarAlDia(fecha, canceladas, redirect);
	}

	// Eliminación de una cita cancelada (HU-19); se regresa al mismo día con el mismo filtro
	@PostMapping("/citas/{id}/eliminar")
	public String eliminar(@PathVariable Long id,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
			@RequestParam(defaultValue = "false") boolean canceladas, RedirectAttributes redirect) {
		try {
			CitaAgenda cita = agendaService.eliminar(id);
			redirect.addFlashAttribute("mensaje",
					"Se eliminó la cita cancelada de " + cita.clienta() + " (" + cita.horaInicio() + ").");
		} catch (CitaNoEliminableException e) {
			redirect.addFlashAttribute("error", e.getMessage());
		}
		return regresarAlDia(fecha, canceladas, redirect);
	}

	private static String regresarAlDia(LocalDate fecha, boolean canceladas, RedirectAttributes redirect) {
		// Se manda la fecha como texto ISO (yyyy-MM-dd); si se pasa el LocalDate, Spring lo
		// convierte con el formato corto del sistema (12/2/26) y la agenda no lo puede leer
		redirect.addAttribute("fecha", fecha.toString());
		if (canceladas) {
			redirect.addAttribute("canceladas", "true");
		}
		return "redirect:/admin/agenda";
	}

	private static String mensaje(CitaAgenda cita) {
		String quien = cita.clienta() + " (" + cita.horaInicio() + ")";
		return switch (cita.estado()) {
			case CONFIRMADA -> "Se confirmó la cita de " + quien + ".";
			case COMPLETADA -> "Se marcó como completada la cita de " + quien + ".";
			case CANCELADA -> "Se canceló la cita de " + quien + ". El horario quedó libre.";
			case PENDIENTE -> "La cita de " + quien + " quedó pendiente.";
		};
	}
}
