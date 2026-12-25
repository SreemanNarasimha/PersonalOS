package com.sreeman.portfolio.support;

import static org.assertj.core.api.Assertions.assertThat;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.sql.Connection;
import java.sql.ResultSet;
import org.junit.jupiter.api.Test;

/** Proves real PostgreSQL can start on this machine without Docker. */
class EmbeddedPostgresSmokeTest {

	@Test
	void startsPostgres17() throws Exception {
		try (EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
				Connection c = pg.getPostgresDatabase().getConnection();
				ResultSet rs = c.createStatement().executeQuery("show server_version")) {
			rs.next();
			assertThat(rs.getString(1)).startsWith("17.");
		}
	}
}
