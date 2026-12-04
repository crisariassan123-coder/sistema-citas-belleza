package com.cristianarias.salon.foto;

/**
 * Se lanza cuando el archivo subido no es una foto que se pueda usar (HU-18).
 * El mensaje está pensado para mostrarse tal cual a la dueña.
 */
public class ImagenNoValidaException extends RuntimeException {

	public ImagenNoValidaException(String mensaje) {
		super(mensaje);
	}
}
