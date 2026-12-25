package com.sreeman.portfolio.modules.projects;

import com.sreeman.portfolio.modules.media.MediaResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.AdminProjectResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.AdminProjectSummary;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectDetailResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectImageResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectSummaryResponse;
import com.sreeman.portfolio.modules.technologies.TechnologyResponse;
import java.util.List;

final class ProjectMapper {

	private ProjectMapper() {
	}

	static ProjectSummaryResponse toSummary(Project p) {
		return new ProjectSummaryResponse(p.getId(), p.getTitle(), p.getSlug(), p.getSummary(), p.getCategory(),
				MediaResponse.of(p.getThumbnail()), technologies(p), p.getGithubUrl(), p.getLiveUrl(), p.isFeatured());
	}

	static ProjectDetailResponse toDetail(Project p) {
		return new ProjectDetailResponse(p.getId(), p.getTitle(), p.getSlug(), p.getSummary(), p.getCategory(),
				MediaResponse.of(p.getThumbnail()), technologies(p), p.getGithubUrl(), p.getLiveUrl(), p.isFeatured(),
				p.getBodyMarkdown(), p.getRole(), p.getStartedOn(), p.getCompletedOn(), images(p), null,
				p.getSeoTitle(), p.getSeoDescription(), p.getPublishedAt(), p.getUpdatedAt());
	}

	static AdminProjectResponse toAdmin(Project p) {
		return new AdminProjectResponse(p.getId(), p.getTitle(), p.getSlug(), p.getSummary(), p.getCategory(),
				MediaResponse.of(p.getThumbnail()), technologies(p), p.getGithubUrl(), p.getLiveUrl(), p.isFeatured(),
				p.getBodyMarkdown(), p.getRole(), p.getStartedOn(), p.getCompletedOn(), images(p), null,
				p.getSeoTitle(), p.getSeoDescription(), p.getPublishedAt(), p.getUpdatedAt(), p.getStatus(),
				p.getDisplayOrder(), p.getGithubRepositoryId(), p.getCreatedAt());
	}

	static AdminProjectSummary toAdminSummary(Project p) {
		return new AdminProjectSummary(p.getId(), p.getTitle(), p.getSlug(), p.getCategory(), p.getStatus(),
				p.isFeatured(), MediaResponse.of(p.getThumbnail()), p.getUpdatedAt());
	}

	private static List<TechnologyResponse> technologies(Project p) {
		return p.getTechnologies().stream().map(TechnologyResponse::of).toList();
	}

	private static List<ProjectImageResponse> images(Project p) {
		return p.getImages().stream()
			.map(i -> new ProjectImageResponse(i.getId(), i.getCaption(), MediaResponse.of(i.getMedia())))
			.toList();
	}
}
