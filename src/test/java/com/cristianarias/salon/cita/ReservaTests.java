package com.cristianarias.salon.cita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.cristianarias.salon.servicio.Servicio;
import com.cristianarias.salon.servicio.ServicioRepository;
import com.cristianarias.salon.soporte.RelojDePrueba;

/**
 * Pruebas de HU-11 y HU-12 (agendar y confirmar), con la BD real y el reloj fijo de RelojDePrueba
 * (martes 1 de diciembre de 2026, 11:05). Cada prueba se revierte al terminar.
 */
@SpringBootTest
@Import(RelojDePrueba.class)
@Transactional
class ReservaTests {

	private static final LocalDate MIERCOLES = LocalDate.of(2026, 12, 2); // 10:00 a 19:00

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ServicioRepository servicioRepository;

	@Autowired
	private CitaRepository citaRepository;

	@Autowired
	private ClientaRepository clientaRepository;

	private MockMvc mvc;

	private Servicio servicio;

	@BeforeEach
	void configurar() {
		mvc = MockMvcBuilders.webAppContextSetup(context)
				.apply(SecurityMockMvcConfigurers.springSecurity())
				.build();
		RelojDePrueba.restaurarDatosBase(jdbc);
		servicio = servicioRepository.save(new Servicio("Uñas acrílicas", null, 90, new BigDecimal("450.00")));
	}

	// Se arma el envío del último paso; sin sesión, como lo haría una clienta
	private MockHttpServletRequestBuilder reservar(String hora, String telefono) {
		return reservar(hora, telefono, "Ana López");
	}

	// Se recibe el nombre por separado: si se agregara después con .param(), MockMvc lo duplicaría
	// y Spring uniría ambos valores ("Ana López,  ") en lugar de reemplazarlo
	private MockHttpServletRequestBuilder reservar(String hora, String telefono, String nombre) {
		return post("/reservar").with(csrf())
				.param("servicioId", String.valueOf(servicio.getId()))
				.param("fecha", MIERCOLES.toString())
				.param("hora", hora)
				.param("nombre", nombre)
				.param("telefono", telefono);
	}

	@Test
	void laPaginaDeReservaEsPublica() throws Exception {
		mvc.perform(get("/reservar"))
				.andExpect(status().isOk())
				.andExpect(view().name("reservar"))
				.andExpect(model().attributeExists("form", "servicios", "hoy", "ultimoDia"));
	}

	@Test
	void sePuedeLlegarConUnServicioElegido() throws Exception {
		mvc.perform(get("/reservar").param("servicioId", String.valueOf(servicio.getId())))
				.andExpect(status().isOk())
				.andExpect(model().attribute("form",
						org.hamcrest.Matchers.hasProperty("servicioId", org.hamcrest.Matchers.is(servicio.getId()))));
	}

	@Test
	void seAgendaUnaCitaYSeMuestraLaConfirmacion() throws Exception {
		mvc.perform(reservar("10:00", "722 123 4567"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/reservar/confirmada"))
				.andExpect(flash().attributeExists("cita"));

		Cita cita = citaRepository.findAll().getFirst();
		assertThat(cita.getEstado()).isEqualTo(EstadoCita.PENDIENTE);
		assertThat(cita.getHoraInicio()).isEqualTo(LocalTime.of(10, 0));
		// La hora de fin se calcula con la duración del servicio (90 min)
		assertThat(cita.getHoraFin()).isEqualTo(LocalTime.of(11, 30));
		// Se copia el precio del servicio (RN-08)
		assertThat(cita.getPrecio()).isEqualByComparingTo("450.00");
		// Se guarda el teléfono limpio, sin espacios
		assertThat(cita.getClienta().getTelefono()).isEqualTo("7221234567");
	}

	@Test
	void laConfirmacionIncluyeElEnlaceDeWhatsapp() throws Exception {
		CitaConfirmada cita = (CitaConfirmada) mvc.perform(reservar("10:00", "7221234567"))
				.andReturn().getFlashMap().get("cita");

		assertThat(cita.servicio()).isEqualTo("Uñas acrílicas");
		assertThat(cita.fecha()).isEqualTo("Miércoles 2 de diciembre de 2026");
		assertThat(cita.hora()).isEqualTo("10:00");
		assertThat(cita.enlaceWhatsapp()).startsWith("https://wa.me/527220000000?text=");
		assertThat(cita.enlaceWhatsapp()).doesNotContain(" ");
	}

	@Test
	void laConfirmacionSeMuestraConLosDatosDeLaCita() throws Exception {
		CitaConfirmada cita = new CitaConfirmada("Uñas acrílicas", "Miércoles 2 de diciembre de 2026", "10:00",
				"$450.00", "Ana", "https://wa.me/527220000000?text=hola");

		mvc.perform(get("/reservar/confirmada").flashAttr("cita", cita))
				.andExpect(status().isOk())
				.andExpect(view().name("reserva-confirmada"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.string(containsString("https://wa.me/527220000000?text=hola")));
	}

	@Test
	void laConfirmacionSinCitaRegresaAlInicio() throws Exception {
		mvc.perform(get("/reservar/confirmada"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"));
	}

	@Test
	void seReutilizaLaClientaPorSuTelefono() throws Exception {
		mvc.perform(reservar("10:00", "7221234567")).andExpect(redirectedUrl("/reservar/confirmada"));
		mvc.perform(reservar("14:00", "7221234567")).andExpect(redirectedUrl("/reservar/confirmada"));

		assertThat(citaRepository.count()).isEqualTo(2);
		assertThat(clientaRepository.count()).isEqualTo(1);
	}

	@Test
	void unHorarioYaOcupadoSeRechaza() throws Exception {
		mvc.perform(reservar("10:00", "7221234567")).andExpect(redirectedUrl("/reservar/confirmada"));

		// 10:30 choca con la cita de 10:00 a 11:30 (RN-13)
		mvc.perform(reservar("10:30", "7229876543"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/reservar"))
				.andExpect(flash().attributeExists("error", "form"));

		assertThat(citaRepository.count()).isEqualTo(1);
	}

	@Test
	void unaHoraFueraDelTurnoSeRechaza() throws Exception {
		// 18:00 + 90 min terminaría después del cierre de las 19:00 (RN-03)
		mvc.perform(reservar("18:00", "7221234567"))
				.andExpect(redirectedUrl("/reservar"))
				.andExpect(flash().attributeExists("error"));

		assertThat(citaRepository.count()).isZero();
	}

	@Test
	void unTelefonoInvalidoSeRechaza() throws Exception {
		mvc.perform(reservar("10:00", "12345"))
				.andExpect(status().isOk())
				.andExpect(view().name("reservar"))
				.andExpect(model().attributeHasFieldErrors("form", "telefono"));

		assertThat(citaRepository.count()).isZero();
	}

	@Test
	void sinNombreSeRechaza() throws Exception {
		mvc.perform(reservar("10:00", "7221234567", "  "))
				.andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("form", "nombre"));
	}

	@Test
	void unServicioDesactivadoNoSePuedeReservar() throws Exception {
		servicio.setActivo(false);
		servicioRepository.flush();

		mvc.perform(reservar("10:00", "7221234567")).andExpect(status().isNotFound());
	}

	@Test
	void laBaseDeDatosImpideCitasEmpalmadas() {
		// Se simula que dos reservas pasaron la validación al mismo tiempo: la restricción
		// citas_sin_empalmes de PostgreSQL rechaza la segunda (RNF-06)
		Clienta ana = clientaRepository.save(new Clienta("Ana", "7221111111"));
		Clienta eva = clientaRepository.save(new Clienta("Eva", "7222222222"));
		citaRepository.saveAndFlush(new Cita(ana, servicio, MIERCOLES, LocalTime.of(12, 0)));

		assertThatThrownBy(() -> citaRepository.saveAndFlush(new Cita(eva, servicio, MIERCOLES, LocalTime.of(13, 0))))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
