package com.sreeman.portfolio.modules.projects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeman.portfolio.common.revalidation.ContentChangedEvent;
import com.sreeman.portfolio.support.IntegrationTest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.event.ApplicationEvents;

class ProjectApiTest extends IntegrationTest {

	@Autowired
	private ApplicationEvents events;

	private Browser admin;

	@BeforeEach
	void signIn() throws Exception {
		admin = admin();
	}

	private Map<String, Object> request(String title) {
		Map<String, Object> body = new HashMap<>();
		body.put("title", title);
		body.put("summary", "Summary of " + title);
		body.put("category", "FULL_STACK");
		body.put("technologies", List.of("Java", "Spring Boot", "React"));
		return body;
	}

	private long create(Map<String, Object> body) throws Exception {
		return body(admin.send(HttpMethod.POST, "/api/admin/projects", body).andExpect(status().isCreated()))
			.get("id").asLong();
	}

	private Set<String> revalidatedTags() {
		return events.stream(ContentChangedEvent.class).flatMap(e -> e.tags().stream()).collect(Collectors.toSet());
	}

	@Test
	void createdProjectIsDraftAndHiddenFromPublic() throws Exception {
		admin.send(HttpMethod.POST, "/api/admin/projects", request("Lumora"))
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/admin/projects/")))
			.andExpect(jsonPath("$.status").value("DRAFT"))
			.andExpect(jsonPath("$.slug").value("lumora"))
			.andExpect(jsonPath("$.publishedAt").doesNotExist())
			.andExpect(jsonPath("$.technologies[*].name").value(contains("Java", "Spring Boot", "React")))
			.andExpect(jsonPath("$.technologies[*].slug").value(contains("java", "spring-boot", "react")))
			.andExpect(jsonPath("$.liveUrl").value(org.hamcrest.Matchers.nullValue()));

		mvc.perform(get("/api/public/projects")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/public/projects/lumora")).andExpect(status().isNotFound());
		assertThat(revalidatedTags()).as("drafts never touch the public cache").isEmpty();
	}

	@Test
	void publishMakesProjectPublicAndRevalidates() throws Exception {
		long id = create(request("Lumora"));
		admin.send(HttpMethod.PATCH, "/api/admin/projects/" + id + "/publish", null)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("PUBLISHED"))
			.andExpect(jsonPath("$.publishedAt").isNotEmpty());

		assertThat(revalidatedTags()).contains("projects", "project:lumora", "technologies");

		mvc.perform(get("/api/public/projects"))
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].slug").value("lumora"))
			.andExpect(jsonPath("$[0].status").doesNotExist());
		mvc.perform(get("/api/public/projects/lumora"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Lumora"))
			.andExpect(jsonPath("$.github").value(org.hamcrest.Matchers.nullValue()))
			.andExpect(jsonPath("$.images", hasSize(0)));
		mvc.perform(get("/api/public/projects/slugs")).andExpect(jsonPath("$", contains("lumora")));
		mvc.perform(get("/api/public/technologies"))
			.andExpect(jsonPath("$[*].slug").value(contains("java", "react", "spring-boot")));
	}

	@Test
	void publicListFiltersByCategoryAndTechnology() throws Exception {
		long lumora = create(request("Lumora"));
		Map<String, Object> hrms = request("HRMS");
		hrms.put("category", "BACKEND");
		hrms.put("technologies", List.of("java", "PostgreSQL")); // reuses "Java" case-insensitively
		long hrmsId = create(hrms);
		for (long id : List.of(lumora, hrmsId)) {
			admin.send(HttpMethod.PATCH, "/api/admin/projects/" + id + "/publish", null).andExpect(status().isOk());
		}

		mvc.perform(get("/api/public/projects?category=BACKEND")).andExpect(jsonPath("$[*].slug").value(contains("hrms")));
		mvc.perform(get("/api/public/projects?technology=react")).andExpect(jsonPath("$[*].slug").value(contains("lumora")));
		mvc.perform(get("/api/public/projects?technology=java")).andExpect(jsonPath("$", hasSize(2)));
		mvc.perform(get("/api/public/projects?category=NOPE")).andExpect(status().isBadRequest());
		assertThat(jdbc.sql("SELECT count(*) FROM technologies WHERE lower(name) = 'java'").query(Long.class).single())
			.isEqualTo(1);
	}

	@Test
	void featuredProjectsComeFirstThenDisplayOrder() throws Exception {
		long a = create(request("Alpha"));
		long b = create(request("Beta"));
		long c = create(request("Gamma"));
		for (long id : List.of(a, b, c)) {
			admin.send(HttpMethod.PATCH, "/api/admin/projects/" + id + "/publish", null);
		}
		admin.send(HttpMethod.PUT, "/api/admin/projects/order", Map.of("ids", List.of(c, b, a)))
			.andExpect(status().isNoContent());
		admin.send(HttpMethod.PATCH, "/api/admin/projects/" + a + "/featured", Map.of("featured", true))
			.andExpect(jsonPath("$.featured").value(true));

		mvc.perform(get("/api/public/projects")).andExpect(jsonPath("$[*].slug").value(contains("alpha", "gamma", "beta")));

		admin.send(HttpMethod.PUT, "/api/admin/projects/order", Map.of("ids", List.of(a, a)))
			.andExpect(status().isBadRequest());
		admin.send(HttpMethod.PUT, "/api/admin/projects/order", Map.of("ids", List.of(a, 999)))
			.andExpect(status().isBadRequest());
	}

	@Test
	void validationErrorsListEveryField() throws Exception {
		Map<String, Object> bad = new HashMap<>();
		bad.put("title", " ");
		bad.put("summary", "x".repeat(301));
		bad.put("githubUrl", "javascript:alert(1)");
		bad.put("slug", "Not A Slug");
		bad.put("startedOn", "2026-03-01");
		bad.put("completedOn", "2026-01-01");

		admin.send(HttpMethod.POST, "/api/admin/projects", bad)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/validation"))
			.andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.hasItems("title", "summary",
					"githubUrl", "slug", "category", "dateRangeValid")));

		admin.send(HttpMethod.POST, "/api/admin/projects", "{\"title\":\"X\",\"summary\":\"Y\",\"category\":\"NOPE\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/validation"))
			.andExpect(jsonPath("$.errors[0].field").value("category"));

		admin.send(HttpMethod.POST, "/api/admin/projects", "{not json")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/malformed-request"));
	}

	@Test
	void slugsAreGeneratedUniqueAndProtectedOncePublished() throws Exception {
		long first = create(request("Asset Management System"));
		long second = create(request("Asset Management System"));
		admin.get("/api/admin/projects/" + second).andExpect(jsonPath("$.slug").value("asset-management-system-2"));

		Map<String, Object> explicit = request("Other");
		explicit.put("slug", "asset-management-system");
		admin.send(HttpMethod.POST, "/api/admin/projects", explicit)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/conflict"));

		admin.get("/api/admin/projects/slug-available?slug=asset-management-system")
			.andExpect(jsonPath("$.available").value(false));
		admin.get("/api/admin/projects/slug-available?slug=asset-management-system&excludeId=" + first)
			.andExpect(jsonPath("$.available").value(true));
		admin.get("/api/admin/projects/slug-available?slug=Bad Slug").andExpect(status().isBadRequest());

		admin.send(HttpMethod.PATCH, "/api/admin/projects/" + first + "/publish", null);
		Map<String, Object> rename = request("Asset Management System");
		rename.put("slug", "ams");
		admin.send(HttpMethod.PUT, "/api/admin/projects/" + first, rename).andExpect(status().isConflict());

		rename.put("confirmSlugChange", true);
		events.clear();
		admin.send(HttpMethod.PUT, "/api/admin/projects/" + first, rename)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.slug").value("ams"));
		assertThat(revalidatedTags()).contains("project:ams", "project:asset-management-system");
		mvc.perform(get("/api/public/projects/asset-management-system")).andExpect(status().isNotFound());
		mvc.perform(get("/api/public/projects/ams")).andExpect(status().isOk());
	}

	@Test
	void updateReplacesTechnologiesInOrder() throws Exception {
		long id = create(request("Lumora"));
		Map<String, Object> body = request("Lumora");
		body.put("technologies", List.of("React", "Java", "Docker"));
		body.put("liveUrl", "https://lumora.example.com");
		admin.send(HttpMethod.PUT, "/api/admin/projects/" + id, body)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.technologies[*].name").value(contains("React", "Java", "Docker")))
			.andExpect(jsonPath("$.liveUrl").value("https://lumora.example.com"));
	}

	@Test
	void screenshotsAreReplacedAsAnOrderedList() throws Exception {
		long id = create(request("Lumora"));
		long img1 = insertImage("p/one");
		long img2 = insertImage("p/two");

		admin.send(HttpMethod.PUT, "/api/admin/projects/" + id + "/images",
				Map.of("images", List.of(Map.of("mediaId", img1, "caption", "Home"), Map.of("mediaId", img2))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.images[*].media.id").value(contains((int) img1, (int) img2)))
			.andExpect(jsonPath("$.images[0].caption").value("Home"))
			.andExpect(jsonPath("$.images[0].media.url").value(org.hamcrest.Matchers.startsWith("https://")));

		admin.send(HttpMethod.PUT, "/api/admin/projects/" + id + "/images",
				Map.of("images", List.of(Map.of("mediaId", img2, "caption", "Cart"), Map.of("mediaId", img1))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.images[*].media.id").value(contains((int) img2, (int) img1)))
			.andExpect(jsonPath("$.images[0].caption").value("Cart"));

		admin.send(HttpMethod.PUT, "/api/admin/projects/" + id + "/images",
				Map.of("images", List.of(Map.of("mediaId", 9999))))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("images[0].mediaId"));

		admin.send(HttpMethod.PUT, "/api/admin/projects/" + id + "/images", Map.of("images", List.of()))
			.andExpect(jsonPath("$.images", hasSize(0)));
	}

	@Test
	void unpublishArchiveAndDelete() throws Exception {
		long id = create(request("SSE Project"));
		admin.send(HttpMethod.PATCH, "/api/admin/projects/" + id + "/publish", null);
		String publishedAt = body(admin.get("/api/admin/projects/" + id)).get("publishedAt").asString();

		admin.send(HttpMethod.PATCH, "/api/admin/projects/" + id + "/unpublish", null)
			.andExpect(jsonPath("$.status").value("DRAFT"));
		mvc.perform(get("/api/public/projects/sse-project")).andExpect(status().isNotFound());

		admin.send(HttpMethod.PATCH, "/api/admin/projects/" + id + "/publish", null)
			.andExpect(jsonPath("$.publishedAt").value(publishedAt)); // first publication date is kept

		admin.send(HttpMethod.PATCH, "/api/admin/projects/" + id + "/archive", null)
			.andExpect(jsonPath("$.status").value("ARCHIVED"));
		mvc.perform(get("/api/public/projects")).andExpect(jsonPath("$", hasSize(0)));

		admin.send(HttpMethod.DELETE, "/api/admin/projects/" + id, null).andExpect(status().isNoContent());
		admin.get("/api/admin/projects/" + id)
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.type").value("https://sreemanos.dev/problems/not-found"));
		admin.send(HttpMethod.DELETE, "/api/admin/projects/" + id, null).andExpect(status().isNotFound());
	}

	@Test
	void adminSearchPagesAndFilters() throws Exception {
		for (String t : List.of("Lumora", "HRMS", "Asset Management System")) {
			create(request(t));
		}
		long hrms = body(admin.get("/api/admin/projects?q=hrm")).get("items").get(0).get("id").asLong();
		admin.send(HttpMethod.PATCH, "/api/admin/projects/" + hrms + "/publish", null);

		admin.get("/api/admin/projects?size=2&sort=title,asc")
			.andExpect(jsonPath("$.items", hasSize(2)))
			.andExpect(jsonPath("$.items[0].title").value("Asset Management System"))
			.andExpect(jsonPath("$.totalItems").value(3))
			.andExpect(jsonPath("$.totalPages").value(2))
			.andExpect(jsonPath("$.page").value(0));
		admin.get("/api/admin/projects?status=PUBLISHED").andExpect(jsonPath("$.items[*].title").value(contains("HRMS")));
		admin.get("/api/admin/projects?sort=nope,asc").andExpect(status().isBadRequest());
	}

	@Test
	void changesAreLoggedForTheDashboard() throws Exception {
		long id = create(request("Lumora"));
		admin.send(HttpMethod.PATCH, "/api/admin/projects/" + id + "/publish", null);

		admin.get("/api/admin/dashboard")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.projects.total").value(1))
			.andExpect(jsonPath("$.projects.published").value(1))
			.andExpect(jsonPath("$.projects.draft").value(0))
			.andExpect(jsonPath("$.unreadMessages").value(0))
			.andExpect(jsonPath("$.lastSync").value(org.hamcrest.Matchers.nullValue()))
			.andExpect(jsonPath("$.recentActivity[0].action").value("PUBLISHED"))
			.andExpect(jsonPath("$.recentActivity[0].summary").value("Lumora published"))
			.andExpect(jsonPath("$.recentActivity[1].action").value("CREATED"))
			.andExpect(jsonPath("$.recentActivity[2].action").value("LOGIN"));

		admin.get("/api/admin/activity?size=1")
			.andExpect(jsonPath("$.items", hasSize(1)))
			.andExpect(jsonPath("$.totalItems").value(3));
	}
}
