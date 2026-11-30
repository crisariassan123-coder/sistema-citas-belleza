package com.cristianarias.salon.cita;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cristianarias.salon.disponibilidad.DisponibilidadService;
import com.cristianarias.salon.servicio.ServicioService;

import jakarta.validation.Valid;

/**
 * Flujo público de reserva por pasos (HU-10, HU-11) y su confirmación (HU-12).
 * Los pasos de servicio, día y hora se resuelven en el navegador con la API de disponibilidad;
 * al final se envía un solo formulario con todos los datos.
 */
@Controller
@RequestMapping("/reservar")
public class ReservaController {

	private static final String VISTA = "reservar";

	private final ReservaService reservaService;
	private final ServicioService servicioService;
	private final DisponibilidadService disponibilidadService;

	public ReservaController(ReservaService reservaService, ServicioService servicioService,
			DisponibilidadService disponibilidadService) {
		this.reservaService = reservaService;
		this.servicioService = servicioService;
		this.disponibilidadService = disponibilidadService;
	}

	// Se puede llegar con un servicio ya elegido desde el catálogo: /reservar?servicioId=3
	@GetMapping
	public String ver(@RequestParam(required = false) Long servicioId, Model model) {
		// Si se regresa de un horario ocupado, el formulario llega como atributo flash y se conserva
		if (!model.containsAttribute("form")) {
			ReservaForm form = new ReservaForm();
			form.setServicioId(servicioId);
			model.addAttribute("form", form);
		}
		return mostrar(model);
	}

	@PostMapping
	public String reservar(@Valid @ModelAttribute("form") ReservaForm form, BindingResult resultado, Model model,
			RedirectAttributes redirect) {
		if (resultado.hasErrors()) {
			return mostrar(model);
		}
		try {
			CitaConfirmada cita = reservaService.reservar(form);
			// Se usa un atributo flash: la confirmación se ve una sola vez y no expone un id en la URL
			redirect.addFlashAttribute("cita", cita);
			return "redirect:/reservar/confirmada";
		} catch (HorarioNoDisponibleException e) {
			// Se regresa al paso de la hora conservando lo que la clienta ya había llenado
			form.setHora(null);
			redirect.addFlashAttribute("form", form);
			redirect.addFlashAttribute("error", e.getMessage());
			return "redirect:/reservar";
		}
	}

	@GetMapping("/confirmada")
	public String confirmada(Model model) {
		// Si se recarga la página o se entra directo, ya no hay cita que mostrar
		if (!model.containsAttribute("cita")) {
			return "redirect:/";
		}
		return "reserva-confirmada";
	}

	private String mostrar(Model model) {
		model.addAttribute("servicios", servicioService.listarActivos());
		model.addAttribute("hoy", disponibilidadService.hoy());
		model.addAttribute("ultimoDia", disponibilidadService.ultimoDiaReservable());
		return VISTA;
	}
}
