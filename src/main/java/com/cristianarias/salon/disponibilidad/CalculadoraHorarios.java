package com.cristianarias.salon.disponibilidad;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Cálculo puro de los horarios libres de un día: no consulta la BD ni depende de Spring.
 * Recibe todo como parámetros, así se prueba con pruebas unitarias rápidas y sin base de datos.
 */
public final class CalculadoraHorarios {

	private CalculadoraHorarios() {
	}

	/**
	 * Se recorren los posibles inicios desde la apertura, de "intervalo" en "intervalo" minutos,
	 * y se conservan los que cumplen todas las reglas.
	 *
	 * @param apertura     hora en que abre el salón ese día
	 * @param cierre       hora en que cierra; la cita debe terminar a más tardar a esta hora (RN-03)
	 * @param duracionMin  duración del servicio en minutos
	 * @param intervaloMin separación entre horarios ofrecidos (RN-02)
	 * @param ocupados     citas activas y bloqueos de horas del día (RN-04)
	 * @param minimoInicio hora más temprana permitida por la anticipación mínima (RN-05); null si no aplica
	 */
	public static List<LocalTime> calcular(LocalTime apertura, LocalTime cierre, int duracionMin, int intervaloMin,
			List<Intervalo> ocupados, LocalTime minimoInicio) {
		if (duracionMin <= 0 || intervaloMin <= 0) {
			throw new IllegalArgumentException("La duración y el intervalo deben ser mayores que cero");
		}

		int abre = enMinutos(apertura);
		int cierra = enMinutos(cierre);
		int minimo = minimoInicio == null ? abre : enMinutos(minimoInicio);

		List<LocalTime> libres = new ArrayList<>();
		// Se detiene cuando la cita ya no cabe completa antes del cierre (RN-03)
		for (int inicio = abre; inicio + duracionMin <= cierra; inicio += intervaloMin) {
			int fin = inicio + duracionMin;
			if (inicio < minimo) {
				continue;
			}
			if (chocaConAlguno(inicio, fin, ocupados)) {
				continue;
			}
			libres.add(LocalTime.ofSecondOfDay(inicio * 60L));
		}
		return libres;
	}

	private static boolean chocaConAlguno(int inicio, int fin, List<Intervalo> ocupados) {
		for (Intervalo ocupado : ocupados) {
			if (ocupado.seTraslapaCon(inicio, fin)) {
				return true;
			}
		}
		return false;
	}

	private static int enMinutos(LocalTime hora) {
		return hora.toSecondOfDay() / 60;
	}
}
