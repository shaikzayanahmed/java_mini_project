package com.evnetwork.interfaces;

/**
 * Chargeable contract for EVs (Module 3: Interfaces with default, static, private methods).
 */
public interface Chargeable {
    String getRequiredConnector();

    double getMaxAcceptedKw();

    default boolean isFastChargeCompatible() {
        return isHighPowerConnector(getRequiredConnector());
    }

    static boolean isValidSoc(int batteryPercent) {
        return batteryPercent >= 0 && batteryPercent <= 100;
    }

    private boolean isHighPowerConnector(String connector) {
        return "CCS2".equalsIgnoreCase(connector) || "CHADEMO".equalsIgnoreCase(connector);
    }
}

