package com.evnetwork.model;

/**
 * Intermediate class in multilevel inheritance: Vehicle -> FourWheelerEV -> SedanEV/SuvEV (Module 3).
 */
public abstract class FourWheelerEV extends Vehicle {
    protected final boolean regenerativeBraking;

    public FourWheelerEV(
        String vehicleId,
        String ownerName,
        int batteryPercent,
        double batteryCapacityKwh,
        boolean regenerativeBraking
    ) {
        super(vehicleId, ownerName, batteryPercent, batteryCapacityKwh);
        this.regenerativeBraking = regenerativeBraking;
    }

    public boolean hasRegenerativeBraking() {
        return regenerativeBraking;
    }

    @Override
    public String getRequiredConnector() {
        return "CCS2";
    }
}

