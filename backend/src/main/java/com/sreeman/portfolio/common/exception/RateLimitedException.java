package com.sreeman.portfolio.common.exception;

import java.time.Duration;
import org.springframework.http.HttpStatus;

public class RateLimitedException extends ApiException {

	private final Duration retryAfter;

	public RateLimitedException(Duration retryAfter) {
		super(HttpStatus.TOO_MANY_REQUESTS, "rate-limited", "Too many requests",
				"Too many attempts. Please try again later.");
		this.retryAfter = retryAfter;
	}

	public Duration getRetryAfter() {
		return retryAfter;
	}
}
