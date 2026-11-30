package com.cristianarias.salon.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.cristianarias.salon.soporte.RelojDePrueba;

/**
 * Pruebas de la página de inicio (HU-13) con el reloj fijo de RelojDePrueba (martes 1 de diciembre de 2026).
 */
@SpringBootTest
@Import(RelojDePrueba.class)
@Transactional
class InicioTests {

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private JdbcTemplate jdbc;

	private MockMvc mvc;

	@BeforeEach
	void configurar() {
		mvc = MockMvcBuilders.webAppContextSetup(context)
				.apply(SecurityMockMvcConfigurers.springSecurity())
				.build();
		RelojDePrueba.restaurarDatosBase(jdbc);
		jdbc.update("UPDATE configuracion SET direccion = 'Av. Morelos 10, Toluca' WHERE id = 1");
	}

	@Test
	void elInicioMuestraElHorarioAgrupadoYElDeHoy() throws Exception {
		mvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(view().name("index"))
				.andExpect(model().attributeExists("servicios", "horario", "salon"))
				// Martes: se trabaja de 10:00 a 19:00
				.andExpect(model().attribute("horarioHoy", "Hoy abrimos de 10:00 a 19:00"))
				.andExpect(content().string(containsString("Lunes a viernes")))
				.andExpect(content().string(containsString("Cerrado")));
	}

	@Test
	void elInicioTieneLosEnlacesParaReservarYContactar() throws Exception {
		mvc.perform(get("/"))
				.andExpect(content().string(containsString("href=\"/reservar\"")))
				.andExpect(content().string(containsString("https://wa.me/527220000000?text=")))
				.andExpect(content().string(containsString("https://www.google.com/maps/search/?api=1&amp;query=Av.%20Morelos%2010%2C%20Toluca")))
				.andExpect(content().string(containsString("Av. Morelos 10, Toluca")));
	}

	@Test
	void elCatalogoUsaElMismoPieDePagina() throws Exception {
		mvc.perform(get("/servicios"))
				.andExpect(status().isOk())
				.andExpect(model().attributeExists("salon"))
				.andExpect(content().string(containsString("Acceso para la dueña")));
	}
}
