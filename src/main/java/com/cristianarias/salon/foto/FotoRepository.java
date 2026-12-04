package com.cristianarias.salon.foto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * Acceso a la tabla "fotos" (HU-18) con JdbcTemplate.
 * No se usa una entidad JPA a propósito: así las listas nunca cargan las columnas BYTEA
 * y los bytes de una foto solo se leen cuando se van a enviar al navegador.
 */
@Repository
public class FotoRepository {

	private static final String COLUMNAS = "id, servicio_id, ancho, alto";

	private static final RowMapper<FotoInfo> MAPEO = (rs, fila) -> new FotoInfo(rs.getLong("id"),
			rs.getObject("servicio_id", Long.class), rs.getInt("ancho"), rs.getInt("alto"));

	private final JdbcTemplate jdbc;

	public FotoRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	public long guardarPortada(ImagenProcesada imagen) {
		return jdbc.queryForObject("""
				INSERT INTO fotos (servicio_id, datos, miniatura, ancho, alto, orden)
				VALUES (NULL, ?, ?, ?, ?, 0)
				RETURNING id
				""", Long.class, imagen.datos(), imagen.miniatura(), imagen.ancho(), imagen.alto());
	}

	// Se agrega al final de la galería del servicio
	public long guardarDeServicio(long servicioId, ImagenProcesada imagen) {
		return jdbc.queryForObject("""
				INSERT INTO fotos (servicio_id, datos, miniatura, ancho, alto, orden)
				VALUES (?, ?, ?, ?, ?, (SELECT COALESCE(MAX(orden), 0) + 1 FROM fotos WHERE servicio_id = ?))
				RETURNING id
				""", Long.class, servicioId, imagen.datos(), imagen.miniatura(), imagen.ancho(), imagen.alto(),
				servicioId);
	}

	public Optional<FotoInfo> portada() {
		return jdbc.query("SELECT " + COLUMNAS + " FROM fotos WHERE servicio_id IS NULL", MAPEO).stream().findFirst();
	}

	public Optional<FotoInfo> buscar(long id) {
		return jdbc.query("SELECT " + COLUMNAS + " FROM fotos WHERE id = ?", MAPEO, id).stream().findFirst();
	}

	public List<FotoInfo> deServicio(long servicioId) {
		return jdbc.query("SELECT " + COLUMNAS + " FROM fotos WHERE servicio_id = ? ORDER BY orden, id", MAPEO,
				servicioId);
	}

	// Todas las fotos de servicios en una sola consulta, agrupadas por servicio (evita N+1 en el catálogo)
	public Map<Long, List<FotoInfo>> deTodosLosServicios() {
		return jdbc.query("SELECT " + COLUMNAS + " FROM fotos WHERE servicio_id IS NOT NULL ORDER BY servicio_id, orden, id",
				MAPEO).stream()
				.collect(Collectors.groupingBy(FotoInfo::servicioId, LinkedHashMap::new, Collectors.toList()));
	}

	public int contarDeServicio(long servicioId) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM fotos WHERE servicio_id = ?", Integer.class, servicioId);
	}

	// Se elige la consulta según el tamaño pedido; el nombre de la columna nunca viene del usuario
	public Optional<byte[]> bytes(long id, boolean miniatura) {
		String sql = miniatura ? "SELECT miniatura FROM fotos WHERE id = ?" : "SELECT datos FROM fotos WHERE id = ?";
		return jdbc.query(sql, (rs, fila) -> rs.getBytes(1), id).stream().findFirst();
	}

	public boolean eliminar(long id) {
		return jdbc.update("DELETE FROM fotos WHERE id = ?", id) > 0;
	}

	public void eliminarPortada() {
		jdbc.update("DELETE FROM fotos WHERE servicio_id IS NULL");
	}

	// Se pone la foto antes que todas las demás de su servicio
	public void hacerPrincipal(long id, long servicioId) {
		jdbc.update("UPDATE fotos SET orden = (SELECT MIN(orden) - 1 FROM fotos WHERE servicio_id = ?) WHERE id = ?",
				servicioId, id);
	}
}
