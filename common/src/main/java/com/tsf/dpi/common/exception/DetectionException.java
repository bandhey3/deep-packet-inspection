package com.tsf.dpi.common.exception;

public class DetectionException extends DpiException {

    public DetectionException(String message) {
        super("DETECTION_ERROR", message);
    }

    public DetectionException(String message, Throwable cause) {
        super("DETECTION_ERROR", message, cause);
    }
}