package com.cristianarias.salon.configuracion;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfiguracionRepository extends JpaRepository<Configuracion, Short> {

	// Se obtiene la única fila de configuración; si faltara, la BD está mal inicializada
	default Configuracion obtener() {
		return findById(Configuracion.ID_UNICO)
				.orElseThrow(() -> new IllegalStateException("Falta la fila de configuración (id = 1)"));
	}
}
