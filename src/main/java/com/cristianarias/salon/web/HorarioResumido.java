package com.cristianarias.salon.web;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.cristianarias.salon.horario.HorarioSemanal;

/**
 * Renglón del horario que se muestra en la página de inicio (HU-13).
 * Los días seguidos con el mismo horario se agrupan: "Lunes a viernes · 10:00 – 19:00".
 *
 * @param dias       texto de los días, por ejemplo "Lunes a viernes"
 * @param horas      "10:00 – 19:00" o "Cerrado"
 * @param abierto    false si esos días no se trabaja
 * @param incluyeHoy true si el grupo contiene el día de hoy, para resaltarlo
 */
public record HorarioResumido(String dias, String horas, boolean abierto, boolean incluyeHoy) {

	private static final String[] NOMBRES = { "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo" };
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

	/**
	 * Se recorren los 7 días en orden y se juntan los consecutivos que tienen el mismo horario.
	 *
	 * @param semana los 7 registros de horario_semanal ordenados de lunes a domingo
	 * @param hoy    día de la semana actual en la zona del salón
	 */
	public static List<HorarioResumido> agrupar(List<HorarioSemanal> semana, DayOfWeek hoy) {
		List<HorarioResumido> resultado = new ArrayList<>();
		int i = 0;
		while (i < semana.size()) {
			HorarioSemanal primero = semana.get(i);
			int j = i;
			// Se avanza mientras el día siguiente tenga exactamente el mismo horario
			while (j + 1 < semana.size() && mismoHorario(primero, semana.get(j + 1))) {
				j++;
			}
			int diaInicio = primero.getDiaSemana();
			int diaFin = semana.get(j).getDiaSemana();
			boolean incluyeHoy = hoy.getValue() >= diaInicio && hoy.getValue() <= diaFin;
			resultado.add(new HorarioResumido(textoDias(diaInicio, diaFin), textoHoras(primero),
					primero.isLaborable(), incluyeHoy));
			i = j + 1;
		}
		return resultado;
	}

	// Se arma el texto del horario de hoy para la etiqueta de la portada
	public static String textoDeHoy(List<HorarioSemanal> semana, DayOfWeek hoy) {
		return semana.stream()
				.filter(h -> h.getDiaSemana() == hoy.getValue())
				.findFirst()
				.map(h -> h.isLaborable()
						? "Hoy abrimos de " + HORA.format(h.getHoraInicio()) + " a " + HORA.format(h.getHoraFin())
						: "Hoy descansamos")
				.orElse("");
	}

	private static boolean mismoHorario(HorarioSemanal a, HorarioSemanal b) {
		if (a.isLaborable() != b.isLaborable()) {
			return false;
		}
		return !a.isLaborable() || (igual(a.getHoraInicio(), b.getHoraInicio()) && igual(a.getHoraFin(), b.getHoraFin()));
	}

	private static boolean igual(LocalTime a, LocalTime b) {
		return Objects.equals(a, b);
	}

	private static String textoDias(int inicio, int fin) {
		String primero = NOMBRES[inicio - 1];
		if (inicio == fin) {
			return primero;
		}
		String ultimo = NOMBRES[fin - 1].toLowerCase();
		// Dos días seguidos se unen con "y"; tres o más con "a"
		return fin - inicio == 1 ? primero + " y " + ultimo : primero + " a " + ultimo;
	}

	private static String textoHoras(HorarioSemanal h) {
		if (!h.isLaborable()) {
			return "Cerrado";
		}
		return HORA.format(h.getHoraInicio()) + " – " + HORA.format(h.getHoraFin());
	}
}
