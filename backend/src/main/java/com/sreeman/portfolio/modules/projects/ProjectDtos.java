package com.sreeman.portfolio.modules.projects;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.util.Slugs;
import com.sreeman.portfolio.modules.media.MediaResponse;
import com.sreeman.portfolio.modules.technologies.TechnologyResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.hibernate.validator.constraints.URL;

/** Project request/response bodies (API_CONTRACT.md §4, §5.2). */
public final class ProjectDtos {

	private ProjectDtos() {
	}

	static final String HTTP_URL = "^https?://.+";

	public record ProjectRequest(
			@NotBlank @Size(max = 200) String title,
			@Size(max = 220) @Pattern(regexp = Slugs.PATTERN, message = "must contain only lowercase letters, numbers and single hyphens") String slug,
			@NotBlank @Size(max = 300) String summary,
			@Size(max = 50_000) String bodyMarkdown,
			@NotNull ProjectCategory category,
			@Size(max = 120) String role,
			@URL(regexp = HTTP_URL, message = "must be an http(s) URL") String githubUrl,
			@URL(regexp = HTTP_URL, message = "must be an http(s) URL") String liveUrl,
			Long thumbnailMediaId,
			@Size(max = 30) List<String> technologies,
			LocalDate startedOn,
			LocalDate completedOn,
			@Size(max = 70) String seoTitle,
			@Size(max = 160) String seoDescription,
			Boolean confirmSlugChange) {

		@AssertTrue(message = "completedOn must not be before startedOn")
		public boolean isDateRangeValid() {
			return startedOn == null || completedOn == null || !completedOn.isBefore(startedOn);
		}

		boolean slugChangeConfirmed() {
			return Boolean.TRUE.equals(confirmSlugChange);
		}
	}

	public record FeaturedRequest(@NotNull Boolean featured) {
	}

	public record ImageItem(@NotNull Long mediaId, @Size(max = 200) String caption) {
	}

	public record ImagesRequest(@NotNull @Size(max = 30) List<@Valid @NotNull ImageItem> images) {
	}

	public record ProjectImageResponse(long id, String caption, MediaResponse media) {
	}

	/** Phase 8: populated from the linked GitHub repository. */
	public record GithubStatsResponse(int stars, int forks, String primaryLanguage, Map<String, Long> languages,
			List<String> topics, Instant pushedAt) {
	}

	public record ProjectSummaryResponse(long id, String title, String slug, String summary, ProjectCategory category,
			MediaResponse thumbnail, List<TechnologyResponse> technologies, String githubUrl, String liveUrl,
			boolean featured) {
	}

	public record ProjectDetailResponse(long id, String title, String slug, String summary, ProjectCategory category,
			MediaResponse thumbnail, List<TechnologyResponse> technologies, String githubUrl, String liveUrl,
			boolean featured, String bodyMarkdown, String role, LocalDate startedOn, LocalDate completedOn,
			List<ProjectImageResponse> images, GithubStatsResponse github, String seoTitle, String seoDescription,
			Instant publishedAt, Instant updatedAt) {
	}

	public record AdminProjectResponse(long id, String title, String slug, String summary, ProjectCategory category,
			MediaResponse thumbnail, List<TechnologyResponse> technologies, String githubUrl, String liveUrl,
			boolean featured, String bodyMarkdown, String role, LocalDate startedOn, LocalDate completedOn,
			List<ProjectImageResponse> images, GithubStatsResponse github, String seoTitle, String seoDescription,
			Instant publishedAt, Instant updatedAt, ContentStatus status, int displayOrder, Long githubRepositoryId,
			Instant createdAt) {
	}

	public record AdminProjectSummary(long id, String title, String slug, ProjectCategory category,
			ContentStatus status, boolean featured, MediaResponse thumbnail, Instant updatedAt) {
	}

	public record SlugAvailability(boolean available) {
	}
}
