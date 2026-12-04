package com.cristianarias.salon.foto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.cristianarias.salon.servicio.Servicio;
import com.cristianarias.salon.servicio.ServicioRepository;
import com.cristianarias.salon.soporte.RelojDePrueba;

/**
 * Pruebas de las fotos del salón y de los trabajos (HU-18). Cada prueba se revierte al terminar.
 */
@SpringBootTest
@Import(RelojDePrueba.class)
@Transactional
class FotoTests {

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ServicioRepository servicioRepository;

	@Autowired
	private FotoRepository fotoRepository;

	private MockMvc mvc;

	private Servicio servicio;

	private byte[] foto;

	@BeforeEach
	void configurar() throws Exception {
		mvc = MockMvcBuilders.webAppContextSetup(context)
				.apply(SecurityMockMvcConfigurers.springSecurity())
				.build();
		// Se parte sin fotos aunque la base local tenga algunas subidas a mano
		jdbc.update("DELETE FROM fotos");
		servicio = servicioRepository.saveAndFlush(new Servicio("Uñas acrílicas", null, 90, new BigDecimal("400.00")));
		foto = ProcesadorImagenesTests.codificar(ProcesadorImagenesTests.mitades(), "jpeg");
	}

	private MockMultipartHttpServletRequestBuilder subir(String ruta, byte[] bytes) {
		MockMultipartHttpServletRequestBuilder peticion = multipart(ruta);
		peticion.file(new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", bytes));
		peticion.with(user("duena").roles("ADMIN")).with(csrf());
		return peticion;
	}

	private String rutaServicio() {
		return "/admin/fotos/servicios/" + servicio.getId();
	}

	@Test
	void elPanelDeFotosRequiereSesion() throws Exception {
		mvc.perform(get("/admin/fotos"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	void seSubeLaFotoDePortada() throws Exception {
		mvc.perform(subir("/admin/fotos/portada", foto))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/fotos"))
				.andExpect(flash().attributeExists("mensaje"));

		assertThat(fotoRepository.portada()).isPresent();
	}

	@Test
	void unaNuevaPortadaReemplazaALaAnterior() throws Exception {
		mvc.perform(subir("/admin/fotos/portada", foto));
		long primera = fotoRepository.portada().orElseThrow().id();

		mvc.perform(subir("/admin/fotos/portada", foto));

		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM fotos WHERE servicio_id IS NULL", Integer.class)).isEqualTo(1);
		assertThat(fotoRepository.portada().orElseThrow().id()).isNotEqualTo(primera);
	}

	@Test
	void seRechazaUnArchivoQueNoEsFoto() throws Exception {
		mvc.perform(subir(rutaServicio(), "no soy una foto".getBytes()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/fotos#servicio-" + servicio.getId()))
				.andExpect(flash().attributeExists("error"));

		assertThat(fotoRepository.contarDeServicio(servicio.getId())).isZero();
	}

	@Test
	void seRespetaElMaximoDeFotosPorServicio() throws Exception {
		for (int i = 0; i < FotoService.MAXIMO_POR_SERVICIO; i++) {
			mvc.perform(subir(rutaServicio(), foto)).andExpect(flash().attributeExists("mensaje"));
		}

		mvc.perform(subir(rutaServicio(), foto)).andExpect(flash().attributeExists("error"));

		assertThat(fotoRepository.contarDeServicio(servicio.getId())).isEqualTo(FotoService.MAXIMO_POR_SERVICIO);
	}

	@Test
	void lasFotosSeSirvenComoJpegConCache() throws Exception {
		mvc.perform(subir(rutaServicio(), foto));
		long id = fotoRepository.deServicio(servicio.getId()).getFirst().id();

		mvc.perform(get("/fotos/{id}", id))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_JPEG))
				.andExpect(header().string("Cache-Control", containsString("max-age=31536000")))
				.andExpect(header().string("Cache-Control", containsString("immutable")));
		mvc.perform(get("/fotos/{id}/miniatura", id))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_JPEG));
	}

	@Test
	void unaFotoInexistenteResponde404() throws Exception {
		mvc.perform(get("/fotos/{id}", 999999)).andExpect(status().isNotFound());
	}

	@Test
	void seEligeLaFotoPrincipal() throws Exception {
		mvc.perform(subir(rutaServicio(), foto));
		mvc.perform(subir(rutaServicio(), foto));
		List<FotoInfo> antes = fotoRepository.deServicio(servicio.getId());
		long segunda = antes.get(1).id();

		mvc.perform(post("/admin/fotos/{id}/principal", segunda)
				.param("servicioId", servicio.getId().toString())
				.with(user("duena").roles("ADMIN")).with(csrf()))
				.andExpect(flash().attributeExists("mensaje"));

		assertThat(fotoRepository.deServicio(servicio.getId()).getFirst().id()).isEqualTo(segunda);
	}

	@Test
	void seEliminaUnaFoto() throws Exception {
		mvc.perform(subir(rutaServicio(), foto));
		long id = fotoRepository.deServicio(servicio.getId()).getFirst().id();

		mvc.perform(post("/admin/fotos/{id}/eliminar", id)
				.param("servicioId", servicio.getId().toString())
				.with(user("duena").roles("ADMIN")).with(csrf()))
				.andExpect(flash().attributeExists("mensaje"));

		assertThat(fotoRepository.buscar(id)).isEmpty();
	}

	@Test
	void elCatalogoPublicoRecibeLasGalerias() throws Exception {
		mvc.perform(subir(rutaServicio(), foto));
		mvc.perform(subir(rutaServicio(), foto));

		@SuppressWarnings("unchecked")
		Map<Long, Galeria> galerias = (Map<Long, Galeria>) mvc.perform(get("/servicios"))
				.andExpect(status().isOk())
				.andExpect(model().attributeExists("galerias"))
				.andReturn().getModelAndView().getModel().get("galerias");

		assertThat(galerias.get(servicio.getId()).getTotal()).isEqualTo(2);
	}

	@Test
	void elInicioMuestraLaFotoDePortada() throws Exception {
		mvc.perform(subir("/admin/fotos/portada", foto));
		long id = fotoRepository.portada().orElseThrow().id();

		mvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("/fotos/" + id)));
	}
}
