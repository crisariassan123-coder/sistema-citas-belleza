package com.cristianarias.salon.configuracion;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lectura y edición de los datos del salón (HU-17).
 */
@Service
@Transactional(readOnly = true)
public class ConfiguracionService {

	private final ConfiguracionRepository configuracionRepository;

	public ConfiguracionService(ConfiguracionRepository configuracionRepository) {
		this.configuracionRepository = configuracionRepository;
	}

	public Configuracion obtener() {
		return configuracionRepository.obtener();
	}

	// Se guarda en la única fila; al terminar la transacción Hibernate envía el UPDATE
	@Transactional
	public void guardar(ConfiguracionForm form) {
		Configuracion config = configuracionRepository.obtener();
		config.actualizar(form.getNombreSalon().strip(), form.getWhatsapp(), limpiar(form.getDireccion()),
				form.getAnticipacionMinHoras(), form.getIntervaloMin(), form.getDiasMaxReserva());
	}

	// Se guarda null en lugar de texto vacío
	private static String limpiar(String texto) {
		return texto == null || texto.isBlank() ? null : texto.strip();
	}
}
