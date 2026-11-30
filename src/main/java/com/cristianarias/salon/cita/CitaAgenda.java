package com.cristianarias.salon.cita;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Cita tal como se muestra en la agenda de la dueña (HU-14), con los textos ya formateados,
 * las acciones permitidas según su estado (HU-15) y el enlace de WhatsApp a la clienta (HU-16).
 * Se arma dentro de la transacción, así la vista no toca entidades con relaciones LAZY.
 */
public record CitaAgenda(Long id, LocalDate fecha, String horaInicio, String horaFin, String clienta,
		String telefono, String servicio, String precio, BigDecimal precioValor, EstadoCita estado,
		List<EstadoCita> acciones, String enlaceWhatsapp) {

	private static final Locale ES = Locale.forLanguageTag("es-MX");
	private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES);
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

	// Lada de México que exige wa.me antes de los 10 dígitos
	private static final String LADA_MEXICO = "52";

	static CitaAgenda desde(Cita cita, String nombreSalon) {
		String nombre = cita.getClienta().getNombre();
		String servicio = cita.getServicio().getNombre();
		String hora = HORA.format(cita.getHoraInicio());
		String mensaje = mensajeWhatsapp(cita.getEstado(), nombre, servicio, DIA.format(cita.getFecha()), hora,
				nombreSalon);
		String enlace = "https://wa.me/" + LADA_MEXICO + cita.getClienta().getTelefono() + "?text="
				+ URLEncoder.encode(mensaje, StandardCharsets.UTF_8).replace("+", "%20");

		// Se ordenan las acciones para que los botones salgan siempre igual: avanzar primero, cancelar al final
		List<EstadoCita> acciones = cita.getEstado().siguientes().stream().sorted().toList();

		return new CitaAgenda(cita.getId(), cita.getFecha(), hora, HORA.format(cita.getHoraFin()), nombre,
				cita.getClienta().getTelefono(), servicio, NumberFormat.getCurrencyInstance(ES).format(cita.getPrecio()),
				cita.getPrecio(), cita.getEstado(), acciones, enlace);
	}

	// Se elige el mensaje según el estado: pedir confirmación, recordar, agradecer o proponer reagendar (HU-16)
	static String mensajeWhatsapp(EstadoCita estado, String nombre, String servicio, String dia, String hora,
			String salon) {
		String cita = servicio + " el " + dia + " a las " + hora;
		return switch (estado) {
			case PENDIENTE -> "¡Hola, " + nombre + "! Te escribo de " + salon + " para confirmar tu cita de "
					+ cita + ". ¿Nos confirmas tu asistencia?";
			case CONFIRMADA -> "¡Hola, " + nombre + "! Te recuerdo tu cita de " + cita + " en " + salon
					+ ". ¡Te esperamos!";
			case COMPLETADA -> "¡Hola, " + nombre + "! Gracias por visitarnos en " + salon
					+ ". Esperamos que te haya encantado tu " + servicio.toLowerCase() + ".";
			case CANCELADA -> "¡Hola, " + nombre + "! Te escribo de " + salon + " sobre tu cita de " + cita
					+ ", que quedó cancelada. ¿Te gustaría agendar otro día?";
		};
	}
}
