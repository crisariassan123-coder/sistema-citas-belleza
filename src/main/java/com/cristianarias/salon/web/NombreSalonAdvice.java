package com.cristianarias.salon.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.cristianarias.salon.configuracion.ConfiguracionRepository;

/**
 * Se agrega el nombre del salón al modelo de todas las páginas, para que el encabezado, el título
 * de la pestaña y el logotipo usen el nombre que la dueña configuró (HU-17) en lugar de uno fijo.
 * Se limita a los controladores del proyecto para no afectar la página de error de Spring.
 */
@ControllerAdvice(basePackages = "com.cristianarias.salon")
public class NombreSalonAdvice {

	private final ConfiguracionRepository configuracionRepository;

	public NombreSalonAdvice(ConfiguracionRepository configuracionRepository) {
		this.configuracionRepository = configuracionRepository;
	}

	@ModelAttribute("nombreSalon")
	public String nombreSalon() {
		return configuracionRepository.obtener().getNombreSalon();
	}
}
