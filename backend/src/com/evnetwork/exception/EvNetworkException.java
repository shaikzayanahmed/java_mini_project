package com.evnetwork.exception;

/**
 * Base custom exception for the EV Charging Network (Module 4).
 */
public class EvNetworkException extends Exception {
    private final String errorCode;

    public EvNetworkException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public EvNetworkException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}

