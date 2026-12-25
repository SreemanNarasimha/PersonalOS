package com.sreeman.portfolio.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeman.portfolio.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthIntegrationTest extends IntegrationTest {

	@Autowired
	private PasswordEncoder encoder;

	private boolean passwordChanged;

	@AfterEach
	void restorePassword() {
		if (passwordChanged) {
			jdbc.sql("UPDATE admin_users SET password_hash = :h WHERE email = :e")
				.param("h", encoder.encode(ADMIN_PASSWORD))
				.param("e", ADMIN_EMAIL)
				.update();
		}
	}

	@Test
	void bootstrapCreatedExactlyOneAdminWithBcryptHash() {
		var hashes = jdbc.sql("SELECT password_hash FROM admin_users").query(String.class).list();
		assertThat(hashes).hasSize(1);
		assertThat(hashes.getFirst()).startsWith("$2").doesNotContain(ADMIN_PASSWORD);
	}

	@Test
	void csrfEndpointIssuesReadableTokenCookie() throws Exception {
		Browser browser = anonymous();
		assertThat(browser.cookie("XSRF-TOKEN")).isNotBlank();
	}

	@Test
	void loginWithoutCsrfTokenIsForbidden() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
			.content(toJson(Map.of("email", ADMIN_EMAIL, "password", ADMIN_PASSWORD))))
			.andExpect(status().isForbidden())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/forbidden"));
	}

	@Test
	void loginSucceedsAndSessionAuthenticatesLaterRequests() throws Exception {
		Browser browser = anonymous();
		String preLoginToken = browser.cookie("XSRF-TOKEN");

		browser.send(HttpMethod.POST, "/api/auth/login", Map.of("email", "ADMIN@test.local", "password", ADMIN_PASSWORD))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value(ADMIN_EMAIL))
			.andExpect(jsonPath("$.displayName").value("Test Admin"))
			.andExpect(jsonPath("$.role").value("ADMIN"))
			.andExpect(jsonPath("$.lastLoginAt").isNotEmpty())
			.andExpect(jsonPath("$.passwordHash").doesNotExist());

		assertThat(browser.cookie("SESSION")).as("session cookie").isNotBlank();
		assertThat(browser.cookie("XSRF-TOKEN")).as("CSRF token rotated on login").isNotEqualTo(preLoginToken);

		browser.get("/api/auth/me").andExpect(status().isOk()).andExpect(jsonPath("$.email").value(ADMIN_EMAIL));
		browser.get("/api/admin/dashboard").andExpect(status().isOk());
		assertThat(jdbc.sql("SELECT count(*) FROM admin_activity WHERE action = 'LOGIN'").query(Long.class).single())
			.isEqualTo(1);
	}

	@Test
	void sessionCookieIsHttpOnly() throws Exception {
		Browser browser = anonymous();
		var response = mvc.perform(post("/api/auth/login")
			.cookie(new jakarta.servlet.http.Cookie("XSRF-TOKEN", browser.cookie("XSRF-TOKEN")))
			.header("X-XSRF-TOKEN", browser.cookie("XSRF-TOKEN"))
			.contentType(MediaType.APPLICATION_JSON)
			.content(toJson(Map.of("email", ADMIN_EMAIL, "password", ADMIN_PASSWORD))))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse();
		var setCookies = response.getHeaders("Set-Cookie");
		assertThat(setCookies).anySatisfy(c -> assertThat(c).startsWith("SESSION=").contains("HttpOnly")
			.contains("SameSite=Lax"));
	}

	@Test
	void wrongPasswordGivesGenericProblem() throws Exception {
		Browser browser = anonymous();
		browser.send(HttpMethod.POST, "/api/auth/login", Map.of("email", ADMIN_EMAIL, "password", "wrong-password!"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/invalid-credentials"))
			.andExpect(jsonPath("$.instance").value("/api/auth/login"));

		browser.send(HttpMethod.POST, "/api/auth/login", Map.of("email", "nobody@test.local", "password", "whatever-123"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/invalid-credentials"));
		assertThat(browser.cookie("SESSION")).isNull();
	}

	@Test
	void invalidLoginBodyIsValidationError() throws Exception {
		anonymous().send(HttpMethod.POST, "/api/auth/login", Map.of("email", "not-an-email", "password", ""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/validation"))
			.andExpect(jsonPath("$.errors[?(@.field == 'email')]").exists())
			.andExpect(jsonPath("$.errors[?(@.field == 'password')]").exists());
	}

	@Test
	void fiveFailuresLockTheAccountWithRetryAfter() throws Exception {
		Browser browser = anonymous();
		for (int i = 0; i < 5; i++) {
			browser.send(HttpMethod.POST, "/api/auth/login", Map.of("email", ADMIN_EMAIL, "password", "wrong-" + i))
				.andExpect(status().isUnauthorized());
		}
		// Even the right password is refused while locked
		browser.send(HttpMethod.POST, "/api/auth/login", Map.of("email", ADMIN_EMAIL, "password", ADMIN_PASSWORD))
			.andExpect(status().isTooManyRequests())
			.andExpect(header().exists("Retry-After"))
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/rate-limited"));
	}

	@Test
	void anonymousAdminRequestsGet401ProblemJson() throws Exception {
		mvc.perform(get("/api/admin/projects"))
			.andExpect(status().isUnauthorized())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/unauthenticated"));
		mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
	}

	@Test
	void adminWriteWithoutCsrfHeaderIsForbidden() throws Exception {
		Browser browser = admin();
		String token = browser.cookie("XSRF-TOKEN");
		browser.dropCookie("XSRF-TOKEN");
		browser.send(HttpMethod.PUT, "/api/admin/skills/order", Map.of("ids", java.util.List.of(1)))
			.andExpect(status().isForbidden());
		assertThat(token).isNotBlank();
	}

	@Test
	void logoutEndsTheSession() throws Exception {
		Browser browser = admin();
		String session = browser.cookie("SESSION");
		browser.send(HttpMethod.POST, "/api/auth/logout", null).andExpect(status().isNoContent());
		assertThat(browser.cookie("SESSION")).isNull();

		// Replaying the old cookie must not work either: the server-side session is gone
		mvc.perform(get("/api/auth/me").cookie(new jakarta.servlet.http.Cookie("SESSION", session)))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void changePasswordValidatesAndSignsOutOtherSessions() throws Exception {
		Browser first = admin();
		Browser second = admin();

		first.send(HttpMethod.PUT, "/api/auth/password",
				Map.of("currentPassword", "not-the-password", "newPassword", "another-long-password"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("currentPassword"));
		first.send(HttpMethod.PUT, "/api/auth/password",
				Map.of("currentPassword", ADMIN_PASSWORD, "newPassword", "short"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("newPassword"));

		first.send(HttpMethod.PUT, "/api/auth/password",
				Map.of("currentPassword", ADMIN_PASSWORD, "newPassword", "another-long-password"))
			.andExpect(status().isNoContent());
		passwordChanged = true;

		first.get("/api/auth/me").andExpect(status().isOk());
		second.get("/api/auth/me").andExpect(status().isUnauthorized());

		anonymous().send(HttpMethod.POST, "/api/auth/login", Map.of("email", ADMIN_EMAIL, "password", ADMIN_PASSWORD))
			.andExpect(status().isUnauthorized());
		anonymous()
			.send(HttpMethod.POST, "/api/auth/login",
					Map.of("email", ADMIN_EMAIL, "password", "another-long-password"))
			.andExpect(status().isOk());
	}

	@Test
	void healthIsPublicAndUnknownPathsAreDenied() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk());
		mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/public/does-not-exist")).andExpect(status().isNotFound());
	}
}
