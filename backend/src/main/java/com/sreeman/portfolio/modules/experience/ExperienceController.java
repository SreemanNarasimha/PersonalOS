package com.sreeman.portfolio.modules.experience;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.request.ReorderRequest;
import com.sreeman.portfolio.modules.experience.ExperienceDtos.AdminExperienceResponse;
import com.sreeman.portfolio.modules.experience.ExperienceDtos.ExperienceRequest;
import com.sreeman.portfolio.modules.experience.ExperienceDtos.ExperienceResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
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
public class ExperienceController {

	private static final String ADMIN = "/api/admin/experience";

	private final ExperienceService service;

	public ExperienceController(ExperienceService service) {
		this.service = service;
	}

	@GetMapping("/api/public/experience")
	public List<ExperienceResponse> publicList() {
		return service.listPublished();
	}

	@GetMapping(ADMIN)
	public List<AdminExperienceResponse> list(@RequestParam(required = false) ContentStatus status) {
		return service.listAdmin(status);
	}

	@GetMapping(ADMIN + "/{id}")
	public AdminExperienceResponse get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping(ADMIN)
	public ResponseEntity<AdminExperienceResponse> create(@Valid @RequestBody ExperienceRequest request) {
		AdminExperienceResponse created = service.create(request);
		return ResponseEntity.created(URI.create(ADMIN + "/" + created.id())).body(created);
	}

	@PutMapping(ADMIN + "/{id}")
	public AdminExperienceResponse update(@PathVariable long id, @Valid @RequestBody ExperienceRequest request) {
		return service.update(id, request);
	}

	@DeleteMapping(ADMIN + "/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping(ADMIN + "/{id}/publish")
	public AdminExperienceResponse publish(@PathVariable long id) {
		return service.publish(id);
	}

	@PatchMapping(ADMIN + "/{id}/unpublish")
	public AdminExperienceResponse unpublish(@PathVariable long id) {
		return service.unpublish(id);
	}

	@PatchMapping(ADMIN + "/{id}/archive")
	public AdminExperienceResponse archive(@PathVariable long id) {
		return service.archive(id);
	}

	@PutMapping(ADMIN + "/order")
	public ResponseEntity<Void> reorder(@Valid @RequestBody ReorderRequest request) {
		service.reorder(request.ids());
		return ResponseEntity.noContent().build();
	}
}
