package com.cristianarias.salon.cita;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Un día dentro de la vista semanal de la agenda (HU-14).
 */
public record DiaSemana(LocalDate fecha, boolean esHoy, List<CitaAgenda> citas) {

	private static final Locale ES = Locale.forLanguageTag("es-MX");
	private static final DateTimeFormatter NOMBRE = DateTimeFormatter.ofPattern("EEEE", ES);
	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("d MMM", ES);

	public String getNombre() {
		String texto = NOMBRE.format(fecha);
		return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
	}

	public String getFechaCorta() {
		return FECHA.format(fecha);
	}

	// En la semana no se muestran las citas canceladas (HU-19)
	public List<CitaAgenda> getVisibles() {
		return citas.stream().filter(c -> c.estado() != EstadoCita.CANCELADA).toList();
	}

	// Se cuentan solo las citas que ocupan la agenda
	public long getActivas() {
		return citas.stream().filter(c -> c.estado().isActiva()).count();
	}
}
