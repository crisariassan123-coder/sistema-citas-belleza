package com.cristianarias.salon.cita;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de las transiciones de estado de RN-12. No usan Spring ni la BD.
 */
class EstadoCitaTests {

	@Test
	void unaCitaPendienteSePuedeConfirmarOCancelar() {
		assertThat(EstadoCita.PENDIENTE.siguientes())
				.containsExactlyInAnyOrder(EstadoCita.CONFIRMADA, EstadoCita.CANCELADA);
	}

	@Test
	void unaCitaConfirmadaSePuedeCompletarOCancelar() {
		assertThat(EstadoCita.CONFIRMADA.siguientes())
				.containsExactlyInAnyOrder(EstadoCita.COMPLETADA, EstadoCita.CANCELADA);
	}

	@Test
	void unaCitaPendienteNoSePuedeCompletarDirecto() {
		assertThat(EstadoCita.PENDIENTE.puedeCambiarA(EstadoCita.COMPLETADA)).isFalse();
	}

	@Test
	void completadaYCanceladaSonFinales() {
		assertThat(EstadoCita.COMPLETADA.siguientes()).isEmpty();
		assertThat(EstadoCita.CANCELADA.siguientes()).isEmpty();
	}

	@Test
	void soloPendienteYConfirmadaOcupanLaAgenda() {
		assertThat(EstadoCita.PENDIENTE.isActiva()).isTrue();
		assertThat(EstadoCita.CONFIRMADA.isActiva()).isTrue();
		assertThat(EstadoCita.COMPLETADA.isActiva()).isFalse();
		assertThat(EstadoCita.CANCELADA.isActiva()).isFalse();
	}

	@Test
	void elMensajeDeWhatsappCambiaSegunElEstado() {
		String pendiente = CitaAgenda.mensajeWhatsapp(EstadoCita.PENDIENTE, "Ana", "Uñas", "miércoles 2 de diciembre",
				"10:00", "Salón de Belleza");
		String confirmada = CitaAgenda.mensajeWhatsapp(EstadoCita.CONFIRMADA, "Ana", "Uñas", "miércoles 2 de diciembre",
				"10:00", "Salón de Belleza");

		assertThat(pendiente).contains("confirmar tu cita de Uñas el miércoles 2 de diciembre a las 10:00");
		assertThat(confirmada).contains("Te recuerdo tu cita");
	}
}
