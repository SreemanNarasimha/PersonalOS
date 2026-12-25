package com.sreeman.portfolio.common.util;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public final class Times {

	private Times() {
	}

	/** Current time at PostgreSQL precision, so a value reads back exactly as it was returned. */
	public static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}
}
