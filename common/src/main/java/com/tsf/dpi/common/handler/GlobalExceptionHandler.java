package com.tsf.dpi.common.handler;

import com.tsf.dpi.common.dto.ErrorResponse;
import com.tsf.dpi.common.exception.DetectionException;
import com.tsf.dpi.common.exception.DpiException;
import com.tsf.dpi.common.exception.ExternalServiceException;
import com.tsf.dpi.common.exception.InvalidPayloadException;
import com.tsf.dpi.common.exception.ResourceNotFoundException;
import com.tsf.dpi.common.exception.ValidationException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ── 404 ──────────────────────────────────────────────────────────────────
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            ResourceNotFoundException ex, HttpServletRequest request) {
        log.warn("Resource not found: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(404, ex.getErrorCode(), ex.getMessage(), request.getRequestURI()));
    }

    // ── 400 validation (bean validation via @Valid) ───────────────────────────
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBeanValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        fe -> fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "Invalid value",
                        (existing, replacement) -> existing
                ));
        log.warn("Validation failed: {}", fieldErrors);
        ErrorResponse body = ErrorResponse.builder()
                .status(400)
                .errorCode("VALIDATION_ERROR")
                .message("Request validation failed")
                .path(request.getRequestURI())
                .fieldErrors(fieldErrors)
                .build();
        return ResponseEntity.badRequest().body(body);
    }

    // ── 400 validation (manual ValidationException) ──────────────────────────
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            ValidationException ex, HttpServletRequest request) {
        log.warn("Validation exception: {}", ex.getMessage());
        ErrorResponse body = ErrorResponse.builder()
                .status(400)
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .fieldErrors(ex.getFieldErrors())
                .build();
        return ResponseEntity.badRequest().body(body);
    }

    // ── 422 invalid payload ───────────────────────────────────────────────────
    @ExceptionHandler(InvalidPayloadException.class)
    public ResponseEntity<ErrorResponse> handleInvalidPayload(
            InvalidPayloadException ex, HttpServletRequest request) {
        log.warn("Invalid payload: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ErrorResponse.of(422, ex.getErrorCode(), ex.getMessage(), request.getRequestURI()));
    }

    // ── 502 external service failure ─────────────────────────────────────────
    @ExceptionHandler(ExternalServiceException.class)
    public ResponseEntity<ErrorResponse> handleExternalService(
            ExternalServiceException ex, HttpServletRequest request) {
        log.error("External service error: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .body(ErrorResponse.of(502, ex.getErrorCode(), ex.getMessage(), request.getRequestURI()));
    }

    // ── 500 detection failure ─────────────────────────────────────────────────
    @ExceptionHandler(DetectionException.class)
    public ResponseEntity<ErrorResponse> handleDetection(
            DetectionException ex, HttpServletRequest request) {
        log.error("Detection error: {}", ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, ex.getErrorCode(), ex.getMessage(), request.getRequestURI()));
    }

    // ── 500 any other DpiException ────────────────────────────────────────────
    @ExceptionHandler(DpiException.class)
    public ResponseEntity<ErrorResponse> handleDpi(
            DpiException ex, HttpServletRequest request) {
        log.error("DPI error [{}]: {}", ex.getErrorCode(), ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, ex.getErrorCode(), ex.getMessage(), request.getRequestURI()));
    }

    // ── 500 unexpected ────────────────────────────────────────────────────────
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(
            Exception ex, HttpServletRequest request) {
        log.error("Unexpected error at {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, "INTERNAL_ERROR", "An unexpected error occurred", request.getRequestURI()));
    }
}