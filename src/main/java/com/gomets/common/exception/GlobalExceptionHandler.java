package com.gomets.common.exception;

import java.util.Map;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(NotFoundException.class)
	public ResponseEntity<Map<String, String>> handleNotFound(NotFoundException ex) {
		return body(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
		return body(HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage());
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<Map<String, String>> handleConstraintViolation(ConstraintViolationException ex) {
		return body(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "요청 파라미터 값이 허용 범위를 벗어났습니다.");
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<Map<String, String>> handleMethodValidation(HandlerMethodValidationException ex) {
		return body(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "요청 파라미터 값이 허용 범위를 벗어났습니다.");
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<Map<String, String>> handleMissingParam(MissingServletRequestParameterException ex) {
		return body(HttpStatus.BAD_REQUEST, "BAD_REQUEST",
				"필수 요청 파라미터가 누락되었습니다: " + ex.getParameterName());
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<Map<String, String>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return body(HttpStatus.BAD_REQUEST, "BAD_REQUEST",
				"요청 파라미터 형식이 올바르지 않습니다: " + ex.getName());
	}

	private static ResponseEntity<Map<String, String>> body(HttpStatus status, String error, String message) {
		return ResponseEntity.status(status).body(Map.of("error", error, "message", message));
	}
}
