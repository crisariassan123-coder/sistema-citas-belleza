package com.cristianarias.salon.disponibilidad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias del cálculo de horarios. No levantan Spring ni la BD, por eso tardan milisegundos.
 */
class CalculadoraHorariosTests {

	private static LocalTime h(String hora) {
		return LocalTime.parse(hora);
	}

	private static Intervalo ocupado(String inicio, String fin) {
		return new Intervalo(h(inicio), h(fin));
	}

	@Test
	void unDiaLibreOfreceTodosLosInicios() {
		List<LocalTime> libres = CalculadoraHorarios.calcular(h("10:00"), h("12:00"), 60, 15, List.of(), null);

		assertThat(libres).containsExactly(h("10:00"), h("10:15"), h("10:30"), h("10:45"), h("11:00"));
	}

	@Test
	void laCitaDebeTerminarAntesDelCierre() {
		List<LocalTime> libres = CalculadoraHorarios.calcular(h("10:00"), h("19:00"), 90, 15, List.of(), null);

		// Se ofrece 17:30 (termina a las 19:00) pero no 17:45 (terminaría 19:15)
		assertThat(libres).last().isEqualTo(h("17:30"));
	}

	@Test
	void unaCitaAlFinalDelTurnoRecortaLosUltimosHorarios() {
		List<LocalTime> libres = CalculadoraHorarios.calcular(h("10:00"), h("19:00"), 60, 15,
				List.of(ocupado("18:00", "19:00")), null);

		assertThat(libres).last().isEqualTo(h("17:00"));
		assertThat(libres).doesNotContain(h("17:15"), h("18:00"));
	}

	@Test
	void unBloqueoParcialRespetaLosLimitesContiguos() {
		List<LocalTime> libres = CalculadoraHorarios.calcular(h("10:00"), h("19:00"), 60, 15,
				List.of(ocupado("13:00", "15:00")), null);

		// 12:00-13:00 y 15:00-16:00 tocan el bloqueo sin traslaparse, así que sí se ofrecen
		assertThat(libres).contains(h("12:00"), h("15:00"));
		assertThat(libres).doesNotContain(h("12:15"), h("13:00"), h("14:00"), h("14:45"));
	}

	@Test
	void seRespetaLaAnticipacionMinima() {
		List<LocalTime> libres = CalculadoraHorarios.calcular(h("10:00"), h("14:00"), 60, 15, List.of(), h("12:10"));

		// La primera opción es el siguiente intervalo después de la hora mínima
		assertThat(libres).containsExactly(h("12:15"), h("12:30"), h("12:45"), h("13:00"));
	}

	@Test
	void unServicioMasLargoQueElTurnoNoTieneHorarios() {
		assertThat(CalculadoraHorarios.calcular(h("09:00"), h("10:00"), 120, 15, List.of(), null)).isEmpty();
	}

	@Test
	void seUsaElIntervaloConfigurado() {
		List<LocalTime> libres = CalculadoraHorarios.calcular(h("10:00"), h("12:00"), 30, 30, List.of(), null);

		assertThat(libres).containsExactly(h("10:00"), h("10:30"), h("11:00"), h("11:30"));
	}

	@Test
	void unIntervaloInvertidoSeRechaza() {
		assertThatThrownBy(() -> ocupado("15:00", "13:00")).isInstanceOf(IllegalArgumentException.class);
	}
}
