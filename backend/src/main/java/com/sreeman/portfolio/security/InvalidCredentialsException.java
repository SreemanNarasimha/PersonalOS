package com.sreeman.portfolio.security;

import com.sreeman.portfolio.common.exception.ApiException;
import org.springframework.http.HttpStatus;

/** Generic login failure: never reveals whether the email or the password was wrong. */
public class InvalidCredentialsException extends ApiException {

	public InvalidCredentialsException() {
		super(HttpStatus.UNAUTHORIZED, "invalid-credentials", "Invalid credentials",
				"The email or password is incorrect.");
	}
}
