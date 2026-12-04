package com.cristianarias.salon.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.cristianarias.salon.configuracion.ConfiguracionRepository;

/**
 * Se agregan al modelo de todas las páginas los datos que comparten:
 * - el nombre del salón, para que el encabezado, el título de la pestaña y el logotipo usen el que
 *   la dueña configuró (HU-17) en lugar de uno fijo;
 * - si el sitio corre en modo demostración, para mostrar la franja de aviso.
 * Se limita a los controladores del proyecto para no afectar la página de error de Spring.
 */
@ControllerAdvice(basePackages = "com.cristianarias.salon")
public class NombreSalonAdvice {

	private final ConfiguracionRepository configuracionRepository;
	private final boolean modoDemo;

	public NombreSalonAdvice(ConfiguracionRepository configuracionRepository,
			@Value("${salon.demo:false}") boolean modoDemo) {
		this.configuracionRepository = configuracionRepository;
		this.modoDemo = modoDemo;
	}

	@ModelAttribute("nombreSalon")
	public String nombreSalon() {
		return configuracionRepository.obtener().getNombreSalon();
	}

	// Se activa con la variable SALON_DEMO=true (por ejemplo en el despliegue de portafolio)
	@ModelAttribute("modoDemo")
	public boolean modoDemo() {
		return modoDemo;
	}
}
