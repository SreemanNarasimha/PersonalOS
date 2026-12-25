package com.sreeman.portfolio.modules.achievements;

import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.modules.media.MediaResponse;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.validator.constraints.URL;

public final class AchievementDtos {

	private AchievementDtos() {
	}

	public record AchievementRequest(
			@NotBlank @Size(max = 200) String title,
			@NotNull Achievement.Type type,
			@NotBlank @Size(max = 150) String issuer,
			@NotNull LocalDate issuedOn,
			LocalDate expiresOn,
			@Size(max = 120) String credentialId,
			@Size(max = 500) @URL(regexp = "^https?://.+", message = "must be an http(s) URL") String credentialUrl,
			@Size(max = 1000) String description,
			Long certificateMediaId) {

		@AssertTrue(message = "expiresOn must not be before issuedOn")
		public boolean isDateRangeValid() {
			return issuedOn == null || expiresOn == null || !expiresOn.isBefore(issuedOn);
		}
	}

	public record AchievementResponse(long id, String title, Achievement.Type type, String issuer, LocalDate issuedOn,
			LocalDate expiresOn, String credentialId, String credentialUrl, String description,
			MediaResponse certificate) {

		static AchievementResponse of(Achievement a) {
			return new AchievementResponse(a.getId(), a.getTitle(), a.getType(), a.getIssuer(), a.getIssuedOn(),
					a.getExpiresOn(), a.getCredentialId(), a.getCredentialUrl(), a.getDescription(),
					MediaResponse.of(a.getCertificate()));
		}
	}

	public record AdminAchievementResponse(long id, String title, Achievement.Type type, String issuer,
			LocalDate issuedOn, LocalDate expiresOn, String credentialId, String credentialUrl, String description,
			MediaResponse certificate, ContentStatus status, Instant publishedAt, int displayOrder, Instant createdAt,
			Instant updatedAt) {

		static AdminAchievementResponse of(Achievement a) {
			return new AdminAchievementResponse(a.getId(), a.getTitle(), a.getType(), a.getIssuer(), a.getIssuedOn(),
					a.getExpiresOn(), a.getCredentialId(), a.getCredentialUrl(), a.getDescription(),
					MediaResponse.of(a.getCertificate()), a.getStatus(), a.getPublishedAt(), a.getDisplayOrder(),
					a.getCreatedAt(), a.getUpdatedAt());
		}
	}
}
