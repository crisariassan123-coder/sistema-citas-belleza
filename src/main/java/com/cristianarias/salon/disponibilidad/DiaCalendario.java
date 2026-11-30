package com.cristianarias.salon.disponibilidad;

import java.time.LocalDate;

/**
 * Resumen de un día para el calendario de la clienta (HU-10).
 *
 * @param disponible true si queda al menos un horario libre para el servicio
 * @param motivo     razón por la que no hay horarios; null cuando el día está disponible
 */
public record DiaCalendario(LocalDate fecha, boolean disponible, MotivoSinHorarios motivo) {
}
