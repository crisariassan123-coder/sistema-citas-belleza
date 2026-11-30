package com.cristianarias.salon.disponibilidad;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.cristianarias.salon.bloqueo.Bloqueo;
import com.cristianarias.salon.bloqueo.BloqueoRepository;
import com.cristianarias.salon.bloqueo.TipoBloqueo;

/**
 * Pruebas de HU-09 a través del endpoint, con la BD real.
 * Se fija el reloj en el martes 1 de diciembre de 2026 a las 11:05 (hora de Toluca)
 * para que los resultados no dependan del día en que se ejecutan.
 * Horario de la migración V1: lunes a viernes 10:00-19:00, sábado 09:00-15:00, domingo libre.
 */
@SpringBootTest
@Transactional
class DisponibilidadTests {

	private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");
	private static final LocalDate HOY = LocalDate.of(2026, 12, 1); // martes
	private static final LocalDate MIERCOLES = LocalDate.of(2026, 12, 2);
	private static final LocalDate SABADO = LocalDate.of(2026, 12, 5);
	private static final LocalDate DOMINGO = LocalDate.of(2026, 12, 6);

	// Se reemplaza el reloj real por uno fijo solo en estas pruebas
	@TestConfiguration
	static class RelojFijo {
		@Bean
		@Primary
		Clock relojDePrueba() {
			return Clock.fixed(ZonedDateTime.of(HOY, LocalTime.of(11, 5), ZONA).toInstant(), ZONA);
		}
	}

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private BloqueoRepository bloqueoRepository;

	@Autowired
	private JdbcTemplate jdbc;

	private MockMvc mvc;

	private Long servicioId;

	private int telefonos;

	@BeforeEach
	void configurar() {
		mvc = MockMvcBuilders.webAppContextSetup(context)
				.apply(SecurityMockMvcConfigurers.springSecurity())
				.build();
		fijarHorarioSemanal();
		servicioId = crearServicio(60, true);
	}

	// Se fija el horario de la migración V1 para no depender de los cambios hechos desde el panel
	// en la BD local; como la prueba es transaccional, al terminar se revierte
	private void fijarHorarioSemanal() {
		jdbc.update("""
				UPDATE horario_semanal SET
				  laborable   = dia_semana <> 7,
				  hora_inicio = CASE WHEN dia_semana = 7 THEN NULL
				                     WHEN dia_semana = 6 THEN TIME '09:00' ELSE TIME '10:00' END,
				  hora_fin    = CASE WHEN dia_semana = 7 THEN NULL
				                     WHEN dia_semana = 6 THEN TIME '15:00' ELSE TIME '19:00' END
				""");
		jdbc.update("""
				UPDATE configuracion SET anticipacion_min_horas = 2, intervalo_min = 15, dias_max_reserva = 60
				WHERE id = 1
				""");
	}

	private Long crearServicio(int duracion, boolean activo) {
		return jdbc.queryForObject(
				"INSERT INTO servicios (nombre, duracion_min, precio, activo) VALUES ('Prueba', ?, 300, ?) RETURNING id",
				Long.class, duracion, activo);
	}

	// Se registra una cita directamente en la BD con un teléfono distinto cada vez
	private void agendarCita(LocalDate fecha, String inicio, String fin, String estado) {
		String telefono = String.valueOf(7220000001L + telefonos++);
		Long clientaId = jdbc.queryForObject(
				"INSERT INTO clientas (nombre, telefono) VALUES ('Clienta', ?) RETURNING id", Long.class, telefono);
		jdbc.update("""
				INSERT INTO citas (clienta_id, servicio_id, fecha, hora_inicio, hora_fin, precio, estado)
				VALUES (?, ?, ?, CAST(? AS time), CAST(? AS time), 300, ?)
				""", clientaId, servicioId, fecha, inicio, fin, estado);
	}

	private ResultActions consultar(Long servicio, LocalDate fecha) throws Exception {
		return mvc.perform(get("/api/disponibilidad")
				.param("servicioId", String.valueOf(servicio))
				.param("fecha", fecha.toString()));
	}

	@Test
	void unDiaLaborableSinCitasOfreceTodoElTurno() throws Exception {
		// De 10:00 a 18:00 cada 15 minutos son 33 inicios para un servicio de una hora
		consultar(servicioId, MIERCOLES)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fecha").value("2026-12-02"))
				.andExpect(jsonPath("$.duracionMin").value(60))
				.andExpect(jsonPath("$.horarios", hasSize(33)))
				.andExpect(jsonPath("$.horarios[0]").value("10:00"))
				.andExpect(jsonPath("$.horarios[32]").value("18:00"))
				.andExpect(jsonPath("$.motivo").isEmpty());
	}

	@Test
	void elEndpointEsPublico() throws Exception {
		// Se consulta sin sesión: la clienta no tiene cuenta
		consultar(servicioId, MIERCOLES).andExpect(status().isOk());
	}

	@Test
	void unDiaNoLaborableNoTieneHorarios() throws Exception {
		consultar(servicioId, DOMINGO)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.horarios").isEmpty())
				.andExpect(jsonPath("$.motivo").value("DIA_NO_LABORABLE"));
	}

	@Test
	void unDiaDeVacacionesNoTieneHorarios() throws Exception {
		bloqueoRepository.save(new Bloqueo(TipoBloqueo.RANGO, MIERCOLES.minusDays(1), MIERCOLES.plusDays(3),
				null, null, "Vacaciones"));

		consultar(servicioId, MIERCOLES)
				.andExpect(jsonPath("$.horarios").isEmpty())
				.andExpect(jsonPath("$.motivo").value("DIA_BLOQUEADO"));
	}

	@Test
	void unBloqueoDeHorasQuitaSoloEsasHoras() throws Exception {
		bloqueoRepository.save(new Bloqueo(TipoBloqueo.HORAS, MIERCOLES, MIERCOLES,
				LocalTime.of(13, 0), LocalTime.of(15, 0), null));

		consultar(servicioId, MIERCOLES)
				.andExpect(jsonPath("$.horarios", hasItems("12:00", "15:00")))
				.andExpect(jsonPath("$.horarios", not(hasItem("12:15"))))
				.andExpect(jsonPath("$.horarios", not(hasItem("14:00"))));
	}

	@Test
	void unaCitaActivaOcupaSuHorario() throws Exception {
		agendarCita(MIERCOLES, "11:00", "12:00", "CONFIRMADA");

		consultar(servicioId, MIERCOLES)
				.andExpect(jsonPath("$.horarios", hasItems("10:00", "12:00")))
				.andExpect(jsonPath("$.horarios", not(hasItem("10:15"))))
				.andExpect(jsonPath("$.horarios", not(hasItem("11:00"))))
				.andExpect(jsonPath("$.horarios", not(hasItem("11:45"))));
	}

	@Test
	void unaCitaCanceladaLiberaSuHorario() throws Exception {
		agendarCita(MIERCOLES, "11:00", "12:00", "CANCELADA");

		consultar(servicioId, MIERCOLES)
				.andExpect(jsonPath("$.horarios", hasSize(33)))
				.andExpect(jsonPath("$.horarios", hasItem("11:00")));
	}

	@Test
	void unaCitaAlFinalDelTurnoDelSabado() throws Exception {
		// El sábado se trabaja de 09:00 a 15:00; con una cita de 14:00 a 15:00 la última opción es 13:00
		agendarCita(SABADO, "14:00", "15:00", "PENDIENTE");

		consultar(servicioId, SABADO)
				.andExpect(jsonPath("$.horarios[0]").value("09:00"))
				.andExpect(jsonPath("$.horarios[-1]").value("13:00"));
	}

	@Test
	void hoySeRespetaLaAnticipacionMinima() throws Exception {
		// Son las 11:05 y se piden 2 horas de anticipación: la primera opción es 13:15
		consultar(servicioId, HOY)
				.andExpect(jsonPath("$.horarios[0]").value("13:15"))
				.andExpect(jsonPath("$.horarios[-1]").value("18:00"));
	}

	@Test
	void unaFechaPasadaEstaFueraDeRango() throws Exception {
		consultar(servicioId, HOY.minusDays(1))
				.andExpect(jsonPath("$.horarios").isEmpty())
				.andExpect(jsonPath("$.motivo").value("FUERA_DE_RANGO"));
	}

	@Test
	void noSePuedeReservarMasAllaDeLosDiasPermitidos() throws Exception {
		// La configuración inicial permite reservar hasta 60 días adelante
		consultar(servicioId, HOY.plusDays(60)).andExpect(jsonPath("$.motivo").isEmpty());
		consultar(servicioId, HOY.plusDays(61)).andExpect(jsonPath("$.motivo").value("FUERA_DE_RANGO"));
	}

	@Test
	void unServicioInexistenteResponde404() throws Exception {
		consultar(999999L, MIERCOLES).andExpect(status().isNotFound());
	}

	@Test
	void unServicioDesactivadoResponde404() throws Exception {
		consultar(crearServicio(60, false), MIERCOLES).andExpect(status().isNotFound());
	}

	@Test
	void faltanParametrosResponde400() throws Exception {
		mvc.perform(get("/api/disponibilidad").param("servicioId", "1")).andExpect(status().isBadRequest());
	}
}
