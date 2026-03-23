package com.tsf.dpi.common.handler;

import com.tsf.dpi.common.dto.ErrorResponse;
import com.tsf.dpi.common.exception.DetectionException;
import com.tsf.dpi.common.exception.ExternalServiceException;
import com.tsf.dpi.common.exception.InvalidPayloadException;
import com.tsf.dpi.common.exception.ResourceNotFoundException;
import com.tsf.dpi.common.exception.ValidationException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/test");
    }

    @Test
    void handleResourceNotFound_returns404() {
        var ex = new ResourceNotFoundException("SignatureRule", "id", 99L);
        ResponseEntity<ErrorResponse> response = handler.handleNotFound(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(404);
        assertThat(response.getBody().getErrorCode()).isEqualTo("RESOURCE_NOT_FOUND");
        assertThat(response.getBody().getMessage()).contains("SignatureRule");
    }

    @Test
    void handleValidation_returns400_withFieldErrors() {
        var ex = new ValidationException("Validation failed", Map.of("sourceIp", "must not be blank"));
        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getFieldErrors()).containsKey("sourceIp");
    }

    @Test
    void handleInvalidPayload_returns422() {
        var ex = new InvalidPayloadException("Malformed packet payload");
        ResponseEntity<ErrorResponse> response = handler.handleInvalidPayload(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getErrorCode()).isEqualTo("INVALID_PAYLOAD");
    }

    @Test
    void handleExternalService_returns502() {
        var ex = new ExternalServiceException("firewall-service", "Connection refused");
        ResponseEntity<ErrorResponse> response = handler.handleExternalService(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).contains("firewall-service");
    }

    @Test
    void handleDetection_returns500() {
        var ex = new DetectionException("Pattern matching engine crashed");
        ResponseEntity<ErrorResponse> response = handler.handleDetection(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getErrorCode()).isEqualTo("DETECTION_ERROR");
    }

    @Test
    void handleGeneric_returns500_withGenericMessage() {
        var ex = new RuntimeException("Something went wrong");
        ResponseEntity<ErrorResponse> response = handler.handleGeneric(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getErrorCode()).isEqualTo("INTERNAL_ERROR");
        assertThat(response.getBody().getMessage()).isEqualTo("An unexpected error occurred");
    }

    @Test
    void errorResponse_timestampIsSet() {
        var ex = new ResourceNotFoundException("Alert", "id", "abc");
        ResponseEntity<ErrorResponse> response = handler.handleNotFound(ex, request);

        assertThat(response.getBody().getTimestamp()).isNotNull();
        assertThat(response.getBody().getPath()).isEqualTo("/api/test");
    }
}