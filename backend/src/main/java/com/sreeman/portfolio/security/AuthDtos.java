package com.sreeman.portfolio.security;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Request/response bodies for /api/auth (API_CONTRACT.md §3). */
public final class AuthDtos {

	private AuthDtos() {
	}

	public record LoginRequest(@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(max = 128) String password) {
	}

	public record ChangePasswordRequest(@NotBlank @Size(max = 128) String currentPassword,
			@NotBlank @Size(min = 12, max = 128) String newPassword) {
	}

	public record AdminMe(long id, String email, String displayName, String role, Instant lastLoginAt) {

		static AdminMe of(AdminUser user) {
			return new AdminMe(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(),
					user.getLastLoginAt());
		}
	}
}
