package com.cristianarias.salon.cita;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Persona que agenda una cita. No tiene cuenta: se identifica por su WhatsApp a 10 dígitos (RN-11).
 */
@Entity
@Table(name = "clientas")
public class Clienta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String nombre;

	@Column(nullable = false, unique = true, length = 10)
	private String telefono;

	// Se deja que PostgreSQL asigne la fecha de la primera reserva (DEFAULT now())
	@Column(name = "creado_en", insertable = false, updatable = false)
	private OffsetDateTime creadoEn;

	protected Clienta() {
	}

	public Clienta(String nombre, String telefono) {
		this.nombre = nombre;
		this.telefono = telefono;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public String getTelefono() {
		return telefono;
	}

	public OffsetDateTime getCreadoEn() {
		return creadoEn;
	}
}
