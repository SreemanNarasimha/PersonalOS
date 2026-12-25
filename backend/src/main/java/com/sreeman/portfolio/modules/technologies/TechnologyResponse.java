package com.sreeman.portfolio.modules.technologies;

public record TechnologyResponse(long id, String name, String slug) {

	public static TechnologyResponse of(Technology t) {
		return new TechnologyResponse(t.getId(), t.getName(), t.getSlug());
	}
}
