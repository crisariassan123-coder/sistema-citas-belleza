package com.cristianarias.salon.cita;

/**
 * Ciclo de vida de una cita (RN-12). Coincide con la restricción citas_estado_valido de la BD.
 * Solo PENDIENTE y CONFIRMADA ocupan la agenda.
 */
public enum EstadoCita {
	PENDIENTE,
	CONFIRMADA,
	COMPLETADA,
	CANCELADA
}
