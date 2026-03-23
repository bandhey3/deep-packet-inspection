package com.tsf.dpi.common.exception;

public class ExternalServiceException extends DpiException {

    public ExternalServiceException(String serviceName, String message) {
        super("EXTERNAL_SERVICE_ERROR", String.format("[%s] %s", serviceName, message));
    }

    public ExternalServiceException(String serviceName, String message, Throwable cause) {
        super("EXTERNAL_SERVICE_ERROR", String.format("[%s] %s", serviceName, message), cause);
    }
}