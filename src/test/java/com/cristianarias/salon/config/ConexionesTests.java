package com.cristianarias.salon.config;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.cristianarias.salon.soporte.RelojDePrueba;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Se comprueba la configuración del pool de conexiones: no debe dejar conexiones abiertas en reposo
 * para que Neon pueda apagar su cómputo cuando nadie usa el sitio (ver docs/despliegue.md).
 */
@SpringBootTest
@Import(RelojDePrueba.class)
class ConexionesTests {

	@Autowired
	private DataSource dataSource;

	@Test
	void elPoolNoDejaConexionesAbiertasEnReposo() {
		HikariDataSource hikari = (HikariDataSource) dataSource;

		assertThat(hikari.getMinimumIdle()).isZero();
		assertThat(hikari.getIdleTimeout()).isEqualTo(60_000);
		assertThat(hikari.getMaximumPoolSize()).isEqualTo(5);
	}
}
