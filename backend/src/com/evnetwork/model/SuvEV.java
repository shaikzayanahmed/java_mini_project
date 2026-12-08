package com.evnetwork.model;

/**
 * Leaf class in multilevel hierarchy (Vehicle -> FourWheelerEV -> SuvEV).
 */
public class SuvEV extends FourWheelerEV {
    private final boolean allWheelDrive;

    public SuvEV(String vehicleId, String ownerName, int batteryPercent, boolean allWheelDrive) {
        super(vehicleId, ownerName, batteryPercent, 95.0, true);
        this.allWheelDrive = allWheelDrive;
    }

    public boolean isAllWheelDrive() {
        return allWheelDrive;
    }

    @Override
    public double getMaxAcceptedKw() {
        return 180.0;
    }

    @Override
    public String getVehicleCategory() {
        return "SUV EV";
    }
}

