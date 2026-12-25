package com.sreeman.portfolio.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeman.portfolio.modules.contact.ContactService;
import com.sreeman.portfolio.security.LoginRateLimiter;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Base for full-stack tests: real PostgreSQL 17 (embedded, no Docker), Flyway
 * migrations, Hibernate schema validation, the real security filter chain and
 * Spring Session JDBC. One database and one Spring context serve every test class.
 */
@SpringBootTest(properties = {
		"app.admin.email=" + IntegrationTest.ADMIN_EMAIL,
		"app.admin.initial-password=" + IntegrationTest.ADMIN_PASSWORD,
		"app.admin.display-name=Test Admin",
		"app.revalidate-secret=",
		"app.storage.local-dir=target/test-uploads",
		"app.github.webhook-secret=test-webhook-secret" })
@AutoConfigureMockMvc
@RecordApplicationEvents
public abstract class IntegrationTest {

	public static final String ADMIN_EMAIL = "admin@test.local";
	public static final String ADMIN_PASSWORD = "correct-horse-battery";

	/** Content tables wiped before each test; admin_users, sessions and Flyway history are kept. */
	private static final List<String> CONTENT_TABLES = List.of("project_images", "project_technologies",
			"experience_technologies", "projects", "experience", "education", "achievements", "skills",
			"technologies", "profile", "resumes", "contact_messages", "admin_activity", "media_assets", "github_repositories", "github_sync_logs", "blog_posts");

	private static final EmbeddedPostgres POSTGRES = startPostgres();

	private static EmbeddedPostgres startPostgres() {
		try {
			EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
			Runtime.getRuntime().addShutdownHook(new Thread(() -> {
				try {
					pg.close();
				}
				catch (IOException ignored) {
					// best effort on JVM exit
				}
			}));
			return pg;
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Could not start embedded PostgreSQL", ex);
		}
	}

	@DynamicPropertySource
	static void datasource(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
		registry.add("spring.datasource.username", () -> "postgres");
		registry.add("spring.datasource.password", () -> "postgres");
	}

	@Autowired
	protected MockMvc mvc;

	@Autowired
	protected JsonMapper json;

	@Autowired
	protected JdbcClient jdbc;

	@Autowired
	private LoginRateLimiter rateLimiter;

	@Autowired
	private ContactService contactService;

	@BeforeEach
	void cleanDatabase() {
		jdbc.sql("TRUNCATE " + String.join(", ", CONTENT_TABLES) + " RESTART IDENTITY CASCADE").update();
		rateLimiter.clear();
		contactService.resetRateLimit();
	}

	// ===== Helpers =====

	protected JsonNode body(ResultActions result) throws Exception {
		return json.readTree(result.andReturn().getResponse().getContentAsString());
	}

	protected String toJson(Object value) {
		return json.writeValueAsString(value);
	}

	/** Inserts a media row directly (uploads arrive in a later phase). Returns its id. */
	protected long insertImage(String publicId) {
		return jdbc.sql("""
				INSERT INTO media_assets (public_id, url, resource_type, mime_type, purpose, size_bytes, width, height, alt_text)
				VALUES (:pid, :url, 'IMAGE', 'image/png', 'PROJECT', 1024, 800, 600, 'Screenshot')
				RETURNING id""")
			.param("pid", publicId)
			.param("url", "https://res.cloudinary.com/demo/image/upload/" + publicId + ".png")
			.query(Long.class)
			.single();
	}

	/** Fetches a CSRF token as an anonymous browser would. */
	protected Browser anonymous() throws Exception {
		Browser browser = new Browser();
		browser.absorb(mvc.perform(get("/api/auth/csrf")).andExpect(status().isNoContent()).andReturn().getResponse());
		return browser;
	}

	/** A signed-in admin browser session. */
	protected Browser admin() throws Exception {
		Browser browser = anonymous();
		browser.perform(post("/api/auth/login")
			.contentType(MediaType.APPLICATION_JSON)
			.content(toJson(Map.of("email", ADMIN_EMAIL, "password", ADMIN_PASSWORD))))
			.andExpect(status().isOk());
		return browser;
	}

	/**
	 * Minimal cookie jar: MockMvc does not keep cookies between requests, so this
	 * carries SESSION and XSRF-TOKEN forward and echoes the token in X-XSRF-TOKEN,
	 * the way the frontend does.
	 */
	public class Browser {

		private final Map<String, Cookie> cookies = new HashMap<>();

		public ResultActions perform(org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
			if (!cookies.isEmpty()) {
				request.cookie(cookies.values().toArray(Cookie[]::new));
			}
			Cookie xsrf = cookies.get("XSRF-TOKEN");
			if (xsrf != null) {
				request.header("X-XSRF-TOKEN", xsrf.getValue());
			}
			ResultActions result = mvc.perform(request);
			absorb(result.andReturn().getResponse());
			return result;
		}

		public ResultActions get(String url) throws Exception {
			return perform(MockMvcRequestBuilders.get(url));
		}

		public ResultActions send(HttpMethod method, String url, Object body) throws Exception {
			MockHttpServletRequestBuilder request = MockMvcRequestBuilders.request(method, url);
			if (body != null) {
				request.contentType(MediaType.APPLICATION_JSON).content(body instanceof String s ? s : toJson(body));
			}
			return perform(request);
		}

		public String cookie(String name) {
			Cookie c = cookies.get(name);
			return c == null ? null : c.getValue();
		}

		public void dropCookie(String name) {
			cookies.remove(name);
		}

		/** Later Set-Cookie headers win; an expired cookie removes the entry. */
		void absorb(MockHttpServletResponse response) {
			Arrays.stream(response.getCookies()).forEach(c -> {
				if (c.getMaxAge() == 0 || c.getValue() == null || c.getValue().isEmpty()) {
					cookies.remove(c.getName());
				}
				else {
					cookies.put(c.getName(), c);
				}
			});
		}
	}
}
