package com.cristianarias.salon.configuracion;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

/**
 * Pantalla del panel para configurar los datos del salón (HU-17).
 */
@Controller
@RequestMapping("/admin/configuracion")
public class AdminConfiguracionController {

	private static final String VISTA = "admin/configuracion";

	private final ConfiguracionService configuracionService;

	public AdminConfiguracionController(ConfiguracionService configuracionService) {
		this.configuracionService = configuracionService;
	}

	@GetMapping
	public String ver(Model model) {
		model.addAttribute("form", ConfiguracionForm.desde(configuracionService.obtener()));
		return VISTA;
	}

	@PostMapping
	public String guardar(@Valid @ModelAttribute("form") ConfiguracionForm form, BindingResult resultado,
			RedirectAttributes redirect) {
		if (resultado.hasErrors()) {
			return VISTA;
		}
		configuracionService.guardar(form);
		redirect.addFlashAttribute("mensaje", "Se guardaron los datos del salón. Ya se ven en tu sitio.");
		return "redirect:/admin/configuracion";
	}
}
