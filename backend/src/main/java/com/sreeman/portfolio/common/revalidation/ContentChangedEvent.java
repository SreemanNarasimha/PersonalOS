package com.sreeman.portfolio.common.revalidation;

import java.util.Set;

/**
 * Published after a change that affects public pages. Carries the frontend cache
 * tags to refresh (API_CONTRACT.md §6).
 */
public record ContentChangedEvent(Set<String> tags) {

	public static ContentChangedEvent of(String... tags) {
		return new ContentChangedEvent(Set.of(tags));
	}
}
