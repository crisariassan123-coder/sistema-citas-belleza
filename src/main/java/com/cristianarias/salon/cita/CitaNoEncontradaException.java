package com.cristianarias.salon.cita;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Se responde 404 cuando se pide una cita que no existe
@ResponseStatus(HttpStatus.NOT_FOUND)
public class CitaNoEncontradaException extends RuntimeException {

	public CitaNoEncontradaException(Long id) {
		super("No existe la cita con id " + id);
	}
}
