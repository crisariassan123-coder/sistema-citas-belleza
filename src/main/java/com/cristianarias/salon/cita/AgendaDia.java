package com.cristianarias.salon.cita;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import com.cristianarias.salon.bloqueo.Bloqueo;

/**
 * Datos de la vista del día en la agenda (HU-14).
 *
 * @param citas todas las citas del día, incluidas las canceladas
 * @param activas cuántas citas pendientes o confirmadas hay
 * @param ingreso suma de los precios de las citas no canceladas
 * @param mostrarCanceladas si la dueña pidió ver las citas canceladas (HU-19)
 */
public record AgendaDia(LocalDate fecha, boolean esHoy, List<CitaAgenda> citas, List<Bloqueo> bloqueos,
		long activas, BigDecimal ingreso, boolean mostrarCanceladas) {

	private static final Locale ES = Locale.forLanguageTag("es-MX");
	private static final DateTimeFormatter TITULO = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES);

	public String getTitulo() {
		String texto = TITULO.format(fecha);
		return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
	}

	public String getIngresoTexto() {
		return NumberFormat.getCurrencyInstance(ES).format(ingreso);
	}

	// Citas que se pintan en la vista: las canceladas se ocultan salvo que se pidan (HU-19)
	public List<CitaAgenda> getVisibles() {
		return mostrarCanceladas ? citas : citas.stream().filter(c -> c.estado() != EstadoCita.CANCELADA).toList();
	}

	public long getCanceladas() {
		return citas.stream().filter(c -> c.estado() == EstadoCita.CANCELADA).count();
	}

	public LocalDate getAnterior() {
		return fecha.minusDays(1);
	}

	public LocalDate getSiguiente() {
		return fecha.plusDays(1);
	}
}
