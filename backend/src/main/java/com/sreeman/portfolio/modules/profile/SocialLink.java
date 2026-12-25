package com.sreeman.portfolio.modules.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** One entry of profile.social_links (JSONB). */
public record SocialLink(
		@NotNull Platform platform,
		@NotBlank @Size(max = 500) @Pattern(regexp = "^(https?://|mailto:).+", message = "must be an http(s) or mailto: URL") String url,
		@NotBlank @Size(max = 40) String label) {

	public enum Platform {
		GITHUB, LINKEDIN, LEETCODE, HACKERRANK, X, EMAIL, WEBSITE, OTHER
	}
}
