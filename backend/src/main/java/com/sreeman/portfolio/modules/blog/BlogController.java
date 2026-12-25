package com.sreeman.portfolio.modules.blog;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.modules.blog.BlogDtos.AdminBlogPost;
import com.sreeman.portfolio.modules.blog.BlogDtos.BlogPostDetail;
import com.sreeman.portfolio.modules.blog.BlogDtos.BlogPostRequest;
import com.sreeman.portfolio.modules.blog.BlogDtos.BlogPostSummary;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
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
public class BlogController {

	private static final String ADMIN = "/api/admin/blog";

	private final BlogService service;

	public BlogController(BlogService service) {
		this.service = service;
	}

	@GetMapping("/api/public/blog")
	public PageResponse<BlogPostSummary> publicList(@RequestParam(required = false) @Size(max = 30) String tag,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
		return service.listPublished(tag, page, size);
	}

	@GetMapping("/api/public/blog/slugs")
	public List<String> slugs() {
		return service.publishedSlugs();
	}

	@GetMapping("/api/public/blog/{slug}")
	public BlogPostDetail detail(@PathVariable @Size(max = 220) String slug) {
		return service.getPublished(slug);
	}

	@GetMapping(ADMIN)
	public List<AdminBlogPost> list(@RequestParam(required = false) ContentStatus status) {
		return service.listAdmin(status);
	}

	@GetMapping(ADMIN + "/{id}")
	public AdminBlogPost get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping(ADMIN)
	public ResponseEntity<AdminBlogPost> create(@Valid @RequestBody BlogPostRequest request) {
		AdminBlogPost created = service.create(request);
		return ResponseEntity.created(URI.create(ADMIN + "/" + created.id())).body(created);
	}

	@PutMapping(ADMIN + "/{id}")
	public AdminBlogPost update(@PathVariable long id, @Valid @RequestBody BlogPostRequest request) {
		return service.update(id, request);
	}

	@DeleteMapping(ADMIN + "/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping(ADMIN + "/{id}/publish")
	public AdminBlogPost publish(@PathVariable long id) {
		return service.publish(id);
	}

	@PatchMapping(ADMIN + "/{id}/unpublish")
	public AdminBlogPost unpublish(@PathVariable long id) {
		return service.unpublish(id);
	}

	@PatchMapping(ADMIN + "/{id}/archive")
	public AdminBlogPost archive(@PathVariable long id) {
		return service.archive(id);
	}
}