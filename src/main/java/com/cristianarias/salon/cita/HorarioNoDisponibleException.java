package com.cristianarias.salon.cita;

/**
 * Se lanza cuando el horario elegido ya no está libre al momento de guardar la cita:
 * otra clienta lo tomó mientras se llenaban los datos, o la dueña lo bloqueó (RN-13).
 */
public class HorarioNoDisponibleException extends RuntimeException {

	public HorarioNoDisponibleException() {
		super("Ese horario se acaba de ocupar. Elige otra hora, por favor.");
	}
}
