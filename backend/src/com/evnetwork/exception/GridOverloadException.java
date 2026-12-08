package com.evnetwork.exception;

/**
 * Thrown when allocating a charger would exceed the shared power grid capacity.
 */
public class GridOverloadException extends EvNetworkException {
    private final double requestedKw;
    private final double availableKw;

    public GridOverloadException(double requestedKw, double availableKw) {
        super(
            "GRID_OVERLOAD",
            String.format("Grid overload: requested %.1f kW, but only %.1f kW available.", requestedKw, availableKw)
        );
        this.requestedKw = requestedKw;
        this.availableKw = availableKw;
    }

    public double getRequestedKw() {
        return requestedKw;
    }

    public double getAvailableKw() {
        return availableKw;
    }
}

