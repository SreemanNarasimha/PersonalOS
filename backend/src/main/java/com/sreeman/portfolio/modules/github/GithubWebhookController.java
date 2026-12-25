package com.sreeman.portfolio.modules.github;

import com.sreeman.portfolio.config.AppProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * GitHub webhook. The HMAC-SHA256 signature is checked on the raw body before anything is parsed.
 * A valid {@code repository} or {@code push} event starts a normal sync, so new repositories still
 * land in the review queue and nothing is published automatically.
 */
@RestController
class GithubWebhookController {

	private static final Set<String> EVENTS = Set.of("repository", "push");

	private final String secret;
	private final GithubService service;
	private final GithubSyncRunner runner;
	/** Recent delivery ids, so a redelivery does not trigger a second sync. */
	private final Set<String> seen = Collections.newSetFromMap(new LinkedHashMap<String, Boolean>() {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
			return size() > 200;
		}
	});

	GithubWebhookController(AppProperties props, GithubService service, GithubSyncRunner runner) {
		this.secret = props.github() == null ? null : props.github().webhookSecret();
		this.service = service;
		this.runner = runner;
	}

	@PostMapping("/api/webhooks/github")
	ResponseEntity<Map<String, String>> receive(@RequestBody byte[] body,
			@RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
			@RequestHeader(value = "X-GitHub-Event", required = false) String event,
			@RequestHeader(value = "X-GitHub-Delivery", required = false) String delivery) {
		if (secret == null || secret.isBlank()) {
			return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("status", "webhook not configured"));
		}
		if (!validSignature(body, signature)) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("status", "invalid signature"));
		}
		if ("ping".equals(event)) {
			return ResponseEntity.ok(Map.of("status", "pong"));
		}
		if (event == null || !EVENTS.contains(event)) {
			return ResponseEntity.ok(Map.of("status", "ignored"));
		}
		if (delivery != null) {
			synchronized (seen) {
				if (!seen.add(delivery)) {
					return ResponseEntity.ok(Map.of("status", "duplicate"));
				}
			}
		}
		try {
			GithubSyncLog log = service.begin("WEBHOOK");
			runner.runAsync(log.getId());
			return ResponseEntity.accepted().body(Map.of("status", "sync started"));
		}
		catch (RuntimeException ex) {
			// a sync is already running or GitHub is not configured: GitHub should not retry
			return ResponseEntity.ok(Map.of("status", "skipped"));
		}
	}

	boolean validSignature(byte[] body, String header) {
		if (header == null || !header.startsWith("sha256=")) {
			return false;
		}
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			byte[] expected = mac.doFinal(body);
			byte[] given = hex(header.substring(7));
			return given != null && MessageDigest.isEqual(expected, given);
		}
		catch (java.security.GeneralSecurityException ex) {
			return false;
		}
	}

	private static byte[] hex(String s) {
		if (s.length() % 2 != 0) {
			return null;
		}
		byte[] out = new byte[s.length() / 2];
		for (int i = 0; i < out.length; i++) {
			int hi = Character.digit(s.charAt(2 * i), 16);
			int lo = Character.digit(s.charAt(2 * i + 1), 16);
			if (hi < 0 || lo < 0) {
				return null;
			}
			out[i] = (byte) (hi << 4 | lo);
		}
		return out;
	}
}