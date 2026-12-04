package com.cristianarias.salon.foto;

import java.util.concurrent.TimeUnit;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Entrega las fotos al navegador (HU-18). Es público: las fotos se muestran en el sitio de las clientas.
 *
 * Una foto nunca cambia (si la dueña sube otra, se crea con un id nuevo), así que el navegador
 * puede guardarla en caché un año sin volver a pedirla ("immutable").
 */
@RestController
public class FotoController {

	private static final CacheControl CACHE = CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable();

	private final FotoService fotoService;

	public FotoController(FotoService fotoService) {
		this.fotoService = fotoService;
	}

	@GetMapping("/fotos/{id}")
	public ResponseEntity<byte[]> foto(@PathVariable long id) {
		return respuesta(fotoService.bytes(id, false));
	}

	@GetMapping("/fotos/{id}/miniatura")
	public ResponseEntity<byte[]> miniatura(@PathVariable long id) {
		return respuesta(fotoService.bytes(id, true));
	}

	// Todas las fotos se guardan como JPEG (ProcesadorImagenes), así que el tipo siempre es el mismo
	private static ResponseEntity<byte[]> respuesta(byte[] bytes) {
		return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CACHE).body(bytes);
	}
}
