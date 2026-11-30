package com.cristianarias.salon.configuracion;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Datos generales del salón. La tabla tiene una sola fila (id = 1), creada en la migración V1.
 * La dueña la edita desde el panel (HU-17).
 */
@Entity
@Table(name = "configuracion")
public class Configuracion {

	public static final short ID_UNICO = 1;

	@Id
	private Short id;

	@Column(name = "nombre_salon", nullable = false, length = 100)
	private String nombreSalon;

	@Column(nullable = false, length = 10)
	private String whatsapp;

	@Column(length = 200)
	private String direccion;

	// Horas mínimas de anticipación para reservar (RN-05)
	@JdbcTypeCode(SqlTypes.SMALLINT)
	@Column(name = "anticipacion_min_horas", nullable = false)
	private Integer anticipacionMinHoras;

	// Separación en minutos entre los horarios que se ofrecen (RN-02)
	@JdbcTypeCode(SqlTypes.SMALLINT)
	@Column(name = "intervalo_min", nullable = false)
	private Integer intervaloMin;

	// Días hacia adelante en los que se permite reservar (RN-06)
	@JdbcTypeCode(SqlTypes.SMALLINT)
	@Column(name = "dias_max_reserva", nullable = false)
	private Integer diasMaxReserva;

	protected Configuracion() {
	}

	// Se actualizan todos los datos en un solo paso desde el formulario del panel
	public void actualizar(String nombreSalon, String whatsapp, String direccion, Integer anticipacionMinHoras,
			Integer intervaloMin, Integer diasMaxReserva) {
		this.nombreSalon = nombreSalon;
		this.whatsapp = whatsapp;
		this.direccion = direccion;
		this.anticipacionMinHoras = anticipacionMinHoras;
		this.intervaloMin = intervaloMin;
		this.diasMaxReserva = diasMaxReserva;
	}

	public Short getId() {
		return id;
	}

	public String getNombreSalon() {
		return nombreSalon;
	}

	public String getWhatsapp() {
		return whatsapp;
	}

	public String getDireccion() {
		return direccion;
	}

	public Integer getAnticipacionMinHoras() {
		return anticipacionMinHoras;
	}

	public Integer getIntervaloMin() {
		return intervaloMin;
	}

	public Integer getDiasMaxReserva() {
		return diasMaxReserva;
	}
}
