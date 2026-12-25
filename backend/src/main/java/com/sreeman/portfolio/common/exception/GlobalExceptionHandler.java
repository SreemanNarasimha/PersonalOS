package com.sreeman.portfolio.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Maps every error to application/problem+json (API_CONTRACT.md §2). Never exposes stack traces. */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ApiException.class)
	ResponseEntity<ProblemDetail> handleApi(ApiException ex, HttpServletRequest request) {
		ProblemDetail problem = Problems.of(ex.getStatus(), ex.getProblemType(), ex.getTitle(), ex.getMessage());
		if (ex instanceof FieldValidationException fve) {
			Problems.withFieldErrors(problem, List.of(Problems.fieldError(fve.getField(), fve.getMessage())));
			problem.setDetail("One or more fields are invalid.");
		}
		ResponseEntity.BodyBuilder builder = ResponseEntity.status(ex.getStatus());
		if (ex instanceof RateLimitedException rle) {
			builder.header(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, rle.getRetryAfter().toSeconds())));
		}
		return builder.body(withInstance(problem, request));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ProblemDetail> handleInvalidBody(MethodArgumentNotValidException ex, HttpServletRequest request) {
		List<Map<String, String>> errors = new ArrayList<>();
		for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
			errors.add(Problems.fieldError(fe.getField(), fe.getDefaultMessage()));
		}
		ex.getBindingResult().getGlobalErrors()
			.forEach(ge -> errors.add(Problems.fieldError(ge.getObjectName(), ge.getDefaultMessage())));
		return validation(errors, request);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	ResponseEntity<ProblemDetail> handleInvalidParams(HandlerMethodValidationException ex, HttpServletRequest request) {
		List<Map<String, String>> errors = new ArrayList<>();
		ex.getParameterValidationResults().forEach(result -> {
			String name = result.getMethodParameter().getParameterName();
			result.getResolvableErrors().forEach(err -> errors.add(Problems.fieldError(name, err.getDefaultMessage())));
		});
		return validation(errors, request);
	}

	@ExceptionHandler({ MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class })
	ResponseEntity<ProblemDetail> handleBadParam(Exception ex, HttpServletRequest request) {
		String name = ex instanceof MethodArgumentTypeMismatchException m ? m.getName()
				: ((MissingServletRequestParameterException) ex).getParameterName();
		return validation(List.of(Problems.fieldError(name, "is missing or has an invalid value")), request);
	}

	/** e.g. ?sort=doesNotExist,asc */
	@ExceptionHandler(PropertyReferenceException.class)
	ResponseEntity<ProblemDetail> handleBadSort(PropertyReferenceException ex, HttpServletRequest request) {
		return validation(List.of(Problems.fieldError("sort", "unknown property '" + ex.getPropertyName() + "'")),
				request);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ProblemDetail> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
		// Valid JSON with a wrong value type or unknown enum constant: report it as a field error
		if (ex.getCause() instanceof MismatchedInputException mismatch && !mismatch.getPath().isEmpty()) {
			return validation(List.of(Problems.fieldError(jsonPath(mismatch), "has an invalid value or type")),
					request);
		}
		ProblemDetail problem = Problems.of(HttpStatus.BAD_REQUEST, "malformed-request", "Malformed request",
				"The request body could not be read. Check the JSON syntax and value types.");
		return ResponseEntity.badRequest().body(withInstance(problem, request));
	}

	/** Jackson's reference path as "socialLinks[0].platform". */
	private static String jsonPath(MismatchedInputException ex) {
		StringBuilder path = new StringBuilder();
		for (JacksonException.Reference ref : ex.getPath()) {
			if (ref.getPropertyName() != null) {
				if (!path.isEmpty()) {
					path.append('.');
				}
				path.append(ref.getPropertyName());
			}
			else if (ref.getIndex() >= 0) {
				path.append('[').append(ref.getIndex()).append(']');
			}
		}
		return path.isEmpty() ? "body" : path.toString();
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ProblemDetail> handleIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
		log.info("Data integrity violation on {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
		ProblemDetail problem = Problems.of(HttpStatus.CONFLICT, "conflict", "Conflict",
				"The change conflicts with existing data (for example a duplicate name or a referenced item).");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(withInstance(problem, request));
	}

	@ExceptionHandler(NoResourceFoundException.class)
	ResponseEntity<ProblemDetail> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
		ProblemDetail problem = Problems.of(HttpStatus.NOT_FOUND, "not-found", "Not found", "No such endpoint.");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(withInstance(problem, request));
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<ProblemDetail> handleMethod(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
		ProblemDetail problem = Problems.of(HttpStatus.METHOD_NOT_ALLOWED, "method-not-allowed", "Method not allowed",
				ex.getMessage());
		return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(withInstance(problem, request));
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	ResponseEntity<ProblemDetail> handleMediaType(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
		ProblemDetail problem = Problems.of(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "unsupported-media-type",
				"Unsupported media type", ex.getMessage());
		return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(withInstance(problem, request));
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled error on {} {}", request.getMethod(), request.getRequestURI(), ex);
		ProblemDetail problem = Problems.of(HttpStatus.INTERNAL_SERVER_ERROR, "internal", "Internal error",
				"Something went wrong on our side.");
		return ResponseEntity.internalServerError().body(withInstance(problem, request));
	}

	private ResponseEntity<ProblemDetail> validation(List<Map<String, String>> errors, HttpServletRequest request) {
		ProblemDetail problem = Problems.of(HttpStatus.BAD_REQUEST, "validation", "Validation failed",
				"One or more fields are invalid.");
		Problems.withFieldErrors(problem, errors);
		return ResponseEntity.badRequest().body(withInstance(problem, request));
	}

	private static ProblemDetail withInstance(ProblemDetail problem, HttpServletRequest request) {
		problem.setInstance(URI.create(request.getRequestURI()));
		return problem;
	}
}
