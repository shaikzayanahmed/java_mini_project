package com.evnetwork.exception;

/**
 * Thrown when attempting to stop or query a non-existent or already closed session.
 */
public class InvalidSessionException extends EvNetworkException {
    public InvalidSessionException(String message) {
        super("INVALID_SESSION", message);
    }
}

