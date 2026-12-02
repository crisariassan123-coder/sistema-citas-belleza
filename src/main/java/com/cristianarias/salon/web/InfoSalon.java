package com.cristianarias.salon.web;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.cristianarias.salon.configuracion.Configuracion;

/**
 * Datos de contacto del salón para las páginas públicas, con los enlaces ya armados.
 *
 * @param whatsapp       número a 10 dígitos, para mostrarlo como texto (por ejemplo en el aviso de privacidad)
 * @param enlaceMapa     búsqueda de la dirección en Google Maps (no requiere clave de API)
 * @param enlaceWhatsapp chat de WhatsApp con la dueña y un saludo prellenado
 */
public record InfoSalon(String nombre, String direccion, String whatsapp, String enlaceMapa, String enlaceWhatsapp) {

	// Lada de México que exige wa.me antes de los 10 dígitos
	private static final String LADA_MEXICO = "52";

	public static InfoSalon desde(Configuracion config) {
		String direccion = config.getDireccion();
		String mapa = direccion == null || direccion.isBlank()
				? null
				: "https://www.google.com/maps/search/?api=1&query=" + codificar(direccion);
		String whatsapp = "https://wa.me/" + LADA_MEXICO + config.getWhatsapp() + "?text="
				+ codificar("¡Hola! Quiero información sobre los servicios de " + config.getNombreSalon() + ".");
		return new InfoSalon(config.getNombreSalon(), direccion, config.getWhatsapp(), mapa, whatsapp);
	}

	// Se codifica el texto para la URL; URLEncoder pone "+" en los espacios y wa.me los espera como %20
	private static String codificar(String texto) {
		return URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
	}
}
