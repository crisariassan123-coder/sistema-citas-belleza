package com.cristianarias.salon.cita;

/**
 * Se lanza al intentar eliminar una cita que no está cancelada (HU-19).
 * Una cita pendiente o confirmada primero se cancela, así queda registro de que se liberó el horario.
 */
public class CitaNoEliminableException extends RuntimeException {

	public CitaNoEliminableException(EstadoCita estado) {
		super("Solo se pueden eliminar citas canceladas; esta cita está " + estado.getNombre().toLowerCase() + ".");
	}
}
