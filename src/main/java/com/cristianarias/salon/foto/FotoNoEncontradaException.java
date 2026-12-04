package com.cristianarias.salon.foto;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Se responde 404 cuando se pide una foto que no existe
@ResponseStatus(HttpStatus.NOT_FOUND)
public class FotoNoEncontradaException extends RuntimeException {

	public FotoNoEncontradaException(long id) {
		super("No existe la foto con id " + id);
	}
}
