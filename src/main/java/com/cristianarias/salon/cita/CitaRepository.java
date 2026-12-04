package com.cristianarias.salon.cita;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CitaRepository extends JpaRepository<Cita, Long> {

	// Se traen la clienta y el servicio en la misma consulta (JOIN FETCH) para evitar
	// una consulta extra por cada cita al mostrar la agenda (problema N+1)
	@Query("""
			SELECT c FROM Cita c
			JOIN FETCH c.clienta
			JOIN FETCH c.servicio
			WHERE c.fecha BETWEEN :desde AND :hasta
			ORDER BY c.fecha, c.horaInicio
			""")
	List<Cita> buscarEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

	// Se usa al eliminar una cita para saber si la clienta conserva otras (HU-19)
	boolean existsByClientaId(Long clientaId);
}
