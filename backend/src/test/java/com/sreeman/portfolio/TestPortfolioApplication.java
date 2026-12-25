package com.sreeman.portfolio;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.springframework.boot.SpringApplication;

/**
 * Runs the backend locally without Docker or an installed PostgreSQL:
 * {@code .\mvnw.cmd spring-boot:test-run}
 *
 * <p>Starts PostgreSQL 17 on port 54329 with data kept in {@code backend/.local/pgdata}
 * (git-ignored), then starts the app against it. Set SPRING_DATASOURCE_URL to use
 * a real database instead.
 *
 * <p>If ADMIN_EMAIL / ADMIN_INITIAL_PASSWORD are not set, a local admin is created
 * on first start with a random password that is printed once to the console.
 */
public class TestPortfolioApplication {

	private static final int PORT = 54329;

	public static void main(String[] args) throws Exception {
		if (System.getenv("SPRING_DATASOURCE_URL") == null) {
			Path data = Path.of(".local", "pgdata").toAbsolutePath();
			Files.createDirectories(data);
			EmbeddedPostgres pg = EmbeddedPostgres.builder()
				.setPort(PORT)
				.setDataDirectory(data)
				.setCleanDataDirectory(false)
				.start();
			Runtime.getRuntime().addShutdownHook(new Thread(() -> {
				try {
					pg.close();
				}
				catch (Exception ignored) {
					// JVM is exiting
				}
			}));
			System.setProperty("spring.datasource.url", pg.getJdbcUrl("postgres", "postgres"));
			System.setProperty("spring.datasource.username", "postgres");
			System.setProperty("spring.datasource.password", "postgres");
			System.out.println("Local PostgreSQL 17 on port " + PORT + ", data in " + data);
		}
		if (isBlank(System.getenv("ADMIN_EMAIL")) && isBlank(System.getenv("ADMIN_INITIAL_PASSWORD"))) {
			byte[] bytes = new byte[12];
			new SecureRandom().nextBytes(bytes);
			String password = HexFormat.of().formatHex(bytes);
			System.setProperty("app.admin.email", "admin@localhost.test");
			System.setProperty("app.admin.initial-password", password);
			System.out.println("If no admin exists yet, one is created now: admin@localhost.test / " + password);
		}
		SpringApplication.run(PortfolioApplication.class, args);
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}
