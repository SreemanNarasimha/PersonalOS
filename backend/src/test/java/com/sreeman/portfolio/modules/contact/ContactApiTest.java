package com.sreeman.portfolio.modules.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeman.portfolio.support.IntegrationTest;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.web.servlet.ResultActions;

class ContactApiTest extends IntegrationTest {

	@Autowired
	private ApplicationEvents events;

	private Map<String, Object> message() {
		Map<String, Object> body = new HashMap<>();
		body.put("name", "Ada Visitor");
		body.put("email", "ada@example.com");
		body.put("subject", "Internship opening");
		body.put("message", "Hello, I would like to talk about a role.");
		body.put("website", "");
		return body;
	}

	/** Anonymous browser request: no session, no CSRF token. */
	private ResultActions submit(Object body, String ip) throws Exception {
		return mvc.perform(post("/api/public/contact")
			.with(request -> {
				request.setRemoteAddr(ip);
				return request;
			})
			.header("User-Agent", "JUnit")
			.contentType(MediaType.APPLICATION_JSON)
			.content(toJson(body)));
	}

	private long storedCount() {
		return jdbc.sql("SELECT count(*) FROM contact_messages").query(Long.class).single();
	}

	@Test
	void anonymousSubmitIsStoredWithoutCsrf() throws Exception {
		submit(message(), "203.0.113.1").andExpect(status().isAccepted());

		var row = jdbc.sql("SELECT name, email, subject, state, notified, ip_hash, user_agent FROM contact_messages")
			.query()
			.singleRow();
		assertThat(row).containsEntry("name", "Ada Visitor")
			.containsEntry("email", "ada@example.com")
			.containsEntry("state", "UNREAD")
			.containsEntry("notified", false)
			.containsEntry("user_agent", "JUnit");
		assertThat((String) row.get("ip_hash")).hasSize(64).doesNotContain("203.0.113.1");
		assertThat(events.stream(ContactReceivedEvent.class)).hasSize(1);
	}

	@Test
	void honeypotIsAcceptedButDiscarded() throws Exception {
		Map<String, Object> bot = message();
		bot.put("website", "https://spam.example");
		submit(bot, "203.0.113.2").andExpect(status().isAccepted());
		assertThat(storedCount()).isZero();
		assertThat(events.stream(ContactReceivedEvent.class)).isEmpty();
	}

	@Test
	void validationMirrorsTheForm() throws Exception {
		Map<String, Object> bad = message();
		bad.put("name", "A");
		bad.put("email", "not-an-email");
		bad.put("message", "short");
		bad.put("subject", "line one\r\nBcc: victim@example.com");
		submit(bad, "203.0.113.3")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[*].field").value(hasItems("name", "email", "message", "subject")));
		assertThat(storedCount()).isZero();
	}

	@Test
	void threeMessagesPerHourPerIp() throws Exception {
		for (int i = 0; i < 3; i++) {
			submit(message(), "198.51.100.7").andExpect(status().isAccepted());
		}
		submit(message(), "198.51.100.7")
			.andExpect(status().isTooManyRequests())
			.andExpect(header().exists("Retry-After"))
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/rate-limited"));
		submit(message(), "198.51.100.8").andExpect(status().isAccepted());
		assertThat(storedCount()).isEqualTo(4);
	}

	@Test
	void adminCanListReadArchiveAndDelete() throws Exception {
		submit(message(), "203.0.113.10");
		Map<String, Object> second = message();
		second.put("name", "Grace Visitor");
		submit(second, "203.0.113.11");

		mvc.perform(get("/api/admin/messages")).andExpect(status().isUnauthorized());

		Browser admin = admin();
		admin.get("/api/admin/dashboard").andExpect(jsonPath("$.unreadMessages").value(2));
		admin.get("/api/admin/messages")
			.andExpect(jsonPath("$.items[*].name").value(contains("Grace Visitor", "Ada Visitor")))
			.andExpect(jsonPath("$.items[0].state").value("UNREAD"))
			.andExpect(jsonPath("$.items[0].notified").value(false))
			.andExpect(jsonPath("$.items[0].ipHash").doesNotExist())
			.andExpect(jsonPath("$.totalItems").value(2));

		long id = body(admin.get("/api/admin/messages?state=UNREAD&size=1")).get("items").get(0).get("id").asLong();
		admin.send(HttpMethod.PATCH, "/api/admin/messages/" + id, Map.of("state", "READ"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.state").value("READ"));
		admin.get("/api/admin/messages?state=UNREAD").andExpect(jsonPath("$.items", hasSize(1)));
		admin.get("/api/admin/dashboard").andExpect(jsonPath("$.unreadMessages").value(1));
		admin.get("/api/admin/messages/" + id).andExpect(jsonPath("$.message").isNotEmpty());

		admin.send(HttpMethod.PATCH, "/api/admin/messages/" + id, Map.of("state", "SPAM"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("state"));

		admin.send(HttpMethod.DELETE, "/api/admin/messages/" + id, null).andExpect(status().isNoContent());
		admin.get("/api/admin/messages/" + id).andExpect(status().isNotFound());
	}
}
