package com.sreeman.portfolio.common.exception;

import org.springframework.http.HttpStatus;

/** Base for errors that map to an RFC 9457 problem response (API_CONTRACT.md §2). */
public abstract class ApiException extends RuntimeException {

	private final HttpStatus status;
	private final String problemType;
	private final String title;

	protected ApiException(HttpStatus status, String problemType, String title, String detail) {
		super(detail);
		this.status = status;
		this.problemType = problemType;
		this.title = title;
	}

	public HttpStatus getStatus() {
		return status;
	}

	public String getProblemType() {
		return problemType;
	}

	public String getTitle() {
		return title;
	}
}
