package com.sreeman.portfolio.common.exception;

import org.springframework.http.HttpStatus;

public class NotFoundException extends ApiException {

	public NotFoundException(String detail) {
		super(HttpStatus.NOT_FOUND, "not-found", "Not found", detail);
	}

	public static NotFoundException of(String entity, Object id) {
		return new NotFoundException(entity + " " + id + " was not found.");
	}
}
