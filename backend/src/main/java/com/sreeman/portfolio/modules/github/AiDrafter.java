package com.sreeman.portfolio.modules.github;

import com.sreeman.portfolio.common.exception.ConflictException;
import com.sreeman.portfolio.config.AppProperties;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Optional AI-assisted project draft. It only rewrites what the repository itself says (description, topics,
 * language, README) and is told never to add features or achievements. The result is saved as a DRAFT project
 * that the owner must review and publish; the API key never leaves the server.
 */
@Component
public class AiDrafter {

	public record Draft(String summary, String bodyMarkdown) {
	}

	private static final String SYSTEM = """
			You write short portfolio project descriptions from facts about a GitHub repository.
			Rules:
			- Use ONLY the facts given. Never invent features, metrics, users, awards or technologies.
			- If something is not stated in the facts, leave it out.
			- Write in plain, neutral English in the third person or without a subject. No marketing language.
			Output exactly this format and nothing else:
			SUMMARY: <one sentence, at most 280 characters>
			---
			<Markdown body, at most 250 words: what the project is, how it is built (only if stated), how to run it (only if stated)>
			""";

	private final AppProperties.Ai props;
	private final RestClient client;

	public AiDrafter(AppProperties props) {
		this.props = props.ai();
		this.client = RestClient.builder()
			.baseUrl(this.props == null || this.props.apiUrl() == null ? "https://api.anthropic.com" : this.props.apiUrl())
			.defaultHeader("anthropic-version", "2023-06-01")
			.build();
	}

	public boolean configured() {
		return props != null && props.apiKey() != null && !props.apiKey().isBlank();
	}

	@SuppressWarnings("unchecked")
	public Draft draft(String name, String description, String language, List<String> topics, String readme) {
		if (!configured()) {
			throw new ConflictException("AI drafting is not configured. Set ANTHROPIC_API_KEY on the backend.");
		}
		String facts = "Repository: " + name + "\nDescription: " + (description == null ? "(none)" : description)
				+ "\nPrimary language: " + (language == null ? "(unknown)" : language) + "\nTopics: "
				+ (topics == null || topics.isEmpty() ? "(none)" : String.join(", ", topics)) + "\n\nREADME:\n"
				+ (readme == null || readme.isBlank() ? "(no README)" : readme.substring(0, Math.min(readme.length(), 12_000)));
		Map<String, Object> request = Map.of("model", props.model(), "max_tokens", 1200, "system", SYSTEM, "messages",
				List.of(Map.of("role", "user", "content", facts)));
		try {
			Map<String, Object> response = client.post()
				.uri("/v1/messages")
				.header("x-api-key", props.apiKey())
				.body(request)
				.retrieve()
				.body(Map.class);
			List<Map<String, Object>> content = response == null ? List.of() : (List<Map<String, Object>>) response.get("content");
			String text = content == null || content.isEmpty() ? "" : String.valueOf(content.get(0).get("text"));
			return parse(text);
		}
		catch (RestClientException ex) {
			throw new ConflictException("The AI service could not draft this project (" + ex.getClass().getSimpleName() + ").");
		}
	}

	static Draft parse(String text) {
		String t = text == null ? "" : text.trim();
		int sep = t.indexOf("\n---");
		String head = sep < 0 ? t : t.substring(0, sep);
		String body = sep < 0 ? "" : t.substring(sep + 4).trim();
		String summary = head.replaceFirst("(?i)^SUMMARY:\\s*", "").trim();
		if (summary.isEmpty()) {
			throw new ConflictException("The AI service returned an empty draft.");
		}
		return new Draft(summary.substring(0, Math.min(300, summary.length())), body.isEmpty() ? null : body);
	}
}