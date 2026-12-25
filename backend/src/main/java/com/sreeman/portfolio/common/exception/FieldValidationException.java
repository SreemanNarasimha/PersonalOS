package com.sreeman.portfolio.common.exception;

import org.springframework.http.HttpStatus;

/** A business-rule validation failure tied to one request field (e.g. an unknown media id). */
public class FieldValidationException extends ApiException {

	private final String field;

	public FieldValidationException(String field, String message) {
		super(HttpStatus.BAD_REQUEST, "validation", "Validation failed", message);
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
