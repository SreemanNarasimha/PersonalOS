package com.sreeman.portfolio.modules.technologies;

import com.sreeman.portfolio.common.exception.FieldValidationException;
import com.sreeman.portfolio.common.util.Slugs;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TechnologyService {

	static final int MAX_NAME = 60;
	private static final int MAX_SLUG = 70;

	private final TechnologyRepository repository;

	public TechnologyService(TechnologyRepository repository) {
		this.repository = repository;
	}

	/**
	 * Maps names to catalogue entries in the given order, creating unknown ones.
	 * Duplicates (case-insensitive) are collapsed; blank names are rejected.
	 */
	@Transactional
	public List<Technology> resolveAll(List<String> names, String field) {
		if (names == null) {
			return new ArrayList<>();
		}
		Map<String, String> unique = new LinkedHashMap<>();
		for (String raw : names) {
			String name = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
			if (name.isEmpty() || name.length() > MAX_NAME) {
				throw new FieldValidationException(field, "each technology must be 1–" + MAX_NAME + " characters");
			}
			unique.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
		}
		List<Technology> result = new ArrayList<>(unique.size());
		for (String name : unique.values()) {
			result.add(repository.findByNameIgnoreCase(name).orElseGet(() -> create(name)));
		}
		return result;
	}

	@Transactional(readOnly = true)
	public List<TechnologyResponse> usedByPublishedProjects() {
		return repository.findUsedByPublishedProjects().stream().map(TechnologyResponse::of).toList();
	}

	private Technology create(String name) {
		String slug = Slugs.unique(Slugs.slugify(name, MAX_SLUG), MAX_SLUG, repository::existsBySlug);
		return repository.save(new Technology(name, slug));
	}
}
