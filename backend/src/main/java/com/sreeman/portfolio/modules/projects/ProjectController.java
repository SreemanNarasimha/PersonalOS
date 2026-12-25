package com.sreeman.portfolio.modules.projects;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.request.ReorderRequest;
import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.AdminProjectResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.AdminProjectSummary;
import com.sreeman.portfolio.modules.projects.ProjectDtos.FeaturedRequest;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ImagesRequest;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectDetailResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectRequest;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectSummaryResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.SlugAvailability;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProjectController {

	private final ProjectService service;

	public ProjectController(ProjectService service) {
		this.service = service;
	}

	// ===== Public =====

	@GetMapping("/api/public/projects")
	public List<ProjectSummaryResponse> listPublished(@RequestParam(required = false) ProjectCategory category,
			@RequestParam(required = false) @Size(max = 70) String technology) {
		return service.listPublished(category, technology);
	}

	@GetMapping("/api/public/projects/slugs")
	public List<String> slugs() {
		return service.publishedSlugs();
	}

	@GetMapping("/api/public/projects/{slug}")
	public ProjectDetailResponse detail(@PathVariable @Size(max = 220) String slug) {
		return service.getPublished(slug);
	}

	// ===== Admin =====

	@GetMapping("/api/admin/projects")
	public PageResponse<AdminProjectSummary> search(@RequestParam(required = false) ContentStatus status,
			@RequestParam(required = false) @Size(max = 200) String q,
			@PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable) {
		return service.search(status, q, pageable);
	}

	@GetMapping("/api/admin/projects/slug-available")
	public SlugAvailability slugAvailable(
			@RequestParam @Size(max = 220) @Pattern(regexp = com.sreeman.portfolio.common.util.Slugs.PATTERN) String slug,
			@RequestParam(required = false) Long excludeId) {
		return new SlugAvailability(service.isSlugAvailable(slug, excludeId));
	}

	@GetMapping("/api/admin/projects/{id}")
	public AdminProjectResponse get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping("/api/admin/projects")
	public ResponseEntity<AdminProjectResponse> create(@Valid @RequestBody ProjectRequest request) {
		AdminProjectResponse created = service.create(request);
		return ResponseEntity.created(URI.create("/api/admin/projects/" + created.id())).body(created);
	}

	@PutMapping("/api/admin/projects/{id}")
	public AdminProjectResponse update(@PathVariable long id, @Valid @RequestBody ProjectRequest request) {
		return service.update(id, request);
	}

	@DeleteMapping("/api/admin/projects/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/api/admin/projects/{id}/publish")
	public AdminProjectResponse publish(@PathVariable long id) {
		return service.publish(id);
	}

	@PatchMapping("/api/admin/projects/{id}/unpublish")
	public AdminProjectResponse unpublish(@PathVariable long id) {
		return service.unpublish(id);
	}

	@PatchMapping("/api/admin/projects/{id}/archive")
	public AdminProjectResponse archive(@PathVariable long id) {
		return service.archive(id);
	}

	@PatchMapping("/api/admin/projects/{id}/featured")
	public AdminProjectResponse featured(@PathVariable long id, @Valid @RequestBody FeaturedRequest request) {
		return service.setFeatured(id, request.featured());
	}

	@PutMapping("/api/admin/projects/order")
	public ResponseEntity<Void> reorder(@Valid @RequestBody ReorderRequest request) {
		service.reorder(request.ids());
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/api/admin/projects/{id}/images")
	public AdminProjectResponse images(@PathVariable long id, @Valid @RequestBody ImagesRequest request) {
		return service.replaceImages(id, request.images());
	}
}
