package com.sreeman.portfolio.modules.experience;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.modules.experience.Experience.EmploymentType;
import com.sreeman.portfolio.modules.experience.Experience.WorkMode;
import com.sreeman.portfolio.modules.media.MediaResponse;
import com.sreeman.portfolio.modules.technologies.TechnologyResponse;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.hibernate.validator.constraints.URL;

public final class ExperienceDtos {

	private ExperienceDtos() {
	}

	public record ExperienceRequest(
			@NotBlank @Size(max = 150) String company,
			@NotBlank @Size(max = 150) String roleTitle,
			@NotNull EmploymentType employmentType,
			@Size(max = 120) String location,
			WorkMode workMode,
			@NotNull LocalDate startDate,
			LocalDate endDate,
			@Size(max = 20_000) String descriptionMarkdown,
			@Size(max = 500) @URL(regexp = "^https?://.+", message = "must be an http(s) URL") String companyUrl,
			Long logoMediaId,
			@Size(max = 30) List<String> technologies) {

		@AssertTrue(message = "endDate must not be before startDate")
		public boolean isDateRangeValid() {
			return startDate == null || endDate == null || !endDate.isBefore(startDate);
		}
	}

	public record ExperienceResponse(long id, String company, String roleTitle, EmploymentType employmentType,
			String location, WorkMode workMode, LocalDate startDate, LocalDate endDate, boolean current,
			String descriptionMarkdown, String companyUrl, MediaResponse logo, List<TechnologyResponse> technologies) {

		static ExperienceResponse of(Experience e) {
			return new ExperienceResponse(e.getId(), e.getCompany(), e.getRoleTitle(), e.getEmploymentType(),
					e.getLocation(), e.getWorkMode(), e.getStartDate(), e.getEndDate(), e.isCurrent(),
					e.getDescriptionMarkdown(), e.getCompanyUrl(), MediaResponse.of(e.getLogo()), techList(e));
		}
	}

	public record AdminExperienceResponse(long id, String company, String roleTitle, EmploymentType employmentType,
			String location, WorkMode workMode, LocalDate startDate, LocalDate endDate, boolean current,
			String descriptionMarkdown, String companyUrl, MediaResponse logo, List<TechnologyResponse> technologies,
			ContentStatus status, Instant publishedAt, int displayOrder, Instant createdAt, Instant updatedAt) {

		static AdminExperienceResponse of(Experience e) {
			return new AdminExperienceResponse(e.getId(), e.getCompany(), e.getRoleTitle(), e.getEmploymentType(),
					e.getLocation(), e.getWorkMode(), e.getStartDate(), e.getEndDate(), e.isCurrent(),
					e.getDescriptionMarkdown(), e.getCompanyUrl(), MediaResponse.of(e.getLogo()), techList(e),
					e.getStatus(), e.getPublishedAt(), e.getDisplayOrder(), e.getCreatedAt(), e.getUpdatedAt());
		}
	}

	private static List<TechnologyResponse> techList(Experience e) {
		return e.getTechnologies().stream().map(TechnologyResponse::of).toList();
	}
}
