package com.sreeman.portfolio.modules.media;

import com.sreeman.portfolio.common.response.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
class MediaController {

	record AltRequest(@Size(max = 300) String altText) {
	}

	private final MediaService service;

	MediaController(MediaService service) {
		this.service = service;
	}

	@PostMapping("/api/admin/media")
	ResponseEntity<MediaResponse> upload(@RequestParam("file") MultipartFile file, @RequestParam String purpose,
			@RequestParam(required = false) String altText) {
		MediaResponse created = MediaResponse.of(service.upload(file, purpose, altText));
		return ResponseEntity.created(URI.create("/api/admin/media/" + created.id())).body(created);
	}

	@GetMapping("/api/admin/media")
	PageResponse<MediaResponse> list(@RequestParam(required = false) String purpose,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
		return PageResponse.of(service.list(purpose, page, size), MediaResponse::of);
	}

	@PatchMapping("/api/admin/media/{id}")
	MediaResponse patch(@PathVariable long id, @Valid @RequestBody AltRequest body) {
		return MediaResponse.of(service.updateAlt(id, body.altText()));
	}

	@DeleteMapping("/api/admin/media/{id}")
	ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}
}