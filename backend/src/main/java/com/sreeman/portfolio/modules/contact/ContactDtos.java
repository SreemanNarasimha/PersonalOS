package com.sreeman.portfolio.modules.contact;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Contact bodies (API_CONTRACT.md §4, §5.8). Rules mirror the frontend form's Zod schema. */
public final class ContactDtos {

	private ContactDtos() {
	}

	/** Single-line text: no CR/LF, so values are safe in email headers. */
	static final String SINGLE_LINE = "^[^\\r\\n]*$";

	public record ContactRequest(
			@NotBlank @Size(min = 2, max = 100) @Pattern(regexp = SINGLE_LINE, message = "must be a single line") String name,
			@NotBlank @Email @Size(max = 254) String email,
			@Size(max = 150) @Pattern(regexp = SINGLE_LINE, message = "must be a single line") String subject,
			@NotBlank @Size(min = 10, max = 5000) String message,
			/** Honeypot: real visitors never see or fill this field. */
			@Size(max = 500) String website) {
	}

	public record ContactMessageResponse(long id, String name, String email, String subject, String message,
			ContactMessage.State state, boolean notified, Instant createdAt) {

		static ContactMessageResponse of(ContactMessage m) {
			return new ContactMessageResponse(m.getId(), m.getName(), m.getEmail(), m.getSubject(), m.getMessage(),
					m.getState(), m.isNotified(), m.getCreatedAt());
		}
	}

	public record StateRequest(@NotNull ContactMessage.State state) {
	}
}
