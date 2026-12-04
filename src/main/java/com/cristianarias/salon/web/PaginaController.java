package com.cristianarias.salon.web;

import java.security.Principal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.cristianarias.salon.configuracion.ConfiguracionRepository;
import com.cristianarias.salon.foto.FotoService;
import com.cristianarias.salon.horario.HorarioSemanal;
import com.cristianarias.salon.horario.HorarioService;
import com.cristianarias.salon.servicio.ServicioService;

/**
 * Rutas de las páginas principales del sitio público y del panel.
 */
@Controller
public class PaginaController {

	// Se limita el número de servicios que se destacan en la página de inicio
	private static final int SERVICIOS_DESTACADOS = 3;

	// Fecha de la versión vigente del aviso de privacidad; se actualiza cuando cambie su contenido
	private static final String FECHA_AVISO = "2 de diciembre de 2026";

	private final ServicioService servicioService;
	private final HorarioService horarioService;
	private final ConfiguracionRepository configuracionRepository;
	private final FotoService fotoService;
	private final Clock clock;

	public PaginaController(ServicioService servicioService, HorarioService horarioService,
			ConfiguracionRepository configuracionRepository, FotoService fotoService, Clock clock) {
		this.servicioService = servicioService;
		this.horarioService = horarioService;
		this.configuracionRepository = configuracionRepository;
		this.fotoService = fotoService;
		this.clock = clock;
	}

	// Página de inicio (HU-13): portada, cómo reservar, servicios, horario y ubicación
	@GetMapping("/")
	public String inicio(Model model) {
		model.addAttribute("servicios", servicioService.listarActivos().stream()
				.limit(SERVICIOS_DESTACADOS)
				.toList());

		// Se toma el día de hoy en la zona del salón para resaltarlo en el horario
		DayOfWeek hoy = LocalDate.now(clock).getDayOfWeek();
		List<HorarioSemanal> semana = horarioService.obtenerSemana();
		model.addAttribute("horario", HorarioResumido.agrupar(semana, hoy));
		model.addAttribute("horarioHoy", HorarioResumido.textoDeHoy(semana, hoy));
		model.addAttribute("salon", InfoSalon.desde(configuracionRepository.obtener()));
		// Fotos (HU-18): portada del salón y galerías de los servicios; sin portada se usa la ilustración
		model.addAttribute("portada", fotoService.portada().orElse(null));
		model.addAttribute("galerias", fotoService.galerias());
		return "index";
	}

	// Se muestra el catálogo completo de servicios activos (HU-04)
	@GetMapping("/servicios")
	public String servicios(Model model) {
		model.addAttribute("servicios", servicioService.listarActivos());
		model.addAttribute("salon", InfoSalon.desde(configuracionRepository.obtener()));
		model.addAttribute("galerias", fotoService.galerias());
		return "servicios";
	}

	// Aviso de privacidad: se muestra con los datos del salón configurados por la dueña
	@GetMapping("/aviso-de-privacidad")
	public String avisoDePrivacidad(Model model) {
		model.addAttribute("salon", InfoSalon.desde(configuracionRepository.obtener()));
		model.addAttribute("actualizacion", FECHA_AVISO);
		return "aviso-privacidad";
	}

	@GetMapping("/login")
	public String login() {
		return "login";
	}

	@GetMapping("/admin")
	public String panel(Principal principal, Model model) {
		// Se muestra el usuario que inició sesión
		model.addAttribute("usuario", principal.getName());
		return "admin/panel";
	}
}
