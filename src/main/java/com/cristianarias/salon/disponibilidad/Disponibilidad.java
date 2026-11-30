package com.cristianarias.salon.disponibilidad;

import java.time.LocalDate;
import java.util.List;

/**
 * Respuesta del endpoint de disponibilidad. Se convierte a JSON tal cual, por ejemplo:
 * { "fecha": "2026-12-02", "servicioId": 3, "duracionMin": 60, "horarios": ["10:00", "10:15"], "motivo": null }
 *
 * @param horarios horas de inicio libres en formato HH:mm
 * @param motivo   razón por la que no hay horarios; null cuando sí los hay
 */
public record Disponibilidad(LocalDate fecha, Long servicioId, int duracionMin, List<String> horarios,
		MotivoSinHorarios motivo) {

	static Disponibilidad sinHorarios(LocalDate fecha, Long servicioId, int duracionMin, MotivoSinHorarios motivo) {
		return new Disponibilidad(fecha, servicioId, duracionMin, List.of(), motivo);
	}
}
