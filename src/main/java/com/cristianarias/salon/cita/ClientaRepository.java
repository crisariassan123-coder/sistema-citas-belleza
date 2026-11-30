package com.cristianarias.salon.cita;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientaRepository extends JpaRepository<Clienta, Long> {

	// Se busca por teléfono para reutilizar el registro de una clienta que ya reservó antes (RN-11)
	Optional<Clienta> findByTelefono(String telefono);
}
