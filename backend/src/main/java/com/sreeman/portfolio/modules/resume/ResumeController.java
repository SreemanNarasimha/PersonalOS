package com.sreeman.portfolio.modules.resume;

import com.sreeman.portfolio.modules.resume.ResumeService.AdminResume;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
class ResumeController {

	private final ResumeService service;

	ResumeController(ResumeService service) {
		this.service = service;
	}

	/** The active resume (API_CONTRACT.md §4); 404 when none is active. */
	@GetMapping("/api/public/resume")
	ResponseEntity<ResumeService.PublicResume> publicResume() {
		return service.active().map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
	}

	@GetMapping("/api/admin/resumes")
	List<AdminResume> list() {
		return service.list();
	}

	@PostMapping("/api/admin/resumes")
	ResponseEntity<AdminResume> create(@RequestParam("file") MultipartFile file, @RequestParam String label,
			@RequestParam(defaultValue = "true") boolean activate) {
		AdminResume created = service.create(file, label, activate);
		return ResponseEntity.created(URI.create("/api/admin/resumes/" + created.id())).body(created);
	}

	@PatchMapping("/api/admin/resumes/{id}/activate")
	AdminResume activate(@PathVariable long id) {
		return service.activate(id);
	}

	@DeleteMapping("/api/admin/resumes/{id}")
	ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}
}