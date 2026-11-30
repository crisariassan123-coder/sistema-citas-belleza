package com.cristianarias.salon.disponibilidad;

/**
 * Razón por la que un día no tiene horarios. Le servirá al calendario de la clienta (HU-10)
 * para distinguir un día bloqueado de un día lleno.
 */
public enum MotivoSinHorarios {
	/** La fecha ya pasó o está más allá de los días permitidos para reservar (RN-06). */
	FUERA_DE_RANGO,
	/** La dueña no trabaja ese día de la semana. */
	DIA_NO_LABORABLE,
	/** Hay un bloqueo de día completo o vacaciones. */
	DIA_BLOQUEADO,
	/** Sí se trabaja, pero ya no queda espacio para la duración del servicio. */
	SIN_ESPACIO
}
