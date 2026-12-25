package com.sreeman.portfolio.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SlugsTest {

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
			"Lumora|lumora",
			"Asset Management System|asset-management-system",
			"  HRMS — v2!  |hrms-v2",
			"Café Résumé|cafe-resume",
			"C++|c-plus-plus",
			"C#|c-sharp",
			"Node.js|node-js",
			"---|item",
			"''|item" })
	void slugify(String input, String expected) {
		assertThat(Slugs.slugify(input, 220)).isEqualTo(expected).matches(Slugs.PATTERN);
	}

	@Test
	void truncatesWithoutTrailingHyphen() {
		assertThat(Slugs.slugify("abc def", 4)).isEqualTo("abc");
	}

	@Test
	void uniqueAppendsCounterWithinMaxLength() {
		Set<String> taken = Set.of("lumora", "lumora-2");
		assertThat(Slugs.unique("lumora", 220, taken::contains)).isEqualTo("lumora-3");
		assertThat(Slugs.unique("abcdef", 6, Set.of("abcdef")::contains)).isEqualTo("abcd-2");
		assertThat(Slugs.unique("fresh", 220, taken::contains)).isEqualTo("fresh");
	}
}
