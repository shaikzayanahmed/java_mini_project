package com.evnetwork.model;

/**
 * Leaf class in multilevel hierarchy (Vehicle -> FourWheelerEV -> SedanEV).
 */
public class SedanEV extends FourWheelerEV {
    public SedanEV(String vehicleId, String ownerName, int batteryPercent) {
        super(vehicleId, ownerName, batteryPercent, 60.0, true);
    }

    @Override
    public double getMaxAcceptedKw() {
        return 100.0;
    }

    @Override
    public String getVehicleCategory() {
        return "Sedan EV";
    }
}

