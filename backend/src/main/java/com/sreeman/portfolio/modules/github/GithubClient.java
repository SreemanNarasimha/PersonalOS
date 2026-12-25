package com.sreeman.portfolio.modules.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.sreeman.portfolio.config.AppProperties;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Read-only GitHub REST client. The token stays on the server (never sent to the browser) and only
 * public repositories of the configured user are requested.
 */
@Component
public class GithubClient {

	public record Result(List<RemoteRepo> repos, int apiCalls, Integer rateLimitRemaining) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Owner(String login) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Remote(long id, String name, String full_name, String description, String html_url, String homepage,
			String language, List<String> topics, int stargazers_count, int forks_count, boolean fork, boolean archived,
			String default_branch, Instant pushed_at, Owner owner, @JsonProperty("private") boolean is_private) {
	}

	public record RemoteRepo(long id, String ownerLogin, String name, String fullName, String description, String htmlUrl,
			String homepage, String language, List<String> topics, int stars, int forks, boolean fork, boolean archived,
			String defaultBranch, Instant pushedAt) {

		static RemoteRepo of(Remote r) {
			return new RemoteRepo(r.id(), r.owner() == null ? "" : r.owner().login(), r.name(), r.full_name(),
					r.description(), r.html_url(), r.homepage(), r.language(), r.topics() == null ? List.of() : r.topics(), r.stargazers_count(),
					r.forks_count(), r.fork(), r.archived(), r.default_branch(), r.pushed_at());
		}
	}

	private final AppProperties.Github props;
	private final RestClient client;

	public GithubClient(AppProperties props) {
		this.props = props.github();
		RestClient.Builder b = RestClient.builder()
			.baseUrl(this.props.apiUrl())
			.defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
			.defaultHeader("X-GitHub-Api-Version", "2022-11-28");
		if (this.props.token() != null && !this.props.token().isBlank()) {
			b.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + this.props.token());
		}
		this.client = b.build();
	}

	public boolean configured() {
		return props.username() != null && !props.username().isBlank();
	}

	/** Lists the user's public, owned repositories (up to 10 pages of 100). Private repos are filtered out. */
	public Result fetchRepositories() {
		List<RemoteRepo> all = new ArrayList<>();
		int calls = 0;
		Integer remaining = null;
		for (int page = 1; page <= 10; page++) {
			final int pg = page;
			ResponseEntity<List<Remote>> res = client.get()
				.uri("/users/{u}/repos?type=owner&per_page=100&sort=pushed&page={p}", props.username(), pg)
				.retrieve()
				.toEntity(new ParameterizedTypeReference<>() {
				});
			calls++;
			String rl = res.getHeaders().getFirst("X-RateLimit-Remaining");
			if (rl != null) {
				remaining = Integer.valueOf(rl);
			}
			List<Remote> body = res.getBody() == null ? List.of() : res.getBody();
			body.stream().filter(r -> !r.is_private()).map(RemoteRepo::of).forEach(all::add);
			if (body.size() < 100) {
				break;
			}
		}
		return new Result(all, calls, remaining);
	}

	/** Fetches the README as raw Markdown, or null when the repository has none. */
	public String readme(String owner, String repo) {
		try {
			return client.get()
				.uri("/repos/{o}/{r}/readme", owner, repo)
				.header(HttpHeaders.ACCEPT, "application/vnd.github.raw+json")
				.retrieve()
				.body(String.class);
		}
		catch (org.springframework.web.client.HttpClientErrorException.NotFound ex) {
			return null;
		}
	}
}