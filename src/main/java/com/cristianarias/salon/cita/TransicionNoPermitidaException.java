package com.cristianarias.salon.cita;

/**
 * Se lanza al intentar un cambio de estado que RN-12 no permite, por ejemplo completar una cita cancelada.
 */
public class TransicionNoPermitidaException extends RuntimeException {

	public TransicionNoPermitidaException(EstadoCita actual, EstadoCita destino) {
		super("Una cita " + actual.getNombre().toLowerCase() + " no puede pasar a "
				+ destino.getNombre().toLowerCase() + ".");
	}
}
