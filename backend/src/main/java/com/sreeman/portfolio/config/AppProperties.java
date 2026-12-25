package com.sreeman.portfolio.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Application settings bound from the {@code app.*} namespace (see application.yml). */
@ConfigurationProperties("app")
public record AppProperties(
		String frontendUrl,
		String revalidateSecret,
		List<String> corsAllowedOrigins,
		Admin admin,
		Login login,
		Contact contact,
		Storage storage,
		Github github,
		Ai ai) {

	public record Admin(String email, String initialPassword, String displayName) {
	}

	public record Login(int maxAttempts, Duration window) {
	}

	/**
	 * @param notifyTo where new-message notifications go; empty disables email
	 * @param mailFrom sender address (must be allowed by the SMTP provider)
	 * @param ipSalt secret mixed into stored IP hashes; random per start when empty
	 * @param maxPerWindow messages accepted per IP per window
	 */
	public record Contact(String notifyTo, String mailFrom, String ipSalt, int maxPerWindow, Duration window) {
	}

	/** Cloudinary is used only when all three credentials are set; otherwise files go to {@code localDir}. */
	public record Storage(String localDir, String cloudinaryCloudName, String cloudinaryApiKey, String cloudinaryApiSecret) {
	}

	/** @param token personal access token (read-only public repos is enough); empty disables sync */
	public record Github(String username, String token, String apiUrl, String webhookSecret) {
	}

	/** Optional AI drafting. The key stays on the server; empty disables the feature. */
	public record Ai(String apiKey, String model, String apiUrl) {
	}

	public boolean revalidationEnabled() {
		return frontendUrl != null && !frontendUrl.isBlank() && revalidateSecret != null && !revalidateSecret.isBlank();
	}
}
