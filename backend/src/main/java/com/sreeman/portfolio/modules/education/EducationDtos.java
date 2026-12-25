package com.sreeman.portfolio.modules.education;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.modules.media.MediaResponse;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class EducationDtos {

	private EducationDtos() {
	}

	public record EducationRequest(
			@NotBlank @Size(max = 200) String institution,
			@NotBlank @Size(max = 150) String degree,
			@Size(max = 150) String fieldOfStudy,
			@NotNull @Min(1950) @Max(2100) Integer startYear,
			@Min(1950) @Max(2100) Integer endYear,
			@Size(max = 50) String grade,
			@Size(max = 1000) String description,
			@Size(max = 120) String location,
			Long logoMediaId) {

		@AssertTrue(message = "endYear must not be before startYear")
		public boolean isYearRangeValid() {
			return startYear == null || endYear == null || endYear >= startYear;
		}
	}

	public record EducationResponse(long id, String institution, String degree, String fieldOfStudy, int startYear,
			Integer endYear, String grade, String description, String location, MediaResponse logo) {

		static EducationResponse of(Education e) {
			return new EducationResponse(e.getId(), e.getInstitution(), e.getDegree(), e.getFieldOfStudy(),
					e.getStartYear(), e.getEndYear(), e.getGrade(), e.getDescription(), e.getLocation(),
					MediaResponse.of(e.getLogo()));
		}
	}

	public record AdminEducationResponse(long id, String institution, String degree, String fieldOfStudy,
			int startYear, Integer endYear, String grade, String description, String location, MediaResponse logo,
			ContentStatus status, Instant publishedAt, int displayOrder, Instant createdAt, Instant updatedAt) {

		static AdminEducationResponse of(Education e) {
			return new AdminEducationResponse(e.getId(), e.getInstitution(), e.getDegree(), e.getFieldOfStudy(),
					e.getStartYear(), e.getEndYear(), e.getGrade(), e.getDescription(), e.getLocation(),
					MediaResponse.of(e.getLogo()), e.getStatus(), e.getPublishedAt(), e.getDisplayOrder(),
					e.getCreatedAt(), e.getUpdatedAt());
		}
	}
}
