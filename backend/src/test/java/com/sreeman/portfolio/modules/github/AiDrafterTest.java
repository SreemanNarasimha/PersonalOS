package com.sreeman.portfolio.modules.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sreeman.portfolio.common.exception.ConflictException;
import com.sreeman.portfolio.config.AppProperties;
import java.util.List;
import org.junit.jupiter.api.Test;

class AiDrafterTest {

	@Test
	void parsesSummaryAndBody() {
		AiDrafter.Draft d = AiDrafter.parse("SUMMARY: A small tool.\n---\n## About\nIt does one thing.");
		assertThat(d.summary()).isEqualTo("A small tool.");
		assertThat(d.bodyMarkdown()).startsWith("## About");
	}

	@Test
	void truncatesLongSummaryAndRejectsEmpty() {
		assertThat(AiDrafter.parse("SUMMARY: " + "x".repeat(400)).summary()).hasSize(300);
		assertThatThrownBy(() -> AiDrafter.parse("  ")).isInstanceOf(ConflictException.class);
	}

	@Test
	void refusesWhenNoKeyIsConfigured() {
		AppProperties props = new AppProperties(null, null, null, null, null, null, null, null,
				new AppProperties.Ai("", "claude-sonnet-5-6", null));
		AiDrafter drafter = new AiDrafter(props);
		assertThat(drafter.configured()).isFalse();
		assertThatThrownBy(() -> drafter.draft("x", "d", "Java", List.of(), "readme")).isInstanceOf(ConflictException.class);
	}
}