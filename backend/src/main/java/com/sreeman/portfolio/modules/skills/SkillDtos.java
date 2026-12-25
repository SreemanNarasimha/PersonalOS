package com.sreeman.portfolio.modules.skills;

import com.sreeman.portfolio.modules.media.MediaResponse;
import com.sreeman.portfolio.modules.skills.Skill.Category;
import com.sreeman.portfolio.modules.skills.Skill.Proficiency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class SkillDtos {

	private SkillDtos() {
	}

	public record SkillRequest(
			@NotBlank @Size(max = 60) String name,
			@NotNull Category category,
			Proficiency proficiency,
			Long iconMediaId,
			@Size(max = 60) @Pattern(regexp = "^[a-z0-9-]*$", message = "must contain only lowercase letters, numbers and hyphens") String iconKey,
			Boolean visible) {
	}

	public record SkillResponse(long id, String name, Proficiency proficiency, MediaResponse icon, String iconKey) {
	}

	public record SkillGroup(Category category, List<SkillResponse> skills) {
	}

	public record AdminSkillResponse(long id, String name, Category category, Proficiency proficiency,
			MediaResponse icon, String iconKey, boolean visible, int displayOrder, Instant createdAt,
			Instant updatedAt) {

		static AdminSkillResponse of(Skill s) {
			return new AdminSkillResponse(s.getId(), s.getName(), s.getCategory(), s.getProficiency(),
					MediaResponse.of(s.getIcon()), s.getIconKey(), s.isVisible(), s.getDisplayOrder(),
					s.getCreatedAt(), s.getUpdatedAt());
		}
	}
}
