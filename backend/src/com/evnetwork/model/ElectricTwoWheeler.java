package com.evnetwork.model;

/**
 * Two-wheeler EV using TYPE2 AC connector (Module 3).
 */
public class ElectricTwoWheeler extends Vehicle {
    private final boolean removableBattery;

    public ElectricTwoWheeler(String vehicleId, String ownerName, int batteryPercent, boolean removableBattery) {
        super(vehicleId, ownerName, batteryPercent, 4.5);
        this.removableBattery = removableBattery;
    }

    public boolean hasRemovableBattery() {
        return removableBattery;
    }

    @Override
    public String getRequiredConnector() {
        return "TYPE2";
    }

    @Override
    public double getMaxAcceptedKw() {
        return 7.4;
    }

    @Override
    public String getVehicleCategory() {
        return "Two-Wheeler";
    }
}

