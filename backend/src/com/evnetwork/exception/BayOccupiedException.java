package com.evnetwork.exception;

/**
 * Thrown when a requested charging bay is already occupied.
 */
public class BayOccupiedException extends EvNetworkException {
    private final String bayId;

    public BayOccupiedException(String bayId) {
        super("BAY_OCCUPIED", "Charging bay " + bayId + " is currently occupied.");
        this.bayId = bayId;
    }

    public String getBayId() {
        return bayId;
    }
}

