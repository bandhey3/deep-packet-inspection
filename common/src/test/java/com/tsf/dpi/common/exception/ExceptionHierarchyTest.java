package com.tsf.dpi.common.exception;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionHierarchyTest {

    @Test
    void allExceptions_extendDpiException() {
        assertThat(new ResourceNotFoundException("x")).isInstanceOf(DpiException.class);
        assertThat(new ValidationException("x")).isInstanceOf(DpiException.class);
        assertThat(new DetectionException("x")).isInstanceOf(DpiException.class);
        assertThat(new ExternalServiceException("svc", "x")).isInstanceOf(DpiException.class);
        assertThat(new InvalidPayloadException("x")).isInstanceOf(DpiException.class);
    }

    @Test
    void allExceptions_extendRuntimeException() {
        assertThat(new DpiException("CODE", "msg")).isInstanceOf(RuntimeException.class);
    }

    @Test
    void resourceNotFound_formatsMessage() {
        var ex = new ResourceNotFoundException("BlockedIp", "ip", "1.2.3.4");
        assertThat(ex.getMessage()).isEqualTo("BlockedIp not found with ip: '1.2.3.4'");
        assertThat(ex.getErrorCode()).isEqualTo("RESOURCE_NOT_FOUND");
    }

    @Test
    void validationException_holdsFieldErrors() {
        var errors = Map.of("ip", "invalid format", "port", "must be positive");
        var ex = new ValidationException("Validation failed", errors);
        assertThat(ex.getFieldErrors()).containsKeys("ip", "port");
    }

    @Test
    void externalServiceException_includesServiceName() {
        var ex = new ExternalServiceException("signature-service", "timeout");
        assertThat(ex.getMessage()).isEqualTo("[signature-service] timeout");
        assertThat(ex.getErrorCode()).isEqualTo("EXTERNAL_SERVICE_ERROR");
    }

    @Test
    void dpiException_preservesCause() {
        var cause = new RuntimeException("root cause");
        var ex = new DetectionException("Detection failed", cause);
        assertThat(ex.getCause()).isSameAs(cause);
    }
}