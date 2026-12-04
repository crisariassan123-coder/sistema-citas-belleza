package com.cristianarias.salon.foto;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Fotos de un servicio en el orden en que se muestran (HU-18). La primera es la principal.
 */
public record Galeria(List<FotoInfo> fotos) {

	public FotoInfo getPrincipal() {
		return fotos.getFirst();
	}

	public int getTotal() {
		return fotos.size();
	}

	// Se mandan los ids separados por comas al JavaScript de la galería (atributo data-fotos)
	public String getIds() {
		return fotos.stream().map(f -> String.valueOf(f.id())).collect(Collectors.joining(","));
	}
}
