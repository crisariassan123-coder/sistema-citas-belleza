package com.cristianarias.salon.disponibilidad;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API pública que consulta el sitio de la clienta para pintar las horas libres (HU-09).
 * Ejemplo: GET /api/disponibilidad?servicioId=3&fecha=2026-12-02
 * Es pública porque SecurityConfig solo protege /admin/**.
 */
@RestController
@RequestMapping("/api/disponibilidad")
public class DisponibilidadApiController {

	private final DisponibilidadService disponibilidadService;

	public DisponibilidadApiController(DisponibilidadService disponibilidadService) {
		this.disponibilidadService = disponibilidadService;
	}

	// Si falta un parámetro o la fecha no es válida, Spring responde 400 automáticamente
	@GetMapping
	public Disponibilidad consultar(@RequestParam Long servicioId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
		return disponibilidadService.consultar(servicioId, fecha);
	}
}
