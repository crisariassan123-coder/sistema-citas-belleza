package com.cristianarias.salon.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.cristianarias.salon.horario.HorarioSemanal;

/**
 * Pruebas unitarias del agrupado del horario que se muestra en el inicio. No usan Spring ni la BD.
 */
class HorarioResumidoTests {

	private static final LocalTime DIEZ = LocalTime.of(10, 0);
	private static final LocalTime SIETE = LocalTime.of(19, 0);

	// Semana de la migración V1: lunes a viernes 10-19, sábado 9-15, domingo libre
	private static List<HorarioSemanal> semanaBase() {
		List<HorarioSemanal> semana = new ArrayList<>();
		for (int dia = 1; dia <= 5; dia++) {
			semana.add(new HorarioSemanal(dia, true, DIEZ, SIETE));
		}
		semana.add(new HorarioSemanal(6, true, LocalTime.of(9, 0), LocalTime.of(15, 0)));
		semana.add(new HorarioSemanal(7, false, null, null));
		return semana;
	}

	@Test
	void seAgrupanLosDiasSeguidosConElMismoHorario() {
		List<HorarioResumido> resumen = HorarioResumido.agrupar(semanaBase(), DayOfWeek.TUESDAY);

		assertThat(resumen).extracting(HorarioResumido::dias)
				.containsExactly("Lunes a viernes", "Sábado", "Domingo");
		assertThat(resumen).extracting(HorarioResumido::horas)
				.containsExactly("10:00 – 19:00", "09:00 – 15:00", "Cerrado");
	}

	@Test
	void seMarcaElGrupoQueIncluyeHoy() {
		List<HorarioResumido> resumen = HorarioResumido.agrupar(semanaBase(), DayOfWeek.SATURDAY);

		assertThat(resumen).extracting(HorarioResumido::incluyeHoy).containsExactly(false, true, false);
	}

	@Test
	void dosDiasSeguidosSeUnenConY() {
		List<HorarioSemanal> semana = semanaBase();
		semana.set(5, new HorarioSemanal(6, false, null, null));

		List<HorarioResumido> resumen = HorarioResumido.agrupar(semana, DayOfWeek.MONDAY);

		assertThat(resumen).extracting(HorarioResumido::dias).containsExactly("Lunes a viernes", "Sábado y domingo");
		assertThat(resumen.get(1).abierto()).isFalse();
	}

	@Test
	void seArmaElTextoDeHoy() {
		assertThat(HorarioResumido.textoDeHoy(semanaBase(), DayOfWeek.WEDNESDAY))
				.isEqualTo("Hoy abrimos de 10:00 a 19:00");
		assertThat(HorarioResumido.textoDeHoy(semanaBase(), DayOfWeek.SUNDAY)).isEqualTo("Hoy descansamos");
	}
}
