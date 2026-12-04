package com.cristianarias.salon.foto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias del procesamiento de fotos (HU-18). No levantan Spring: solo usan el JDK.
 */
class ProcesadorImagenesTests {

	private final ProcesadorImagenes procesador = new ProcesadorImagenes();

	// Imagen de 200×100: mitad izquierda roja y mitad derecha azul, para saber hacia dónde giró
	static BufferedImage mitades() {
		BufferedImage imagen = new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = imagen.createGraphics();
		g.setColor(Color.RED);
		g.fillRect(0, 0, 100, 100);
		g.setColor(Color.BLUE);
		g.fillRect(100, 0, 100, 100);
		g.dispose();
		return imagen;
	}

	static byte[] codificar(BufferedImage imagen, String formato) throws IOException {
		ByteArrayOutputStream salida = new ByteArrayOutputStream();
		ImageIO.write(imagen, formato, salida);
		return salida.toByteArray();
	}

	// Se inserta un bloque EXIF mínimo (APP1) con la etiqueta de orientación justo después del inicio del JPEG
	static byte[] conOrientacion(byte[] jpeg, int orientacion) {
		byte[] tiff = { 'M', 'M', 0, 0x2A, 0, 0, 0, 8, // encabezado TIFF big endian; IFD0 en el byte 8
				0, 1, // una entrada
				0x01, 0x12, 0, 3, 0, 0, 0, 1, 0, (byte) orientacion, 0, 0, // 0x0112 = orientación, tipo SHORT
				0, 0, 0, 0 }; // no hay más directorios
		int largo = 2 + 6 + tiff.length;
		ByteArrayOutputStream salida = new ByteArrayOutputStream();
		salida.write(0xFF);
		salida.write(0xD8);
		salida.write(0xFF);
		salida.write(0xE1);
		salida.write(largo >> 8);
		salida.write(largo & 0xFF);
		salida.writeBytes("Exif".getBytes(StandardCharsets.US_ASCII));
		salida.write(0);
		salida.write(0);
		salida.writeBytes(tiff);
		salida.write(jpeg, 2, jpeg.length - 2);
		return salida.toByteArray();
	}

	static BufferedImage leer(byte[] bytes) throws IOException {
		return ImageIO.read(new ByteArrayInputStream(bytes));
	}

	static boolean esRojo(int rgb) {
		Color c = new Color(rgb);
		return c.getRed() > 200 && c.getBlue() < 60;
	}

	@Test
	void unaFotoPequenaConservaSuTamano() throws Exception {
		ImagenProcesada resultado = procesador.procesar(codificar(mitades(), "jpeg"));

		assertThat(resultado.ancho()).isEqualTo(200);
		assertThat(resultado.alto()).isEqualTo(100);
		assertThat(leer(resultado.datos())).isNotNull();
	}

	@Test
	void seGiraSegunLaOrientacionExif() throws Exception {
		// Orientación 6: la foto se guardó acostada y debe girarse 90° a la derecha
		ImagenProcesada resultado = procesador.procesar(conOrientacion(codificar(mitades(), "jpeg"), 6));

		assertThat(resultado.ancho()).isEqualTo(100);
		assertThat(resultado.alto()).isEqualTo(200);
		// La mitad izquierda (roja) queda arriba
		BufferedImage girada = leer(resultado.datos());
		assertThat(esRojo(girada.getRGB(50, 20))).isTrue();
		assertThat(esRojo(girada.getRGB(50, 180))).isFalse();
	}

	@Test
	void seLeeLaOrientacionDelExif() {
		byte[] jpeg = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xD9 };
		assertThat(ProcesadorImagenes.orientacionExif(conOrientacion(jpeg, 8))).isEqualTo(8);
		assertThat(ProcesadorImagenes.orientacionExif(jpeg)).isEqualTo(1);
		// Un archivo cortado no provoca errores: se trata como "sin girar"
		assertThat(ProcesadorImagenes.orientacionExif(Arrays.copyOf(conOrientacion(jpeg, 6), 20))).isEqualTo(1);
	}

	@Test
	void unaFotoGrandeSeReduceYSeGeneraLaMiniatura() throws Exception {
		// Se usa un tamaño moderado para no gastar mucha memoria en las pruebas
		BufferedImage grande = new BufferedImage(2400, 1800, BufferedImage.TYPE_INT_RGB);

		ImagenProcesada resultado = procesador.procesar(codificar(grande, "jpeg"));

		assertThat(resultado.ancho()).isEqualTo(1600);
		assertThat(resultado.alto()).isEqualTo(1200);
		BufferedImage miniatura = leer(resultado.miniatura());
		assertThat(miniatura.getWidth()).isEqualTo(480);
		assertThat(miniatura.getHeight()).isEqualTo(360);
	}

	@Test
	void laTransparenciaDeUnPngQuedaEnBlanco() throws Exception {
		BufferedImage transparente = new BufferedImage(50, 50, BufferedImage.TYPE_INT_ARGB);

		ImagenProcesada resultado = procesador.procesar(codificar(transparente, "png"));

		assertThat(new Color(leer(resultado.datos()).getRGB(25, 25))).isEqualTo(Color.WHITE);
	}

	@Test
	void seRechazaUnArchivoQueNoEsImagen() {
		byte[] texto = "esto no es una foto".getBytes(StandardCharsets.UTF_8);

		assertThatThrownBy(() -> procesador.procesar(texto))
				.isInstanceOf(ImagenNoValidaException.class)
				.hasMessageContaining("JPG o PNG");
	}

	@Test
	void seRechazaUnFormatoNoPermitido() throws Exception {
		byte[] gif = codificar(mitades(), "gif");

		assertThatThrownBy(() -> procesador.procesar(gif)).isInstanceOf(ImagenNoValidaException.class);
	}

	@Test
	void seRechazaUnaFotoDanada() throws Exception {
		byte[] cortada = Arrays.copyOf(codificar(mitades(), "jpeg"), 40);

		assertThatThrownBy(() -> procesador.procesar(cortada))
				.isInstanceOf(ImagenNoValidaException.class)
				.hasMessageContaining("No se pudo leer");
	}
}
