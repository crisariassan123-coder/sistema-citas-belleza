package com.cristianarias.salon.configuracion;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos del salón que la dueña edita en el panel (HU-17).
 * Las validaciones siguen las restricciones de la tabla configuracion; los máximos evitan valores sin sentido.
 */
public class ConfiguracionForm {

	@NotBlank(message = "Escribe el nombre del salón")
	@Size(max = 100, message = "Usa máximo 100 caracteres")
	private String nombreSalon;

	// Se aceptan espacios o guiones al escribir; se limpian en setWhatsapp
	@NotBlank(message = "Escribe el WhatsApp del salón")
	@Pattern(regexp = "\\d{10}", message = "Escribe el WhatsApp a 10 dígitos, sin lada")
	private String whatsapp;

	@Size(max = 200, message = "Usa máximo 200 caracteres")
	private String direccion;

	@NotNull(message = "Indica las horas de anticipación")
	@Min(value = 0, message = "No puede ser negativo")
	@Max(value = 72, message = "Usa máximo 72 horas")
	private Integer anticipacionMinHoras;

	@NotNull(message = "Elige cada cuánto se ofrecen horarios")
	@Min(value = 5, message = "Usa al menos 5 minutos")
	@Max(value = 120, message = "Usa máximo 120 minutos")
	private Integer intervaloMin;

	@NotNull(message = "Indica con cuántos días se puede reservar")
	@Min(value = 1, message = "Usa al menos 1 día")
	@Max(value = 365, message = "Usa máximo 365 días")
	private Integer diasMaxReserva;

	public static ConfiguracionForm desde(Configuracion config) {
		ConfiguracionForm form = new ConfiguracionForm();
		form.setNombreSalon(config.getNombreSalon());
		form.setWhatsapp(config.getWhatsapp());
		form.setDireccion(config.getDireccion());
		form.setAnticipacionMinHoras(config.getAnticipacionMinHoras());
		form.setIntervaloMin(config.getIntervaloMin());
		form.setDiasMaxReserva(config.getDiasMaxReserva());
		return form;
	}

	public String getNombreSalon() {
		return nombreSalon;
	}

	public void setNombreSalon(String nombreSalon) {
		this.nombreSalon = nombreSalon;
	}

	public String getWhatsapp() {
		return whatsapp;
	}

	// Se quitan espacios, guiones y paréntesis para que "722 123 4567" se acepte
	public void setWhatsapp(String whatsapp) {
		this.whatsapp = whatsapp == null ? null : whatsapp.replaceAll("[\\s\\-()]", "");
	}

	public String getDireccion() {
		return direccion;
	}

	public void setDireccion(String direccion) {
		this.direccion = direccion;
	}

	public Integer getAnticipacionMinHoras() {
		return anticipacionMinHoras;
	}

	public void setAnticipacionMinHoras(Integer anticipacionMinHoras) {
		this.anticipacionMinHoras = anticipacionMinHoras;
	}

	public Integer getIntervaloMin() {
		return intervaloMin;
	}

	public void setIntervaloMin(Integer intervaloMin) {
		this.intervaloMin = intervaloMin;
	}

	public Integer getDiasMaxReserva() {
		return diasMaxReserva;
	}

	public void setDiasMaxReserva(Integer diasMaxReserva) {
		this.diasMaxReserva = diasMaxReserva;
	}
}
