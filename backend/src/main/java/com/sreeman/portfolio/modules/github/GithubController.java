package com.sreeman.portfolio.modules.github;

import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.AdminProjectResponse;
import java.net.URI;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class GithubController {

	private final GithubService service;
	private final GithubSyncRunner runner;
	private final AiDrafter ai;

	GithubController(GithubService service, GithubSyncRunner runner, AiDrafter ai) {
		this.service = service;
		this.runner = runner;
		this.ai = ai;
	}

	@GetMapping("/api/admin/github/ai")
	Map<String, Boolean> aiStatus() {
		return Map.of("configured", ai.configured());
	}

	@GetMapping("/api/admin/github/repositories")
	PageResponse<GithubRepository> list(@RequestParam(required = false) String reviewState,
			@RequestParam(defaultValue = "false") boolean includeForks, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "25") int size) {
		return service.search(reviewState, includeForks, page, size);
	}

	@GetMapping("/api/admin/github/repositories/{id}")
	GithubRepository get(@PathVariable long id) {
		return service.get(id);
	}

	@GetMapping("/api/admin/github/repositories/{id}/readme")
	Map<String, String> readme(@PathVariable long id) {
		return Map.of("markdown", service.readme(id));
	}

	@PatchMapping("/api/admin/github/repositories/{id}")
	GithubRepository patch(@PathVariable long id, @RequestBody Map<String, String> body) {
		return service.setReviewState(id, body.get("reviewState"));
	}

	@PostMapping("/api/admin/github/sync")
	ResponseEntity<Map<String, Long>> sync() {
		GithubSyncLog log = service.begin("MANUAL");
		runner.runAsync(log.getId());
		return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of("syncLogId", log.getId()));
	}

	@GetMapping("/api/admin/github/sync-logs")
	PageResponse<GithubSyncLog> logs(@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return service.syncLogs(page, size);
	}

	@PostMapping("/api/admin/github/import/{id}")
	ResponseEntity<AdminProjectResponse> importRepo(@PathVariable long id, @RequestParam(defaultValue = "false") boolean ai) {
		AiDrafter.Draft draft = null;
		if (ai) {
			GithubRepository r = service.get(id);
			draft = this.ai.draft(r.getName(), r.getDescription(), r.getPrimaryLanguage(), r.getTopics(), service.readme(id));
		}
		AdminProjectResponse created = service.importRepository(id, draft);
		return ResponseEntity.created(URI.create("/api/admin/projects/" + created.id())).body(created);
	}
}