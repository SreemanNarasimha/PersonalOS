package com.sreeman.portfolio.common.util;

public final class Text {

	private Text() {
	}

	/** Trims, and turns blank strings into null so optional fields are stored consistently. */
	public static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}
}
