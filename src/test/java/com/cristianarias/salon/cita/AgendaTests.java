package com.cristianarias.salon.cita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.cristianarias.salon.disponibilidad.DisponibilidadService;
import com.cristianarias.salon.servicio.Servicio;
import com.cristianarias.salon.servicio.ServicioRepository;
import com.cristianarias.salon.soporte.RelojDePrueba;

/**
 * Pruebas de la agenda de la dueña (HU-14, HU-15, HU-16) con el reloj fijo de RelojDePrueba
 * (martes 1 de diciembre de 2026, 11:05). Cada prueba se revierte al terminar.
 */
@SpringBootTest
@Import(RelojDePrueba.class)
@Transactional
class AgendaTests {

	private static final LocalDate HOY = RelojDePrueba.HOY;
	private static final LocalDate MIERCOLES = LocalDate.of(2026, 12, 2);

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ServicioRepository servicioRepository;

	@Autowired
	private ClientaRepository clientaRepository;

	@Autowired
	private CitaRepository citaRepository;

	@Autowired
	private DisponibilidadService disponibilidadService;

	private MockMvc mvc;

	private Servicio servicio;

	private int telefonos;

	@BeforeEach
	void configurar() {
		mvc = MockMvcBuilders.webAppContextSetup(context)
				.apply(SecurityMockMvcConfigurers.springSecurity())
				.build();
		RelojDePrueba.restaurarDatosBase(jdbc);
		servicio = servicioRepository.save(new Servicio("Corte", null, 60, new BigDecimal("300.00")));
	}

	// Se registra una cita en el estado indicado con una clienta distinta cada vez
	private Cita agendar(LocalDate fecha, int hora, EstadoCita estado) {
		Clienta clienta = clientaRepository.save(new Clienta("Clienta " + telefonos,
				String.valueOf(7221000000L + telefonos++)));
		Cita cita = new Cita(clienta, servicio, fecha, LocalTime.of(hora, 0));
		// Se llega al estado pedido con transiciones válidas, igual que en la aplicación
		switch (estado) {
			case CONFIRMADA -> cita.cambiarEstado(EstadoCita.CONFIRMADA);
			case COMPLETADA -> {
				cita.cambiarEstado(EstadoCita.CONFIRMADA);
				cita.cambiarEstado(EstadoCita.COMPLETADA);
			}
			case CANCELADA -> cita.cambiarEstado(EstadoCita.CANCELADA);
			case PENDIENTE -> {
			}
		}
		return citaRepository.saveAndFlush(cita);
	}

	private MockHttpServletRequestBuilder cambiar(Cita cita, EstadoCita estado) {
		return post("/admin/agenda/citas/{id}/estado", cita.getId())
				.with(user("duena").roles("ADMIN")).with(csrf())
				.param("estado", estado.name())
				.param("fecha", cita.getFecha().toString());
	}

	private EstadoCita estadoActual(Cita cita) {
		return EstadoCita.valueOf(jdbc.queryForObject("SELECT estado FROM citas WHERE id = ?", String.class, cita.getId()));
	}

	@Test
	void laAgendaRequiereSesion() throws Exception {
		mvc.perform(get("/admin/agenda"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	void sinFechaSeMuestraElDiaDeHoy() throws Exception {
		agendar(HOY, 15, EstadoCita.PENDIENTE);

		AgendaDia dia = (AgendaDia) mvc.perform(get("/admin/agenda").with(user("duena").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/agenda/dia"))
				.andReturn().getModelAndView().getModel().get("dia");

		assertThat(dia.fecha()).isEqualTo(HOY);
		assertThat(dia.esHoy()).isTrue();
		assertThat(dia.citas()).hasSize(1);
	}

	@Test
	void lasCitasDelDiaSeOrdenanPorHoraYSeSumanLosTotales() throws Exception {
		agendar(MIERCOLES, 16, EstadoCita.CONFIRMADA);
		agendar(MIERCOLES, 10, EstadoCita.PENDIENTE);
		agendar(MIERCOLES, 12, EstadoCita.CANCELADA);
		agendar(HOY, 15, EstadoCita.PENDIENTE); // otro día: no debe aparecer

		AgendaDia dia = (AgendaDia) mvc.perform(get("/admin/agenda").param("fecha", MIERCOLES.toString())
				.with(user("duena").roles("ADMIN")))
				.andReturn().getModelAndView().getModel().get("dia");

		assertThat(dia.citas()).extracting(CitaAgenda::horaInicio).containsExactly("10:00", "12:00", "16:00");
		assertThat(dia.activas()).isEqualTo(2);
		// Se suman las dos citas no canceladas: 2 × $300
		assertThat(dia.ingreso()).isEqualByComparingTo("600.00");
	}

	@Test
	void cadaCitaTraeSusAccionesYSuEnlaceDeWhatsapp() throws Exception {
		agendar(MIERCOLES, 10, EstadoCita.PENDIENTE);

		AgendaDia dia = (AgendaDia) mvc.perform(get("/admin/agenda").param("fecha", MIERCOLES.toString())
				.with(user("duena").roles("ADMIN")))
				.andReturn().getModelAndView().getModel().get("dia");

		CitaAgenda cita = dia.citas().getFirst();
		assertThat(cita.acciones()).containsExactly(EstadoCita.CONFIRMADA, EstadoCita.CANCELADA);
		assertThat(cita.enlaceWhatsapp()).startsWith("https://wa.me/52" + cita.telefono() + "?text=");
	}

	@Test
	void laSemanaVaDeLunesADomingo() throws Exception {
		agendar(MIERCOLES, 10, EstadoCita.PENDIENTE);

		mvc.perform(get("/admin/agenda/semana").with(user("duena").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/agenda/semana"))
				.andExpect(model().attribute("dias", hasSize(7)))
				.andExpect(model().attribute("totalActivas", 1L));

		@SuppressWarnings("unchecked")
		List<DiaSemana> dias = (List<DiaSemana>) mvc.perform(get("/admin/agenda/semana")
				.with(user("duena").roles("ADMIN"))).andReturn().getModelAndView().getModel().get("dias");
		// El 1 de diciembre de 2026 es martes, así que la semana empieza el lunes 30 de noviembre
		assertThat(dias.getFirst().fecha()).isEqualTo(LocalDate.of(2026, 11, 30));
		assertThat(dias.get(2).citas()).hasSize(1);
	}

	@Test
	void seConfirmaUnaCitaPendiente() throws Exception {
		Cita cita = agendar(MIERCOLES, 10, EstadoCita.PENDIENTE);

		mvc.perform(cambiar(cita, EstadoCita.CONFIRMADA))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/agenda?fecha=2026-12-02"))
				.andExpect(flash().attributeExists("mensaje"));

		citaRepository.flush();
		assertThat(estadoActual(cita)).isEqualTo(EstadoCita.CONFIRMADA);
	}

	@Test
	void seCompletaUnaCitaConfirmada() throws Exception {
		Cita cita = agendar(MIERCOLES, 10, EstadoCita.CONFIRMADA);

		mvc.perform(cambiar(cita, EstadoCita.COMPLETADA)).andExpect(flash().attributeExists("mensaje"));

		citaRepository.flush();
		assertThat(estadoActual(cita)).isEqualTo(EstadoCita.COMPLETADA);
	}

	@Test
	void alCancelarSeLiberaElHorario() throws Exception {
		Cita cita = agendar(MIERCOLES, 10, EstadoCita.CONFIRMADA);
		assertThat(disponibilidadService.consultar(servicio.getId(), MIERCOLES).horarios()).doesNotContain("10:00");

		mvc.perform(cambiar(cita, EstadoCita.CANCELADA)).andExpect(flash().attributeExists("mensaje"));
		citaRepository.flush();

		// Al cancelar, la cita deja de ocupar su lugar (RN-07)
		assertThat(estadoActual(cita)).isEqualTo(EstadoCita.CANCELADA);
		assertThat(disponibilidadService.consultar(servicio.getId(), MIERCOLES).horarios()).contains("10:00");
	}

	@Test
	void noSePuedeCompletarUnaCitaPendiente() throws Exception {
		Cita cita = agendar(MIERCOLES, 10, EstadoCita.PENDIENTE);

		mvc.perform(cambiar(cita, EstadoCita.COMPLETADA))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attributeExists("error"));

		assertThat(estadoActual(cita)).isEqualTo(EstadoCita.PENDIENTE);
	}

	@Test
	void unaCitaCanceladaYaNoCambia() throws Exception {
		Cita cita = agendar(MIERCOLES, 10, EstadoCita.CANCELADA);

		mvc.perform(cambiar(cita, EstadoCita.CONFIRMADA)).andExpect(flash().attributeExists("error"));

		assertThat(estadoActual(cita)).isEqualTo(EstadoCita.CANCELADA);
	}

	@Test
	void cambiarUnaCitaInexistenteResponde404() throws Exception {
		mvc.perform(post("/admin/agenda/citas/{id}/estado", 999999)
				.with(user("duena").roles("ADMIN")).with(csrf())
				.param("estado", "CONFIRMADA")
				.param("fecha", MIERCOLES.toString()))
				.andExpect(status().isNotFound());
	}
}
