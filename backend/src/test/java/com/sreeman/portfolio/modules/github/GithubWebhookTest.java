package com.sreeman.portfolio.modules.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeman.portfolio.support.IntegrationTest;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class GithubWebhookTest extends IntegrationTest {

	@MockitoBean
	private GithubClient client;

	private static String sign(String body, String secret) throws Exception {
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
	}

	private org.springframework.test.web.servlet.ResultActions send(String body, String signature, String event, String delivery) throws Exception {
		var req = post("/api/webhooks/github").contentType("application/json").content(body).header("X-GitHub-Event", event);
		if (signature != null) {
			req.header("X-Hub-Signature-256", signature);
		}
		if (delivery != null) {
			req.header("X-GitHub-Delivery", delivery);
		}
		return anonymous().perform(req);
	}

	@Test
	void rejectsMissingAndWrongSignatures() throws Exception {
		send("{}", null, "push", "d1").andExpect(status().isUnauthorized());
		send("{}", sign("{}", "wrong-secret"), "push", "d2").andExpect(status().isUnauthorized());
		send("{}", "sha256=zz", "push", "d3").andExpect(status().isUnauthorized());
	}

	@Test
	void validPingAndIgnoredEvents() throws Exception {
		send("{}", sign("{}", "test-webhook-secret"), "ping", "d4").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("pong"));
		send("{}", sign("{}", "test-webhook-secret"), "star", "d5").andExpect(jsonPath("$.status").value("ignored"));
	}

	@Test
	void validPushStartsOneSyncAndDuplicatesAreIgnored() throws Exception {
		when(client.configured()).thenReturn(true);
		when(client.fetchRepositories()).thenReturn(new GithubClient.Result(java.util.List.of(), 1, 4990));
		send("{}", sign("{}", "test-webhook-secret"), "push", "same").andExpect(status().isAccepted());
		send("{}", sign("{}", "test-webhook-secret"), "push", "same").andExpect(jsonPath("$.status").value("duplicate"));
		assertThat(jdbc.sql("SELECT count(*) FROM github_sync_logs WHERE trigger_type = 'WEBHOOK'").query(Long.class).single())
			.isEqualTo(1L);
	}
}