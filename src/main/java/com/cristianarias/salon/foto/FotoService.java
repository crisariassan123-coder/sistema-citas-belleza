package com.cristianarias.salon.foto;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cristianarias.salon.servicio.Servicio;
import com.cristianarias.salon.servicio.ServicioService;

/**
 * Reglas de las fotos del salón y de los trabajos (HU-18).
 */
@Service
@Transactional(readOnly = true)
public class FotoService {

	// Se limita la galería de cada servicio para cuidar el espacio gratuito de la base de datos
	public static final int MAXIMO_POR_SERVICIO = 6;

	private final FotoRepository fotoRepository;
	private final ProcesadorImagenes procesador;
	private final ServicioService servicioService;

	public FotoService(FotoRepository fotoRepository, ProcesadorImagenes procesador, ServicioService servicioService) {
		this.fotoRepository = fotoRepository;
		this.procesador = procesador;
		this.servicioService = servicioService;
	}

	public Optional<FotoInfo> portada() {
		return fotoRepository.portada();
	}

	public List<FotoInfo> deServicio(long servicioId) {
		return fotoRepository.deServicio(servicioId);
	}

	// Galerías de todos los servicios que tienen fotos, para el catálogo público y el panel
	public Map<Long, Galeria> galerias() {
		return fotoRepository.deTodosLosServicios().entrySet().stream()
				.collect(Collectors.toMap(Map.Entry::getKey, e -> new Galeria(e.getValue())));
	}

	public byte[] bytes(long id, boolean miniatura) {
		return fotoRepository.bytes(id, miniatura).orElseThrow(() -> new FotoNoEncontradaException(id));
	}

	// La nueva portada reemplaza a la anterior; el borrado y el alta van en la misma transacción
	@Transactional
	public long subirPortada(byte[] archivo) {
		ImagenProcesada imagen = procesador.procesar(archivo);
		fotoRepository.eliminarPortada();
		return fotoRepository.guardarPortada(imagen);
	}

	@Transactional
	public long subirDeServicio(long servicioId, byte[] archivo) {
		Servicio servicio = servicioService.obtener(servicioId);
		// Se revisa el límite antes de procesar la imagen, que es la parte costosa
		if (fotoRepository.contarDeServicio(servicioId) >= MAXIMO_POR_SERVICIO) {
			throw new ImagenNoValidaException("«" + servicio.getNombre() + "» ya tiene " + MAXIMO_POR_SERVICIO
					+ " fotos. Elimina una para subir otra.");
		}
		return fotoRepository.guardarDeServicio(servicioId, procesador.procesar(archivo));
	}

	@Transactional
	public void eliminar(long id) {
		if (!fotoRepository.eliminar(id)) {
			throw new FotoNoEncontradaException(id);
		}
	}

	@Transactional
	public void eliminarPortada() {
		fotoRepository.eliminarPortada();
	}

	@Transactional
	public void hacerPrincipal(long id) {
		FotoInfo foto = fotoRepository.buscar(id).orElseThrow(() -> new FotoNoEncontradaException(id));
		if (foto.servicioId() != null) {
			fotoRepository.hacerPrincipal(id, foto.servicioId());
		}
	}
}
