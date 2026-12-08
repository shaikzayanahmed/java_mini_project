package com.evnetwork.exception;

/**
 * Thrown when a vehicle's connector is incompatible with the selected charger.
 */
public class IncompatibleConnectorException extends EvNetworkException {
    public IncompatibleConnectorException(String vehicleConnector, String chargerConnector) {
        super(
            "INCOMPATIBLE_CONNECTOR",
            "Connector mismatch: vehicle requires " + vehicleConnector + " but bay provides " + chargerConnector + "."
        );
    }
}

