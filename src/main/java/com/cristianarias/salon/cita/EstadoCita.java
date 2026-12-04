package com.cristianarias.salon.cita;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo de vida de una cita (RN-12). Coincide con la restricción citas_estado_valido de la BD.
 *
 * Transiciones permitidas:
 * PENDIENTE → CONFIRMADA → COMPLETADA, y PENDIENTE / CONFIRMADA → CANCELADA.
 * COMPLETADA y CANCELADA son estados finales. Una cita CANCELADA se puede eliminar (HU-19).
 */
public enum EstadoCita {

	PENDIENTE("Pendiente", "Marcar pendiente"),
	CONFIRMADA("Confirmada", "Confirmar"),
	COMPLETADA("Completada", "Completar"),
	CANCELADA("Cancelada", "Cancelar");

	private final String nombre;
	// Texto del botón que lleva una cita a este estado
	private final String accion;

	EstadoCita(String nombre, String accion) {
		this.nombre = nombre;
		this.accion = accion;
	}

	public String getNombre() {
		return nombre;
	}

	public String getAccion() {
		return accion;
	}

	// Se definen aquí las reglas de RN-12 para tenerlas en un solo lugar
	public Set<EstadoCita> siguientes() {
		return switch (this) {
			case PENDIENTE -> EnumSet.of(CONFIRMADA, CANCELADA);
			case CONFIRMADA -> EnumSet.of(COMPLETADA, CANCELADA);
			case COMPLETADA, CANCELADA -> EnumSet.noneOf(EstadoCita.class);
		};
	}

	public boolean puedeCambiarA(EstadoCita destino) {
		return siguientes().contains(destino);
	}

	// Solo las citas pendientes y confirmadas ocupan la agenda (igual que la restricción citas_sin_empalmes)
	public boolean isActiva() {
		return this == PENDIENTE || this == CONFIRMADA;
	}

	// Solo se permite borrar una cita cancelada (HU-19); las demás siguen en la agenda o forman el historial
	public boolean isEliminable() {
		return this == CANCELADA;
	}
}
