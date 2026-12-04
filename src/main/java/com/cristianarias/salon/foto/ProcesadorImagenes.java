package com.cristianarias.salon.foto;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import org.springframework.stereotype.Component;

/**
 * Prepara las fotos que sube la dueña antes de guardarlas (HU-18).
 *
 * - Se valida el contenido real del archivo (JPEG o PNG), no su nombre ni su extensión.
 * - Se rechazan imágenes con demasiados píxeles para no agotar la memoria del servidor.
 * - Se corrige la orientación que guardan los celulares en los metadatos EXIF.
 * - Se reduce a un máximo de 1600 px y se genera una miniatura de 480 px, ambas en JPEG.
 *
 * Solo se usan clases del JDK (ImageIO y Java2D), sin librerías externas.
 */
@Component
public class ProcesadorImagenes {

	static final int LADO_MAXIMO = 1600;
	static final int LADO_MINIATURA = 480;
	// 50 megapíxeles: más que cualquier cámara de celular; evita "bombas" de descompresión
	static final long PIXELES_MAXIMOS = 50_000_000L;
	static final float CALIDAD_JPEG = 0.82f;

	private static final int ETIQUETA_ORIENTACION = 0x0112;

	public ImagenProcesada procesar(byte[] archivo) {
		if (archivo == null || archivo.length == 0) {
			throw new ImagenNoValidaException("Elige una foto para subir.");
		}
		try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(archivo))) {
			// Se detecta el formato por los primeros bytes del archivo ("número mágico")
			Iterator<ImageReader> lectores = entrada == null ? null : ImageIO.getImageReaders(entrada);
			if (lectores == null || !lectores.hasNext()) {
				throw new ImagenNoValidaException("El archivo no es una foto JPG o PNG.");
			}
			ImageReader lector = lectores.next();
			try {
				String formato = lector.getFormatName().toLowerCase();
				if (!formato.equals("jpeg") && !formato.equals("png")) {
					throw new ImagenNoValidaException("Solo se aceptan fotos JPG o PNG.");
				}
				lector.setInput(entrada, true, true);

				// Se leen las medidas antes de cargar la imagen completa en memoria
				int ancho = lector.getWidth(0);
				int alto = lector.getHeight(0);
				if ((long) ancho * alto > PIXELES_MAXIMOS) {
					throw new ImagenNoValidaException("La foto es demasiado grande. Prueba con una de menor resolución.");
				}

				// Si la foto es enorme, se lee saltando píxeles (submuestreo) para usar menos memoria;
				// se deja al menos el doble del tamaño final para que la reducción conserve la calidad
				ImageReadParam parametros = lector.getDefaultReadParam();
				int paso = Math.max(1, Math.max(ancho, alto) / (2 * LADO_MAXIMO));
				parametros.setSourceSubsampling(paso, paso, 0, 0);
				BufferedImage imagen = lector.read(0, parametros);

				int orientacion = formato.equals("jpeg") ? orientacionExif(archivo) : 1;
				imagen = orientar(aRgb(imagen), orientacion);

				BufferedImage grande = reducir(imagen, LADO_MAXIMO);
				BufferedImage miniatura = reducir(grande, LADO_MINIATURA);
				return new ImagenProcesada(aJpeg(grande), aJpeg(miniatura), grande.getWidth(), grande.getHeight());
			} finally {
				lector.dispose();
			}
		} catch (ImagenNoValidaException e) {
			throw e;
		} catch (IOException | RuntimeException e) {
			// Un archivo dañado puede fallar con distintas excepciones; para la dueña es el mismo caso
			throw new ImagenNoValidaException("No se pudo leer la foto. Prueba con otra imagen.");
		}
	}

	// Se pasa a RGB sin transparencia; las zonas transparentes de un PNG quedan en blanco
	static BufferedImage aRgb(BufferedImage origen) {
		if (origen.getType() == BufferedImage.TYPE_INT_RGB) {
			return origen;
		}
		BufferedImage destino = new BufferedImage(origen.getWidth(), origen.getHeight(), BufferedImage.TYPE_INT_RGB);
		Graphics2D g = destino.createGraphics();
		try {
			g.setColor(Color.WHITE);
			g.fillRect(0, 0, destino.getWidth(), destino.getHeight());
			g.drawImage(origen, 0, 0, null);
		} finally {
			g.dispose();
		}
		return destino;
	}

	/**
	 * Se gira o voltea la imagen según la etiqueta de orientación EXIF (valores 1 a 8).
	 * Los celulares guardan la foto "acostada" y anotan cómo debe mostrarse.
	 */
	static BufferedImage orientar(BufferedImage origen, int orientacion) {
		if (orientacion < 2 || orientacion > 8) {
			return origen;
		}
		int w = origen.getWidth();
		int h = origen.getHeight();
		boolean intercambia = orientacion >= 5;
		AffineTransform t = switch (orientacion) {
			case 2 -> new AffineTransform(-1, 0, 0, 1, w, 0); // espejo horizontal
			case 3 -> new AffineTransform(-1, 0, 0, -1, w, h); // 180°
			case 4 -> new AffineTransform(1, 0, 0, -1, 0, h); // espejo vertical
			case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0); // transpuesta
			case 6 -> new AffineTransform(0, 1, -1, 0, h, 0); // 90° a la derecha
			case 7 -> new AffineTransform(0, -1, -1, 0, h, w); // transversa
			default -> new AffineTransform(0, -1, 1, 0, 0, w); // 8: 90° a la izquierda
		};
		BufferedImage destino = new BufferedImage(intercambia ? h : w, intercambia ? w : h, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = destino.createGraphics();
		try {
			g.drawImage(origen, t, null);
		} finally {
			g.dispose();
		}
		return destino;
	}

	/**
	 * Se reduce la imagen para que su lado mayor no pase de "ladoMaximo".
	 * Se reduce a la mitad varias veces y luego se ajusta: da mejor calidad que un solo salto grande.
	 */
	static BufferedImage reducir(BufferedImage origen, int ladoMaximo) {
		int lado = Math.max(origen.getWidth(), origen.getHeight());
		if (lado <= ladoMaximo) {
			return origen;
		}
		double escala = (double) ladoMaximo / lado;
		int anchoFinal = Math.max(1, (int) Math.round(origen.getWidth() * escala));
		int altoFinal = Math.max(1, (int) Math.round(origen.getHeight() * escala));

		BufferedImage actual = origen;
		while (actual.getWidth() / 2 >= anchoFinal && actual.getHeight() / 2 >= altoFinal) {
			actual = escalar(actual, actual.getWidth() / 2, actual.getHeight() / 2);
		}
		return escalar(actual, anchoFinal, altoFinal);
	}

	private static BufferedImage escalar(BufferedImage origen, int ancho, int alto) {
		if (origen.getWidth() == ancho && origen.getHeight() == alto) {
			return origen;
		}
		BufferedImage destino = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = destino.createGraphics();
		try {
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			g.drawImage(origen, 0, 0, ancho, alto, null);
		} finally {
			g.dispose();
		}
		return destino;
	}

	// Se codifica en JPEG progresivo: en conexiones lentas la foto aparece borrosa y luego se define
	static byte[] aJpeg(BufferedImage imagen) throws IOException {
		ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpeg").next();
		ImageWriteParam parametros = escritor.getDefaultWriteParam();
		parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
		parametros.setCompressionQuality(CALIDAD_JPEG);
		parametros.setProgressiveMode(ImageWriteParam.MODE_DEFAULT);
		ByteArrayOutputStream salida = new ByteArrayOutputStream();
		try (ImageOutputStream destino = ImageIO.createImageOutputStream(salida)) {
			escritor.setOutput(destino);
			// Se escribe sin metadatos: así no se publican datos EXIF como la ubicación GPS de la foto
			escritor.write(null, new IIOImage(imagen, null, null), parametros);
		} finally {
			escritor.dispose();
		}
		return salida.toByteArray();
	}

	/**
	 * Se busca la etiqueta de orientación (0x0112) dentro del bloque EXIF (APP1) de un JPEG.
	 * Si el archivo no la tiene o está mal formado, se devuelve 1 (sin girar).
	 */
	static int orientacionExif(byte[] d) {
		try {
			if (d.length < 4 || (d[0] & 0xFF) != 0xFF || (d[1] & 0xFF) != 0xD8) {
				return 1;
			}
			int i = 2;
			while (i + 4 <= d.length) {
				if ((d[i] & 0xFF) != 0xFF) {
					return 1;
				}
				int marcador = d[i + 1] & 0xFF;
				if (marcador == 0xFF) {
					i++; // relleno entre segmentos
					continue;
				}
				// Al llegar a los datos de la imagen (SOS) o al final (EOI) ya no hay metadatos
				if (marcador == 0xDA || marcador == 0xD9) {
					return 1;
				}
				int largo = leer16(d, i + 2, false);
				int inicio = i + 4;
				if (marcador == 0xE1 && largo >= 8 && esExif(d, inicio)) {
					return leerOrientacion(d, inicio + 6, Math.min(d.length, i + 2 + largo));
				}
				i += 2 + largo;
			}
		} catch (IndexOutOfBoundsException e) {
			// Archivo truncado: se trata como si no tuviera orientación
		}
		return 1;
	}

	private static boolean esExif(byte[] d, int i) {
		return d[i] == 'E' && d[i + 1] == 'x' && d[i + 2] == 'i' && d[i + 3] == 'f' && d[i + 4] == 0 && d[i + 5] == 0;
	}

	// Se recorre el primer directorio (IFD0) del encabezado TIFF que va dentro del EXIF
	private static int leerOrientacion(byte[] d, int base, int fin) {
		boolean littleEndian;
		if (d[base] == 'I' && d[base + 1] == 'I') {
			littleEndian = true;
		} else if (d[base] == 'M' && d[base + 1] == 'M') {
			littleEndian = false;
		} else {
			return 1;
		}
		int directorio = base + leer32(d, base + 4, littleEndian);
		int entradas = leer16(d, directorio, littleEndian);
		for (int k = 0; k < entradas; k++) {
			int entrada = directorio + 2 + k * 12;
			if (entrada + 12 > fin) {
				return 1;
			}
			if (leer16(d, entrada, littleEndian) == ETIQUETA_ORIENTACION) {
				int valor = leer16(d, entrada + 8, littleEndian);
				return valor >= 1 && valor <= 8 ? valor : 1;
			}
		}
		return 1;
	}

	private static int leer16(byte[] d, int i, boolean littleEndian) {
		int a = d[i] & 0xFF;
		int b = d[i + 1] & 0xFF;
		return littleEndian ? (b << 8) | a : (a << 8) | b;
	}

	private static int leer32(byte[] d, int i, boolean littleEndian) {
		return littleEndian
				? leer16(d, i, true) | (leer16(d, i + 2, true) << 16)
				: (leer16(d, i, false) << 16) | leer16(d, i + 2, false);
	}
}
