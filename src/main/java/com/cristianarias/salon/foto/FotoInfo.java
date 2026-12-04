package com.cristianarias.salon.foto;

/**
 * Datos de una foto sin sus bytes (HU-18). Se usa para listar fotos sin cargar las imágenes en memoria;
 * los bytes solo se leen cuando el navegador pide /fotos/{id}.
 *
 * @param servicioId null cuando es la foto de portada del salón
 */
public record FotoInfo(long id, Long servicioId, int ancho, int alto) {
}
