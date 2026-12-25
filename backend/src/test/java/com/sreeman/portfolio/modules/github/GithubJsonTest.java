package com.sreeman.portfolio.modules.github;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** GitHub's real field names (such as "private") must map; a missing primitive fails under Jackson 3. */
class GithubJsonTest {

	private static final String SAMPLE = """
			[{"id":1,"name":"a","full_name":"o/a","private":false,"owner":{"login":"o","id":5},
			"html_url":"https://github.com/o/a","description":null,"fork":false,"homepage":"","language":null,
			"stargazers_count":0,"forks_count":0,"archived":false,"pushed_at":"2024-05-26T07:02:05Z",
			"default_branch":"main","license":null}]
			""";

	@Test
	void parsesRealGithubShape() {
		List<GithubClient.Remote> repos = JsonMapper.builder().build().readValue(SAMPLE, new TypeReference<>() {
		});
		assertThat(repos).hasSize(1);
		assertThat(repos.get(0).is_private()).isFalse();
		assertThat(GithubClient.RemoteRepo.of(repos.get(0)).topics()).isEmpty();
	}
}