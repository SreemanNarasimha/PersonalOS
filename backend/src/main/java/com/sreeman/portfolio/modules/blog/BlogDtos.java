package com.sreeman.portfolio.modules.blog;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.util.Slugs;
import com.sreeman.portfolio.modules.media.MediaResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class BlogDtos {

	private BlogDtos() {
	}

	public record BlogPostRequest(
			@NotBlank @Size(max = 200) String title,
			@Size(max = 220) @Pattern(regexp = Slugs.PATTERN, message = "must contain only lowercase letters, numbers and single hyphens") String slug,
			@NotBlank @Size(max = 300) String excerpt,
			@NotBlank @Size(max = 100_000) String bodyMarkdown,
			Long coverMediaId,
			@Size(max = 10) List<@NotBlank @Size(max = 30) String> tags,
			@Size(max = 70) String seoTitle,
			@Size(max = 160) String seoDescription) {
	}

	public record BlogPostSummary(long id, String title, String slug, String excerpt, MediaResponse cover,
			List<String> tags, int readingMinutes, Instant publishedAt) {

		static BlogPostSummary of(BlogPost p) {
			return new BlogPostSummary(p.getId(), p.getTitle(), p.getSlug(), p.getExcerpt(),
					MediaResponse.of(p.getCover()), p.getTags(), p.getReadingMinutes(), p.getPublishedAt());
		}
	}

	public record BlogPostDetail(long id, String title, String slug, String excerpt, String bodyMarkdown,
			MediaResponse cover, List<String> tags, int readingMinutes, Instant publishedAt, Instant updatedAt,
			String seoTitle, String seoDescription) {

		static BlogPostDetail of(BlogPost p) {
			return new BlogPostDetail(p.getId(), p.getTitle(), p.getSlug(), p.getExcerpt(), p.getBodyMarkdown(),
					MediaResponse.of(p.getCover()), p.getTags(), p.getReadingMinutes(), p.getPublishedAt(),
					p.getUpdatedAt(), p.getSeoTitle(), p.getSeoDescription());
		}
	}

	public record AdminBlogPost(long id, String title, String slug, String excerpt, String bodyMarkdown,
			MediaResponse cover, List<String> tags, int readingMinutes, ContentStatus status, Instant publishedAt,
			String seoTitle, String seoDescription, Instant createdAt, Instant updatedAt) {

		static AdminBlogPost of(BlogPost p) {
			return new AdminBlogPost(p.getId(), p.getTitle(), p.getSlug(), p.getExcerpt(), p.getBodyMarkdown(),
					MediaResponse.of(p.getCover()), p.getTags(), p.getReadingMinutes(), p.getStatus(),
					p.getPublishedAt(), p.getSeoTitle(), p.getSeoDescription(), p.getCreatedAt(), p.getUpdatedAt());
		}
	}
}