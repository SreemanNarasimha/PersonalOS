package com.sreeman.portfolio.modules.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeman.portfolio.support.IntegrationTest;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class GithubApiTest extends IntegrationTest {

	@MockitoBean
	private GithubClient client;

	@Autowired
	private GithubService service;

	private static GithubClient.RemoteRepo repo(long id, String name, boolean fork) {
		return new GithubClient.RemoteRepo(id, "owner", name, "owner/" + name, "A " + name + " repo",
				"https://github.com/owner/" + name, "https://" + name + ".example.com", "Java", List.of("spring-boot"), 3, 1,
				fork, false, "main", Instant.parse("2026-01-01T00:00:00Z"));
	}

	@BeforeEach
	void configured() {
		when(client.configured()).thenReturn(true);
	}

	private void sync(GithubClient.RemoteRepo... repos) {
		when(client.fetchRepositories()).thenReturn(new GithubClient.Result(List.of(repos), 1, 4990));
		service.run(service.begin("MANUAL").getId());
	}

	@Test
	void syncQueuesNewRepositoriesForReviewAndNeverPublishes() throws Exception {
		Browser b = admin();
		sync(repo(1, "alpha", false), repo(2, "forked", true));
		assertThat(jdbc.sql("SELECT count(*) FROM projects").query(Long.class).single()).isZero();
		b.get("/api/admin/github/repositories").andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].reviewState").value("NEW"))
			.andExpect(jsonPath("$.items[0].isFork").value(false));
		b.get("/api/admin/github/repositories?includeForks=true").andExpect(jsonPath("$.totalItems").value(2));
		b.get("/api/admin/github/sync-logs").andExpect(jsonPath("$.items[0].status").value("SUCCESS"))
			.andExpect(jsonPath("$.items[0].reposAdded").value(2));
		b.get("/api/admin/dashboard").andExpect(jsonPath("$.reposAwaitingReview").value(2))
			.andExpect(jsonPath("$.lastSync.status").value("SUCCESS"));
	}

	@Test
	void resyncKeepsReviewStateAndMarksMissingRepositoriesRemoved() throws Exception {
		Browser b = admin();
		sync(repo(1, "alpha", false), repo(3, "gamma", false));
		long id = jdbc.sql("SELECT id FROM github_repositories WHERE github_id = 1").query(Long.class).single();
		b.perform(patch("/api/admin/github/repositories/" + id).contentType("application/json")
			.content("{\"reviewState\":\"IGNORED\"}")).andExpect(status().isOk());
		sync(repo(1, "alpha-renamed", false));
		var row = jdbc.sql("SELECT name, review_state FROM github_repositories WHERE github_id = 1").query().singleRow();
		assertThat(row).containsEntry("name", "alpha-renamed").containsEntry("review_state", "IGNORED");
		assertThat(jdbc.sql("SELECT removed_at IS NOT NULL FROM github_repositories WHERE github_id = 3")
			.query(Boolean.class).single()).isTrue();
	}

	@Test
	void importCreatesDraftLinkedProjectOnce() throws Exception {
		Browser b = admin();
		sync(repo(1, "my-cool-app", false));
		long id = jdbc.sql("SELECT id FROM github_repositories").query(Long.class).single();
		b.perform(post("/api/admin/github/import/" + id)).andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("DRAFT")).andExpect(jsonPath("$.title").value("My cool app"))
			.andExpect(jsonPath("$.githubUrl").value("https://github.com/owner/my-cool-app"));
		b.get("/api/admin/github/repositories/" + id).andExpect(jsonPath("$.reviewState").value("IMPORTED"));
		b.perform(post("/api/admin/github/import/" + id)).andExpect(status().isConflict());
		assertThat(jdbc.sql("SELECT github_repository_id FROM projects").query(Long.class).single()).isEqualTo(id);
		mvc.perform(get("/api/public/projects")).andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void failedSyncIsLoggedAndSecondRunWhileRunningIsRejected() throws Exception {
		Browser b = admin();
		when(client.fetchRepositories()).thenThrow(new IllegalStateException("boom"));
		GithubSyncLog log = service.begin("MANUAL");
		b.perform(post("/api/admin/github/sync")).andExpect(status().isConflict());
		service.run(log.getId());
		b.get("/api/admin/github/sync-logs").andExpect(jsonPath("$.items[0].status").value("FAILED"));
	}

	@Test
	void endpointsRequireLogin() throws Exception {
		mvc.perform(get("/api/admin/github/repositories")).andExpect(status().isUnauthorized());
	}
}