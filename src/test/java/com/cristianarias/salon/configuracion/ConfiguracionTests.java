package com.cristianarias.salon.configuracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.LinkedHashMap;
import java.util.Map;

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

import com.cristianarias.salon.soporte.RelojDePrueba;

/**
 * Pruebas de HU-17 (configurar datos del salón). Cada prueba se revierte al terminar.
 */
@SpringBootTest
@Import(RelojDePrueba.class)
@Transactional
class ConfiguracionTests {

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

	// Se arma el formulario completo y se reemplazan solo los campos indicados
	// (si se agregaran con .param() después, MockMvc los duplicaría en lugar de reemplazarlos)
	private MockHttpServletRequestBuilder guardar(Map<String, String> cambios) {
		Map<String, String> campos = new LinkedHashMap<>();
		campos.put("nombreSalon", "Estudio Lupita");
		campos.put("whatsapp", "722 555 1234");
		campos.put("direccion", "Calle Hidalgo 5, Metepec");
		campos.put("anticipacionMinHoras", "3");
		campos.put("intervaloMin", "30");
		campos.put("diasMaxReserva", "30");
		campos.putAll(cambios);

		MockHttpServletRequestBuilder peticion = post("/admin/configuracion")
				.with(user("duena").roles("ADMIN")).with(csrf());
		campos.forEach(peticion::param);
		return peticion;
	}

	@Test
	void laConfiguracionRequiereSesion() throws Exception {
		mvc.perform(get("/admin/configuracion"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	void laDuenaVeSusDatosActuales() throws Exception {
		mvc.perform(get("/admin/configuracion").with(user("duena").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/configuracion"))
				.andExpect(model().attribute("form",
						org.hamcrest.Matchers.hasProperty("whatsapp", org.hamcrest.Matchers.is("7220000000"))));
	}

	@Test
	void seGuardanLosDatosDelSalon() throws Exception {
		mvc.perform(guardar(Map.of()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/configuracion"))
				.andExpect(flash().attributeExists("mensaje"));

		configuracionRepository.flush();
		Configuracion config = configuracionRepository.obtener();
		assertThat(config.getNombreSalon()).isEqualTo("Estudio Lupita");
		// Se guarda el teléfono limpio, sin espacios
		assertThat(config.getWhatsapp()).isEqualTo("7225551234");
		assertThat(config.getIntervaloMin()).isEqualTo(30);
		assertThat(config.getDiasMaxReserva()).isEqualTo(30);
	}

	@Test
	void elNuevoNombreSeVeEnElSitioPublico() throws Exception {
		mvc.perform(guardar(Map.of())).andExpect(status().is3xxRedirection());
		configuracionRepository.flush();

		mvc.perform(get("/"))
				.andExpect(content().string(containsString("<title>Inicio · Estudio Lupita</title>")))
				.andExpect(content().string(containsString("https://wa.me/527225551234")));
	}

	@Test
	void unaDireccionVaciaSeGuardaComoNula() throws Exception {
		mvc.perform(guardar(Map.of("direccion", "   "))).andExpect(status().is3xxRedirection());

		configuracionRepository.flush();
		assertThat(configuracionRepository.obtener().getDireccion()).isNull();
	}

	@Test
	void unWhatsappInvalidoSeRechaza() throws Exception {
		mvc.perform(guardar(Map.of("whatsapp", "12345")))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("form", "whatsapp"));

		assertThat(configuracionRepository.obtener().getWhatsapp()).isEqualTo("7220000000");
	}

	@Test
	void valoresFueraDeRangoSeRechazan() throws Exception {
		mvc.perform(guardar(Map.of("anticipacionMinHoras", "-1", "diasMaxReserva", "0", "nombreSalon", " ")))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("form", "anticipacionMinHoras", "diasMaxReserva",
						"nombreSalon"));
	}
}
