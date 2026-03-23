package com.tsf.dpi.common.exception;

import lombok.Getter;

@Getter
public class DpiException extends RuntimeException {

    private final String errorCode;

    public DpiException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public DpiException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
}