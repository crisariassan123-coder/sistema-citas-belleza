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
 * @param activas cuántas citas pendientes o confirmadas hay
 * @param ingreso suma de los precios de las citas no canceladas
 */
public record AgendaDia(LocalDate fecha, boolean esHoy, List<CitaAgenda> citas, List<Bloqueo> bloqueos,
		long activas, BigDecimal ingreso) {

	private static final Locale ES = Locale.forLanguageTag("es-MX");
	private static final DateTimeFormatter TITULO = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES);

	public String getTitulo() {
		String texto = TITULO.format(fecha);
		return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
	}

	public String getIngresoTexto() {
		return NumberFormat.getCurrencyInstance(ES).format(ingreso);
	}

	public LocalDate getAnterior() {
		return fecha.minusDays(1);
	}

	public LocalDate getSiguiente() {
		return fecha.plusDays(1);
	}
}
