package com.sreeman.portfolio.modules.education;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.request.ReorderRequest;
import com.sreeman.portfolio.modules.education.EducationDtos.AdminEducationResponse;
import com.sreeman.portfolio.modules.education.EducationDtos.EducationRequest;
import com.sreeman.portfolio.modules.education.EducationDtos.EducationResponse;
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
public class EducationController {

	private static final String ADMIN = "/api/admin/education";

	private final EducationService service;

	public EducationController(EducationService service) {
		this.service = service;
	}

	@GetMapping("/api/public/education")
	public List<EducationResponse> publicList() {
		return service.listPublished();
	}

	@GetMapping(ADMIN)
	public List<AdminEducationResponse> list(@RequestParam(required = false) ContentStatus status) {
		return service.listAdmin(status);
	}

	@GetMapping(ADMIN + "/{id}")
	public AdminEducationResponse get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping(ADMIN)
	public ResponseEntity<AdminEducationResponse> create(@Valid @RequestBody EducationRequest request) {
		AdminEducationResponse created = service.create(request);
		return ResponseEntity.created(URI.create(ADMIN + "/" + created.id())).body(created);
	}

	@PutMapping(ADMIN + "/{id}")
	public AdminEducationResponse update(@PathVariable long id, @Valid @RequestBody EducationRequest request) {
		return service.update(id, request);
	}

	@DeleteMapping(ADMIN + "/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping(ADMIN + "/{id}/publish")
	public AdminEducationResponse publish(@PathVariable long id) {
		return service.publish(id);
	}

	@PatchMapping(ADMIN + "/{id}/unpublish")
	public AdminEducationResponse unpublish(@PathVariable long id) {
		return service.unpublish(id);
	}

	@PatchMapping(ADMIN + "/{id}/archive")
	public AdminEducationResponse archive(@PathVariable long id) {
		return service.archive(id);
	}

	@PutMapping(ADMIN + "/order")
	public ResponseEntity<Void> reorder(@Valid @RequestBody ReorderRequest request) {
		service.reorder(request.ids());
		return ResponseEntity.noContent().build();
	}
}
