package com.cristianarias.salon.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

import com.cristianarias.salon.configuracion.ConfiguracionRepository;
import com.cristianarias.salon.soporte.RelojDePrueba;

/**
 * Pruebas del aviso de privacidad y de la franja de modo demostración.
 */
@SpringBootTest
@Import(RelojDePrueba.class)
@Transactional
class AvisoPrivacidadTests {

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ConfiguracionRepository configuracionRepository;

	private MockMvc mvc;

	@BeforeEach
	void configurar() {
		mvc = MockMvcBuilders.webAppContextSetup(context)
				.apply(SecurityMockMvcConfigurers.springSecurity())
				.build();
		RelojDePrueba.restaurarDatosBase(jdbc);
	}

	@Test
	void elAvisoEsPublicoYUsaLosDatosDelSalon() throws Exception {
		jdbc.update("UPDATE configuracion SET direccion = 'Av. Morelos 10, Toluca' WHERE id = 1");

		mvc.perform(get("/aviso-de-privacidad"))
				.andExpect(status().isOk())
				.andExpect(view().name("aviso-privacidad"))
				.andExpect(content().string(containsString("Salón de Belleza</strong><span>, con domicilio en")))
				.andExpect(content().string(containsString("Av. Morelos 10, Toluca")))
				.andExpect(content().string(containsString("7220000000")));
	}

	@Test
	void elPieDePaginaEnlazaAlAviso() throws Exception {
		mvc.perform(get("/"))
				.andExpect(content().string(containsString("href=\"/aviso-de-privacidad\"")));
	}

	@Test
	void laReservaMencionaElAvisoAntesDeConfirmar() throws Exception {
		mvc.perform(get("/reservar"))
				.andExpect(content().string(containsString("Al confirmar aceptas nuestro")))
				.andExpect(content().string(containsString("href=\"/aviso-de-privacidad\"")));
	}

	@Test
	void sinModoDemoNoSeMuestraLaFranja() throws Exception {
		// La propiedad salon.demo vale false por defecto (solo se activa con SALON_DEMO=true)
		mvc.perform(get("/"))
				.andExpect(content().string(not(containsString("Sitio de demostración"))));
	}

	@Test
	void elModoDemoSeActivaConLaPropiedad() {
		// Se prueba la clase directamente para no levantar otro contexto de Spring solo por una propiedad
		assertThat(new NombreSalonAdvice(configuracionRepository, true).modoDemo()).isTrue();
		assertThat(new NombreSalonAdvice(configuracionRepository, false).modoDemo()).isFalse();
	}
}
