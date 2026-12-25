package com.sreeman.portfolio.modules.profile;

import com.sreeman.portfolio.modules.media.MediaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class ProfileDtos {

	private ProfileDtos() {
	}

	public record ProfileRequest(
			@NotBlank @Size(max = 120) String fullName,
			@NotBlank @Size(max = 200) String headline,
			@Size(max = 500) String shortBio,
			@Size(max = 50_000) String aboutMarkdown,
			@Size(max = 120) String location,
			@Email @Size(max = 254) String publicEmail,
			Long photoMediaId,
			@Size(max = 12) List<@Valid @NotNull SocialLink> socialLinks,
			Boolean openToWork,
			@Size(max = 70) String seoTitle,
			@Size(max = 160) String seoDescription) {
	}

	public record PublicProfileResponse(String fullName, String headline, String shortBio, String aboutMarkdown,
			String location, String publicEmail, MediaResponse photo, List<SocialLink> socialLinks, boolean openToWork,
			String seoTitle, String seoDescription, boolean resumeAvailable) {
	}

	public record AdminProfileResponse(String fullName, String headline, String shortBio, String aboutMarkdown,
			String location, String publicEmail, MediaResponse photo, List<SocialLink> socialLinks, boolean openToWork,
			String seoTitle, String seoDescription, boolean resumeAvailable, Instant updatedAt) {
	}
}
