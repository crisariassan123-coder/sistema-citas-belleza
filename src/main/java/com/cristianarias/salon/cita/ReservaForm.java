package com.cristianarias.salon.cita;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos que envía la clienta al terminar los pasos de la reserva (HU-11).
 * El servicio, el día y la hora se eligen en los pasos 1 a 3; el nombre y el WhatsApp en el paso 4.
 */
public class ReservaForm implements Serializable {

	@NotNull(message = "Elige un servicio")
	private Long servicioId;

	@NotNull(message = "Elige un día")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate fecha;

	@NotNull(message = "Elige una hora")
	@DateTimeFormat(pattern = "HH:mm")
	private LocalTime hora;

	@NotBlank(message = "Escribe tu nombre")
	@Size(max = 100, message = "Usa máximo 100 caracteres")
	private String nombre;

	// Se aceptan espacios o guiones al escribir; se limpian antes de validar (ver setTelefono)
	@NotBlank(message = "Escribe tu WhatsApp")
	@Pattern(regexp = "\\d{10}", message = "Escribe tu WhatsApp a 10 dígitos, sin lada")
	private String telefono;

	public Long getServicioId() {
		return servicioId;
	}

	public void setServicioId(Long servicioId) {
		this.servicioId = servicioId;
	}

	public LocalDate getFecha() {
		return fecha;
	}

	public void setFecha(LocalDate fecha) {
		this.fecha = fecha;
	}

	public LocalTime getHora() {
		return hora;
	}

	public void setHora(LocalTime hora) {
		this.hora = hora;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getTelefono() {
		return telefono;
	}

	// Se quitan espacios, guiones y paréntesis para que "722 123 4567" se acepte como 7221234567
	public void setTelefono(String telefono) {
		this.telefono = telefono == null ? null : telefono.replaceAll("[\\s\\-()]", "");
	}
}
