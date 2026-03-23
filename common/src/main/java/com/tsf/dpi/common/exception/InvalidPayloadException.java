package com.tsf.dpi.common.exception;

public class InvalidPayloadException extends DpiException {

    public InvalidPayloadException(String message) {
        super("INVALID_PAYLOAD", message);
    }

    public InvalidPayloadException(String message, Throwable cause) {
        super("INVALID_PAYLOAD", message, cause);
    }
}