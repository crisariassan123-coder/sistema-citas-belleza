package com.cristianarias.salon.cita;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

import com.cristianarias.salon.servicio.Servicio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Cita agendada por una clienta para un servicio.
 * La BD impide que dos citas activas se traslapen (restricción citas_sin_empalmes, RNF-06).
 */
@Entity
@Table(name = "citas")
public class Cita {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// Se cargan la clienta y el servicio solo cuando se usan (LAZY) para no hacer consultas de más
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "clienta_id", nullable = false)
	private Clienta clienta;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "servicio_id", nullable = false)
	private Servicio servicio;

	@Column(nullable = false)
	private LocalDate fecha;

	@Column(name = "hora_inicio", nullable = false)
	private LocalTime horaInicio;

	@Column(name = "hora_fin", nullable = false)
	private LocalTime horaFin;

	// Se guarda el precio del momento de la reserva, aunque después cambie el del servicio (RN-08)
	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal precio;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 12)
	private EstadoCita estado = EstadoCita.PENDIENTE;

	@Column(length = 255)
	private String notas;

	@Column(name = "creado_en", insertable = false, updatable = false)
	private OffsetDateTime creadoEn;

	// Se deja que PostgreSQL ponga la fecha al crear; al cambiar de estado se actualiza desde Java
	@Column(name = "actualizado_en", insertable = false)
	private OffsetDateTime actualizadoEn;

	protected Cita() {
	}

	// Se crea la cita a partir del servicio: la hora de fin y el precio se toman de él
	public Cita(Clienta clienta, Servicio servicio, LocalDate fecha, LocalTime horaInicio) {
		this.clienta = clienta;
		this.servicio = servicio;
		this.fecha = fecha;
		this.horaInicio = horaInicio;
		this.horaFin = horaInicio.plusMinutes(servicio.getDuracionMin());
		this.precio = servicio.getPrecio();
	}

	// Se cambia el estado solo si RN-12 lo permite; si no, se lanza una excepción con el motivo.
	// Al cancelar, la cita deja de estar activa y la restricción citas_sin_empalmes libera su horario (RN-07)
	public void cambiarEstado(EstadoCita nuevo) {
		if (!estado.puedeCambiarA(nuevo)) {
			throw new TransicionNoPermitidaException(estado, nuevo);
		}
		this.estado = nuevo;
		this.actualizadoEn = OffsetDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public Clienta getClienta() {
		return clienta;
	}

	public Servicio getServicio() {
		return servicio;
	}

	public LocalDate getFecha() {
		return fecha;
	}

	public LocalTime getHoraInicio() {
		return horaInicio;
	}

	public LocalTime getHoraFin() {
		return horaFin;
	}

	public BigDecimal getPrecio() {
		return precio;
	}

	public EstadoCita getEstado() {
		return estado;
	}

	public String getNotas() {
		return notas;
	}

	public OffsetDateTime getCreadoEn() {
		return creadoEn;
	}

	public OffsetDateTime getActualizadoEn() {
		return actualizadoEn;
	}
}
