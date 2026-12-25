package com.sreeman.portfolio.modules.skills;

import com.sreeman.portfolio.common.request.ReorderRequest;
import com.sreeman.portfolio.modules.skills.SkillDtos.AdminSkillResponse;
import com.sreeman.portfolio.modules.skills.SkillDtos.SkillGroup;
import com.sreeman.portfolio.modules.skills.SkillDtos.SkillRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SkillController {

	private final SkillService service;

	public SkillController(SkillService service) {
		this.service = service;
	}

	@GetMapping("/api/public/skills")
	public List<SkillGroup> publicSkills() {
		return service.publicGroups();
	}

	@GetMapping("/api/admin/skills")
	public List<AdminSkillResponse> list() {
		return service.listAdmin();
	}

	@PostMapping("/api/admin/skills")
	public ResponseEntity<AdminSkillResponse> create(@Valid @RequestBody SkillRequest request) {
		AdminSkillResponse created = service.create(request);
		return ResponseEntity.created(URI.create("/api/admin/skills/" + created.id())).body(created);
	}

	@PutMapping("/api/admin/skills/{id}")
	public AdminSkillResponse update(@PathVariable long id, @Valid @RequestBody SkillRequest request) {
		return service.update(id, request);
	}

	@DeleteMapping("/api/admin/skills/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/api/admin/skills/order")
	public ResponseEntity<Void> reorder(@Valid @RequestBody ReorderRequest request) {
		service.reorder(request.ids());
		return ResponseEntity.noContent().build();
	}
}
