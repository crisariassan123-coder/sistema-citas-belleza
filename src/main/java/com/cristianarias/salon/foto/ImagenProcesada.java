package com.cristianarias.salon.foto;

/**
 * Resultado de preparar una foto (HU-18): la versión grande, la miniatura y las medidas de la grande.
 */
public record ImagenProcesada(byte[] datos, byte[] miniatura, int ancho, int alto) {
}
