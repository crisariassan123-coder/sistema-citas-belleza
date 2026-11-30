package com.cristianarias.salon.cita;

import java.io.Serializable;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Resumen de la cita recién agendada que se muestra en la confirmación (HU-12).
 * Solo lleva textos ya formateados, así la vista no necesita acceder a las entidades.
 *
 * @param enlaceWhatsapp enlace wa.me con el resumen prellenado para enviarlo a la dueña
 */
public record CitaConfirmada(String servicio, String fecha, String hora, String precio, String nombre,
		String enlaceWhatsapp) implements Serializable {

	private static final Locale ES = Locale.forLanguageTag("es-MX");
	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES);
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

	// Lada de México que exige wa.me antes de los 10 dígitos
	private static final String LADA_MEXICO = "52";

	static CitaConfirmada desde(Cita cita, String nombreSalon, String whatsappSalon) {
		String fecha = FECHA.format(cita.getFecha());
		fecha = Character.toUpperCase(fecha.charAt(0)) + fecha.substring(1);
		String hora = HORA.format(cita.getHoraInicio());
		String precio = formatearPrecio(cita.getPrecio());
		String servicio = cita.getServicio().getNombre();
		String nombre = cita.getClienta().getNombre();

		String mensaje = "¡Hola! Acabo de agendar una cita en " + nombreSalon + ":\n"
				+ "• Servicio: " + servicio + "\n"
				+ "• Día: " + fecha + "\n"
				+ "• Hora: " + hora + "\n"
				+ "• A nombre de: " + nombre;
		// Se codifica el texto para la URL; URLEncoder convierte espacios en "+", que wa.me espera como %20
		String texto = URLEncoder.encode(mensaje, StandardCharsets.UTF_8).replace("+", "%20");
		String enlace = "https://wa.me/" + LADA_MEXICO + whatsappSalon + "?text=" + texto;

		return new CitaConfirmada(servicio, fecha, hora, precio, nombre, enlace);
	}

	private static String formatearPrecio(BigDecimal precio) {
		NumberFormat formato = NumberFormat.getCurrencyInstance(ES);
		return formato.format(precio);
	}
}
