package com.beniamin.finvista.common;

import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
	@ExceptionHandler(ApiException.class)
	public ProblemDetail handleApiException(ApiException ex) {
		return problem(ex.status(), ex.code(), ex.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
		String detail = ex.getBindingResult().getFieldErrors().stream()
			.map(FieldError::getDefaultMessage)
			.collect(Collectors.joining("; "));
		return problem(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", detail);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ProblemDetail handleConstraint(ConstraintViolationException ex) {
		return problem(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.getMessage());
	}

	@ExceptionHandler(AuthenticationException.class)
	public ProblemDetail handleAuth(AuthenticationException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication failed");
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
		return problem(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnexpected(Exception ex) {
		log.error("Unhandled exception", ex);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong");
	}

	private ProblemDetail problem(HttpStatus status, String code, String message) {
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
		detail.setType(URI.create("https://api.finvista.local/problems/" + code.toLowerCase()));
		detail.setTitle(status.getReasonPhrase());
		detail.setProperty("code", code);
		detail.setProperty("message", message);
		detail.setProperty("status", status.value());
		return detail;
	}
}
