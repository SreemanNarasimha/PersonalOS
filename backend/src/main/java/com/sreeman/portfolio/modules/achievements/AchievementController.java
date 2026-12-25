package com.sreeman.portfolio.modules.achievements;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.request.ReorderRequest;
import com.sreeman.portfolio.modules.achievements.AchievementDtos.AchievementRequest;
import com.sreeman.portfolio.modules.achievements.AchievementDtos.AchievementResponse;
import com.sreeman.portfolio.modules.achievements.AchievementDtos.AdminAchievementResponse;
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
public class AchievementController {

	private static final String ADMIN = "/api/admin/achievements";

	private final AchievementService service;

	public AchievementController(AchievementService service) {
		this.service = service;
	}

	@GetMapping("/api/public/achievements")
	public List<AchievementResponse> publicList(@RequestParam(required = false) Achievement.Type type) {
		return service.listPublished(type);
	}

	@GetMapping(ADMIN)
	public List<AdminAchievementResponse> list(@RequestParam(required = false) ContentStatus status) {
		return service.listAdmin(status);
	}

	@GetMapping(ADMIN + "/{id}")
	public AdminAchievementResponse get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping(ADMIN)
	public ResponseEntity<AdminAchievementResponse> create(@Valid @RequestBody AchievementRequest request) {
		AdminAchievementResponse created = service.create(request);
		return ResponseEntity.created(URI.create(ADMIN + "/" + created.id())).body(created);
	}

	@PutMapping(ADMIN + "/{id}")
	public AdminAchievementResponse update(@PathVariable long id, @Valid @RequestBody AchievementRequest request) {
		return service.update(id, request);
	}

	@DeleteMapping(ADMIN + "/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping(ADMIN + "/{id}/publish")
	public AdminAchievementResponse publish(@PathVariable long id) {
		return service.publish(id);
	}

	@PatchMapping(ADMIN + "/{id}/unpublish")
	public AdminAchievementResponse unpublish(@PathVariable long id) {
		return service.unpublish(id);
	}

	@PatchMapping(ADMIN + "/{id}/archive")
	public AdminAchievementResponse archive(@PathVariable long id) {
		return service.archive(id);
	}

	@PutMapping(ADMIN + "/order")
	public ResponseEntity<Void> reorder(@Valid @RequestBody ReorderRequest request) {
		service.reorder(request.ids());
		return ResponseEntity.noContent().build();
	}
}
