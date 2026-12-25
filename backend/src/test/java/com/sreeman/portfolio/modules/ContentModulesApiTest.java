package com.sreeman.portfolio.modules;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeman.portfolio.support.IntegrationTest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** Profile, skills, experience, education and achievements. */
class ContentModulesApiTest extends IntegrationTest {

	private Browser admin;

	@BeforeEach
	void signIn() throws Exception {
		admin = admin();
	}

	private long id(org.springframework.test.web.servlet.ResultActions result) throws Exception {
		return body(result).get("id").asLong();
	}

	// ===== Profile =====

	@Test
	void profileIsNotFoundUntilSavedThenRoundTripsSocialLinks() throws Exception {
		mvc.perform(get("/api/public/profile")).andExpect(status().isNotFound());

		Map<String, Object> profile = new HashMap<>();
		profile.put("fullName", "Sreeman Narasimha");
		profile.put("headline", "Java full-stack developer");
		profile.put("openToWork", true);
		profile.put("socialLinks", List.of(Map.of("platform", "GITHUB", "url", "https://github.com/example", "label", "GitHub"),
				Map.of("platform", "EMAIL", "url", "mailto:someone@example.com", "label", "Email")));

		admin.send(HttpMethod.PUT, "/api/admin/profile", profile)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.updatedAt").isNotEmpty());

		mvc.perform(get("/api/public/profile"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.fullName").value("Sreeman Narasimha"))
			.andExpect(jsonPath("$.openToWork").value(true))
			.andExpect(jsonPath("$.photo").value(nullValue()))
			.andExpect(jsonPath("$.resumeAvailable").value(false))
			.andExpect(jsonPath("$.socialLinks[*].platform").value(contains("GITHUB", "EMAIL")))
			.andExpect(jsonPath("$.updatedAt").doesNotExist());

		profile.put("headline", "Updated headline");
		profile.put("socialLinks", List.of());
		admin.send(HttpMethod.PUT, "/api/admin/profile", profile).andExpect(status().isOk());
		admin.get("/api/admin/profile")
			.andExpect(jsonPath("$.headline").value("Updated headline"))
			.andExpect(jsonPath("$.socialLinks", hasSize(0)));
	}

	@Test
	void profileRejectsUnsafeLinksAndUnknownPhoto() throws Exception {
		Map<String, Object> profile = new HashMap<>();
		profile.put("fullName", "Sreeman Narasimha");
		profile.put("headline", "Developer");
		profile.put("socialLinks", List.of(Map.of("platform", "WEBSITE", "url", "javascript:alert(1)", "label", "x")));
		admin.send(HttpMethod.PUT, "/api/admin/profile", profile)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("socialLinks[0].url"));

		profile.put("socialLinks", List.of());
		profile.put("photoMediaId", 12345);
		admin.send(HttpMethod.PUT, "/api/admin/profile", profile)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("photoMediaId"));
	}

	// ===== Skills =====

	@Test
	void skillsAreGroupedHiddenOnesExcludedAndNamesUniquePerCategory() throws Exception {
		long java = id(admin.send(HttpMethod.POST, "/api/admin/skills",
				Map.of("name", "Java", "category", "LANGUAGE", "proficiency", "PROFICIENT")).andExpect(status().isCreated()));
		long sql = id(admin.send(HttpMethod.POST, "/api/admin/skills", Map.of("name", "SQL", "category", "LANGUAGE")));
		admin.send(HttpMethod.POST, "/api/admin/skills", Map.of("name", "Spring Boot", "category", "BACKEND", "iconKey", "spring"));
		admin.send(HttpMethod.POST, "/api/admin/skills", Map.of("name", "Secret", "category", "TOOLS", "visible", false));

		admin.send(HttpMethod.POST, "/api/admin/skills", Map.of("name", "java", "category", "LANGUAGE"))
			.andExpect(status().isConflict());
		admin.send(HttpMethod.POST, "/api/admin/skills", Map.of("name", "X", "category", "LANGUAGE", "iconKey", "Bad Key"))
			.andExpect(status().isBadRequest());

		admin.send(HttpMethod.PUT, "/api/admin/skills/order", Map.of("ids", List.of(sql, java))).andExpect(status().isNoContent());

		mvc.perform(get("/api/public/skills"))
			.andExpect(jsonPath("$[*].category").value(contains("LANGUAGE", "BACKEND")))
			.andExpect(jsonPath("$[0].skills[*].name").value(contains("SQL", "Java")))
			.andExpect(jsonPath("$[0].skills[1].proficiency").value("PROFICIENT"))
			.andExpect(jsonPath("$[0].skills[0].proficiency").value(nullValue()))
			.andExpect(jsonPath("$[1].skills[0].iconKey").value("spring"));

		admin.get("/api/admin/skills").andExpect(jsonPath("$", hasSize(4)));
		admin.send(HttpMethod.PUT, "/api/admin/skills/" + java,
				Map.of("name", "Java 21", "category", "LANGUAGE", "proficiency", "ADVANCED"))
			.andExpect(jsonPath("$.name").value("Java 21"));
		admin.send(HttpMethod.DELETE, "/api/admin/skills/" + sql, null).andExpect(status().isNoContent());
		mvc.perform(get("/api/public/skills")).andExpect(jsonPath("$[0].skills[*].name").value(contains("Java 21")));
	}

	// ===== Experience =====

	@Test
	void experienceShowsCurrentRoleFirstWithTechnologies() throws Exception {
		Map<String, Object> past = new HashMap<>(Map.of("company", "Placeholder Co", "roleTitle", "Trainee",
				"employmentType", "INTERNSHIP", "startDate", "2024-01-01", "endDate", "2024-06-30"));
		Map<String, Object> current = new HashMap<>(Map.of("company", "KodNest Technologies", "roleTitle",
				"Software Development Intern", "employmentType", "INTERNSHIP", "startDate", "2023-01-01",
				"technologies", List.of("Java", "Spring Boot")));
		long pastId = id(admin.send(HttpMethod.POST, "/api/admin/experience", past).andExpect(status().isCreated()));
		long currentId = id(admin.send(HttpMethod.POST, "/api/admin/experience", current));

		mvc.perform(get("/api/public/experience")).andExpect(jsonPath("$", hasSize(0)));
		admin.send(HttpMethod.PATCH, "/api/admin/experience/" + pastId + "/publish", null).andExpect(status().isOk());
		admin.send(HttpMethod.PATCH, "/api/admin/experience/" + currentId + "/publish", null).andExpect(status().isOk());

		mvc.perform(get("/api/public/experience"))
			.andExpect(jsonPath("$[*].company").value(contains("KodNest Technologies", "Placeholder Co")))
			.andExpect(jsonPath("$[0].current").value(true))
			.andExpect(jsonPath("$[0].technologies[*].name").value(contains("Java", "Spring Boot")))
			.andExpect(jsonPath("$[1].current").value(false));

		past.put("endDate", "2023-12-31");
		admin.send(HttpMethod.PUT, "/api/admin/experience/" + pastId, past)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("dateRangeValid"));

		admin.get("/api/admin/experience?status=PUBLISHED").andExpect(jsonPath("$", hasSize(2)));
		admin.get("/api/admin/experience?status=DRAFT").andExpect(jsonPath("$", hasSize(0)));
	}

	// ===== Education =====

	@Test
	void educationLifecycle() throws Exception {
		Map<String, Object> btech = Map.of("institution", "Audisankara Institute of Technology", "degree", "B.Tech",
				"fieldOfStudy", "Electronics and Communication Engineering", "startYear", 2022, "endYear", 2026);
		long id = id(admin.send(HttpMethod.POST, "/api/admin/education", btech)
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("DRAFT")));
		admin.send(HttpMethod.PATCH, "/api/admin/education/" + id + "/publish", null);

		mvc.perform(get("/api/public/education"))
			.andExpect(jsonPath("$[0].degree").value("B.Tech"))
			.andExpect(jsonPath("$[0].startYear").value(2022))
			.andExpect(jsonPath("$[0].endYear").value(2026))
			.andExpect(jsonPath("$[0].grade").value(nullValue()));

		admin.send(HttpMethod.POST, "/api/admin/education",
				Map.of("institution", "X", "degree", "Y", "startYear", 2026, "endYear", 2022))
			.andExpect(status().isBadRequest());
		admin.send(HttpMethod.PATCH, "/api/admin/education/" + id + "/archive", null)
			.andExpect(jsonPath("$.status").value("ARCHIVED"));
		mvc.perform(get("/api/public/education")).andExpect(jsonPath("$", hasSize(0)));
	}

	// ===== Achievements =====

	@Test
	void achievementsFilterByTypeNewestFirst() throws Exception {
		long older = id(admin.send(HttpMethod.POST, "/api/admin/achievements", Map.of("title", "Placeholder certificate",
				"type", "CERTIFICATION", "issuer", "Placeholder issuer", "issuedOn", "2025-01-10"))
			.andExpect(status().isCreated()));
		long newer = id(admin.send(HttpMethod.POST, "/api/admin/achievements", Map.of("title", "Placeholder hackathon",
				"type", "HACKATHON", "issuer", "Placeholder org", "issuedOn", "2025-06-01")));
		long draft = id(admin.send(HttpMethod.POST, "/api/admin/achievements", Map.of("title", "Draft award",
				"type", "AWARD", "issuer", "Org", "issuedOn", "2025-07-01")));
		admin.send(HttpMethod.PATCH, "/api/admin/achievements/" + older + "/publish", null);
		admin.send(HttpMethod.PATCH, "/api/admin/achievements/" + newer + "/publish", null);

		mvc.perform(get("/api/public/achievements"))
			.andExpect(jsonPath("$[*].title").value(contains("Placeholder hackathon", "Placeholder certificate")));
		mvc.perform(get("/api/public/achievements?type=CERTIFICATION"))
			.andExpect(jsonPath("$[*].title").value(contains("Placeholder certificate")));

		admin.send(HttpMethod.POST, "/api/admin/achievements", Map.of("title", "Bad", "type", "AWARD", "issuer", "Org",
				"issuedOn", "2025-07-01", "expiresOn", "2025-01-01", "credentialUrl", "ftp://x"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.hasItems("dateRangeValid", "credentialUrl")));

		admin.get("/api/admin/dashboard").andExpect(jsonPath("$.achievements").value(3));
		admin.send(HttpMethod.DELETE, "/api/admin/achievements/" + draft, null).andExpect(status().isNoContent());
		admin.get("/api/admin/achievements").andExpect(jsonPath("$", hasSize(2)));
	}
}
