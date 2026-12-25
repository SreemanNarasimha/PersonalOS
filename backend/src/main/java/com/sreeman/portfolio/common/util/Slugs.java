package com.sreeman.portfolio.common.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/** Builds URL slugs that satisfy the schema check {@code ^[a-z0-9]+(-[a-z0-9]+)*$}. */
public final class Slugs {

	public static final String PATTERN = "^[a-z0-9]+(-[a-z0-9]+)*$";

	private Slugs() {
	}

	/** "Lumora — E-Commerce!" → "lumora-e-commerce". Returns "item" if nothing usable remains. */
	public static String slugify(String text, int maxLength) {
		String ascii = Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFKD).replaceAll("\\p{M}", "");
		String slug = ascii.toLowerCase(Locale.ROOT)
			.replace("+", " plus ")
			.replace("#", " sharp ")
			.replaceAll("[^a-z0-9]+", "-")
			.replaceAll("(^-+|-+$)", "");
		if (slug.length() > maxLength) {
			slug = slug.substring(0, maxLength).replaceAll("-+$", "");
		}
		return slug.isEmpty() ? "item" : slug;
	}

	/** Appends -2, -3, … until {@code taken} returns false. */
	public static String unique(String base, int maxLength, Predicate<String> taken) {
		if (!taken.test(base)) {
			return base;
		}
		for (int i = 2;; i++) {
			String suffix = "-" + i;
			String stem = base.length() + suffix.length() > maxLength
					? base.substring(0, maxLength - suffix.length()).replaceAll("-+$", "") : base;
			String candidate = stem + suffix;
			if (!taken.test(candidate)) {
				return candidate;
			}
		}
	}
}
