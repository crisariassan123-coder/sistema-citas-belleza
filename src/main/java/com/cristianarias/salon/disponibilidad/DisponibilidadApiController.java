package com.cristianarias.salon.disponibilidad;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * API pública que consulta el sitio de la clienta para pintar el calendario y las horas libres.
 * Es pública porque SecurityConfig solo protege /admin/**.
 */
@RestController
@RequestMapping("/api/disponibilidad")
public class DisponibilidadApiController {

	private final DisponibilidadService disponibilidadService;

	public DisponibilidadApiController(DisponibilidadService disponibilidadService) {
		this.disponibilidadService = disponibilidadService;
	}

	// Horas libres de un día (HU-09). Ejemplo: GET /api/disponibilidad?servicioId=3&fecha=2026-12-02
	// Si falta un parámetro o la fecha no es válida, Spring responde 400 automáticamente
	@GetMapping
	public Disponibilidad consultar(@RequestParam Long servicioId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
		return disponibilidadService.consultar(servicioId, fecha);
	}

	// Resumen de un mes para el calendario (HU-10). Ejemplo: GET /api/disponibilidad/mes?servicioId=3&anio=2026&mes=12
	@GetMapping("/mes")
	public List<DiaCalendario> consultarMes(@RequestParam Long servicioId, @RequestParam int anio,
			@RequestParam int mes) {
		YearMonth periodo;
		try {
			periodo = YearMonth.of(anio, mes);
		} catch (DateTimeException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mes inválido");
		}
		return disponibilidadService.consultarMes(servicioId, periodo);
	}
}
