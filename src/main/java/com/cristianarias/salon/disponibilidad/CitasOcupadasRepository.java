package com.cristianarias.salon.disponibilidad;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Consulta los tramos ocupados por citas activas en una fecha.
 * Se usa SQL directo porque solo se necesitan las horas; la entidad Cita llegará con el flujo de reserva.
 */
@Repository
public class CitasOcupadasRepository {

	private final JdbcTemplate jdbc;

	public CitasOcupadasRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	// Las citas canceladas o completadas no ocupan lugar: se liberan de inmediato (RN-07)
	public List<Intervalo> buscarPorFecha(LocalDate fecha) {
		return jdbc.query("""
				SELECT hora_inicio, hora_fin FROM citas
				WHERE fecha = ? AND estado IN ('PENDIENTE', 'CONFIRMADA')
				ORDER BY hora_inicio
				""",
				(fila, n) -> new Intervalo(fila.getObject("hora_inicio", LocalTime.class),
						fila.getObject("hora_fin", LocalTime.class)),
				fecha);
	}
}
