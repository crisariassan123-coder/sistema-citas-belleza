package com.cristianarias.salon.foto;

import java.io.IOException;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cristianarias.salon.servicio.ServicioService;

/**
 * Pantalla del panel para subir y ordenar las fotos (HU-18).
 * La ruta /admin/** ya está protegida por SecurityConfig con el rol ADMIN.
 */
@Controller
@RequestMapping("/admin/fotos")
public class AdminFotoController {

	private static final String REGRESAR = "redirect:/admin/fotos";

	private final FotoService fotoService;
	private final ServicioService servicioService;

	public AdminFotoController(FotoService fotoService, ServicioService servicioService) {
		this.fotoService = fotoService;
		this.servicioService = servicioService;
	}

	@GetMapping
	public String fotos(Model model) {
		model.addAttribute("portada", fotoService.portada().orElse(null));
		model.addAttribute("servicios", servicioService.listarTodos());
		model.addAttribute("galerias", fotoService.galerias());
		model.addAttribute("maximo", FotoService.MAXIMO_POR_SERVICIO);
		return "admin/fotos";
	}

	@PostMapping("/portada")
	public String subirPortada(@RequestParam("archivo") MultipartFile archivo, RedirectAttributes redirect)
			throws IOException {
		try {
			fotoService.subirPortada(archivo.getBytes());
			redirect.addFlashAttribute("mensaje", "Se actualizó la foto de portada.");
		} catch (ImagenNoValidaException e) {
			redirect.addFlashAttribute("error", e.getMessage());
		}
		return REGRESAR;
	}

	@PostMapping("/portada/eliminar")
	public String eliminarPortada(RedirectAttributes redirect) {
		fotoService.eliminarPortada();
		redirect.addFlashAttribute("mensaje", "Se quitó la foto de portada; el inicio vuelve a mostrar la ilustración.");
		return REGRESAR;
	}

	// Se regresa a la tarjeta del servicio (#servicio-{id}) para no perder el lugar en la página
	@PostMapping("/servicios/{servicioId}")
	public String subirDeServicio(@PathVariable long servicioId, @RequestParam("archivo") MultipartFile archivo,
			RedirectAttributes redirect) throws IOException {
		try {
			fotoService.subirDeServicio(servicioId, archivo.getBytes());
			redirect.addFlashAttribute("mensaje", "Se agregó la foto.");
		} catch (ImagenNoValidaException e) {
			redirect.addFlashAttribute("error", e.getMessage());
		}
		return REGRESAR + "#servicio-" + servicioId;
	}

	@PostMapping("/{id}/principal")
	public String hacerPrincipal(@PathVariable long id, @RequestParam long servicioId, RedirectAttributes redirect) {
		fotoService.hacerPrincipal(id);
		redirect.addFlashAttribute("mensaje", "Esa foto ahora es la principal del servicio.");
		return REGRESAR + "#servicio-" + servicioId;
	}

	@PostMapping("/{id}/eliminar")
	public String eliminar(@PathVariable long id, @RequestParam long servicioId, RedirectAttributes redirect) {
		fotoService.eliminar(id);
		redirect.addFlashAttribute("mensaje", "Se eliminó la foto.");
		return REGRESAR + "#servicio-" + servicioId;
	}
}
