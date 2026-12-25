package com.sreeman.portfolio.modules.blog;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeman.portfolio.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BlogApiTest extends IntegrationTest {

	private static Map<String, Object> post(String title, String body) {
		return Map.of("title", title, "excerpt", "Short excerpt", "bodyMarkdown", body, "tags", java.util.List.of("Java", "java", "Spring"));
	}

	@Test
	void draftsStayPrivateUntilPublished() throws Exception {
		Browser b = admin();
		long id = ((Number) b.send(org.springframework.http.HttpMethod.POST, "/api/admin/blog", post("Hello World", "word ".repeat(450))).andExpect(status().isCreated())
			.andExpect(jsonPath("$.slug").value("hello-world")).andExpect(jsonPath("$.status").value("DRAFT"))
			.andExpect(jsonPath("$.readingMinutes").value(3)).andExpect(jsonPath("$.tags.length()").value(2))
			.andReturn().getResponse().getContentAsString().transform(s -> com.jayway.jsonpath.JsonPath.read(s, "$.id"))).longValue();

		anonymous().get("/api/public/blog").andExpect(jsonPath("$.totalItems").value(0));
		anonymous().get("/api/public/blog/hello-world").andExpect(status().isNotFound());

		b.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/admin/blog/" + id + "/publish"))
			.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));

		anonymous().get("/api/public/blog").andExpect(jsonPath("$.totalItems").value(1))
			.andExpect(jsonPath("$.items[0].slug").value("hello-world"));
		anonymous().get("/api/public/blog?tag=spring").andExpect(jsonPath("$.totalItems").value(1));
		anonymous().get("/api/public/blog?tag=missing").andExpect(jsonPath("$.totalItems").value(0));
		anonymous().get("/api/public/blog/hello-world").andExpect(status().isOk())
			.andExpect(jsonPath("$.bodyMarkdown").exists());
	}

	@Test
	void duplicateTitlesGetUniqueSlugsAndAdminRequiresLogin() throws Exception {
		Browser b = admin();
		b.send(org.springframework.http.HttpMethod.POST, "/api/admin/blog", post("Same", "body")).andExpect(jsonPath("$.slug").value("same"));
		b.send(org.springframework.http.HttpMethod.POST, "/api/admin/blog", post("Same", "body")).andExpect(jsonPath("$.slug").value("same-2"));
		anonymous().get("/api/admin/blog").andExpect(status().is4xxClientError());
	}
}