package com.cristianarias.salon.soporte;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Configuración compartida para las pruebas que dependen de la fecha y la hora.
 * Se fija el reloj en el martes 1 de diciembre de 2026 a las 11:05 (hora de Toluca).
 * Las clases que la importan con @Import comparten el mismo contexto de Spring, así se ahorra memoria.
 */
@TestConfiguration
public class RelojDePrueba {

	public static final ZoneId ZONA = ZoneId.of("America/Mexico_City");
	public static final LocalDate HOY = LocalDate.of(2026, 12, 1); // martes
	public static final LocalTime AHORA = LocalTime.of(11, 5);

	@Bean
	@Primary
	Clock relojDePrueba() {
		return Clock.fixed(ZonedDateTime.of(HOY, AHORA, ZONA).toInstant(), ZONA);
	}

	/**
	 * Se deja el horario y la configuración como en la migración V1, para no depender de los cambios
	 * hechos desde el panel en la BD local. Debe llamarse dentro de una prueba transaccional
	 * para que se revierta al terminar.
	 * Horario: lunes a viernes 10:00-19:00, sábado 09:00-15:00, domingo libre.
	 */
	public static void restaurarDatosBase(JdbcTemplate jdbc) {
		jdbc.update("""
				UPDATE horario_semanal SET
				  laborable   = dia_semana <> 7,
				  hora_inicio = CASE WHEN dia_semana = 7 THEN NULL
				                     WHEN dia_semana = 6 THEN TIME '09:00' ELSE TIME '10:00' END,
				  hora_fin    = CASE WHEN dia_semana = 7 THEN NULL
				                     WHEN dia_semana = 6 THEN TIME '15:00' ELSE TIME '19:00' END
				""");
		jdbc.update("""
				UPDATE configuracion SET anticipacion_min_horas = 2, intervalo_min = 15, dias_max_reserva = 60,
				  nombre_salon = 'Salón Aurora', whatsapp = '7220000000'
				WHERE id = 1
				""");
	}
}
