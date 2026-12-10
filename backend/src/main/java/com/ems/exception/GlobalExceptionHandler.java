package com.ems.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleNotFound(
			ResourceNotFoundException exception, HttpServletRequest request) {
		return errorResponse(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ApiErrorResponse> handleConflict(
			ConflictException exception, HttpServletRequest request) {
		return errorResponse(HttpStatus.CONFLICT, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(BadRequestException.class)
	public ResponseEntity<ApiErrorResponse> handleBadRequest(
			BadRequestException exception, HttpServletRequest request) {
		return errorResponse(HttpStatus.BAD_REQUEST, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiErrorResponse> handleAuthentication(
			AuthenticationException exception, HttpServletRequest request) {
		return errorResponse(HttpStatus.UNAUTHORIZED, "Invalid email or password.", request, Map.of());
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
	public ResponseEntity<ApiErrorResponse> handleBadRequest(Exception exception, HttpServletRequest request) {
		return errorResponse(HttpStatus.BAD_REQUEST, "The request contains an invalid value.", request, Map.of());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> handleValidation(
			MethodArgumentNotValidException exception, HttpServletRequest request) {
		Map<String, String> validationErrors = exception.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(
						error -> error.getField(),
						error -> error.getDefaultMessage() == null ? "Invalid value" : error.getDefaultMessage(),
						(first, second) -> first,
						LinkedHashMap::new));
		return errorResponse(HttpStatus.BAD_REQUEST, "Please correct the invalid fields.", request, validationErrors);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiErrorResponse> handleDataConflict(
			DataIntegrityViolationException exception, HttpServletRequest request) {
		return errorResponse(HttpStatus.CONFLICT, "The change conflicts with existing data.", request, Map.of());
	}

	private ResponseEntity<ApiErrorResponse> errorResponse(HttpStatus status, String message,
			HttpServletRequest request, Map<String, String> validationErrors) {
		ApiErrorResponse response = new ApiErrorResponse(
				Instant.now(), status.value(), status.getReasonPhrase(), message, request.getRequestURI(), validationErrors);
		return ResponseEntity.status(status).body(response);
	}
}