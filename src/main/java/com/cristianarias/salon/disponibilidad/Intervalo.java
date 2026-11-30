package com.cristianarias.salon.disponibilidad;

import java.time.LocalTime;

/**
 * Tramo de tiempo dentro de un día, de "inicio" (incluido) a "fin" (excluido).
 * Representa algo que ocupa la agenda: una cita activa o un bloqueo de horas.
 */
public record Intervalo(LocalTime inicio, LocalTime fin) {

	public Intervalo {
		if (!inicio.isBefore(fin)) {
			throw new IllegalArgumentException("El inicio debe ser anterior al fin: " + inicio + " - " + fin);
		}
	}

	// Se trabaja en minutos desde la medianoche para evitar problemas al acercarse a las 24:00
	int inicioEnMinutos() {
		return inicio.toSecondOfDay() / 60;
	}

	int finEnMinutos() {
		return fin.toSecondOfDay() / 60;
	}

	// Dos tramos se traslapan si uno empieza antes de que termine el otro, y viceversa.
	// Tramos contiguos (uno termina a las 12:00 y otro empieza a las 12:00) no se traslapan
	boolean seTraslapaCon(int otroInicio, int otroFin) {
		return inicioEnMinutos() < otroFin && finEnMinutos() > otroInicio;
	}
}
