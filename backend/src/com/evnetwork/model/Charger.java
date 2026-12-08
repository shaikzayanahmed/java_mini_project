package com.evnetwork.model;

/**
 * Abstract base class for EV Chargers (Modules 2, 3, 4).
 */
public abstract class Charger {
    private final String chargerId;
    protected final double maxPowerKw;
    protected final double ratePerKwh;
    String supportedConnector; // package-private member for Module 4 package access demo

    public Charger(String chargerId, double maxPowerKw, double ratePerKwh, String supportedConnector) {
        this.chargerId = chargerId;
        this.maxPowerKw = maxPowerKw;
        this.ratePerKwh = ratePerKwh;
        this.supportedConnector = supportedConnector;
    }

    public String getChargerId() {
        return chargerId;
    }

    public double getMaxPowerKw() {
        return maxPowerKw;
    }

    public double getRatePerKwh() {
        return ratePerKwh;
    }

    public String getSupportedConnector() {
        return supportedConnector;
    }

    public double computeEffectivePowerKw(Vehicle vehicle) {
        return Math.min(this.maxPowerKw, vehicle.getMaxAcceptedKw());
    }

    public int estimateMinutes(double kwhNeeded, Vehicle vehicle) {
        double effectiveKw = computeEffectivePowerKw(vehicle);
        return (int) Math.ceil((kwhNeeded / effectiveKw) * 60.0); // explicit narrowing cast
    }

    public abstract String getChargerType();
}

