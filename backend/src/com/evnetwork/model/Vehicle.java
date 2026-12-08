package com.evnetwork.model;

import com.evnetwork.interfaces.Chargeable;

/**
 * Abstract base class for all Electric Vehicles (Modules 2 & 3).
 */
public abstract class Vehicle implements Chargeable {
    public static final int MAX_BATTERY = 100;
    private static int totalVehiclesCreated = 0;

    private final String vehicleId;
    private final String ownerName;
    protected int batteryPercent;
    protected double batteryCapacityKwh;

    public Vehicle(String vehicleId, String ownerName, int batteryPercent, double batteryCapacityKwh) {
        if (!Chargeable.isValidSoc(batteryPercent)) {
            throw new IllegalArgumentException("Battery percentage must be between 0 and 100.");
        }
        this.vehicleId = vehicleId;
        this.ownerName = ownerName;
        this.batteryPercent = batteryPercent;
        this.batteryCapacityKwh = batteryCapacityKwh;
        totalVehiclesCreated++;
    }

    public static int getTotalVehiclesCreated() {
        return totalVehiclesCreated;
    }

    public final String getVehicleId() {
        return vehicleId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public int getBatteryPercent() {
        return batteryPercent;
    }

    public void setBatteryPercent(int batteryPercent) {
        if (Chargeable.isValidSoc(batteryPercent)) {
            this.batteryPercent = batteryPercent;
        }
    }

    public double getBatteryCapacityKwh() {
        return batteryCapacityKwh;
    }

    public boolean isLowBatteryPriority() {
        return batteryPercent <= 20;
    }

    /**
     * Demonstrates automatic type promotion and casting (Module 1).
     */
    public double calculateRequiredKwh() {
        int remainingPercent = MAX_BATTERY - batteryPercent; // int
        return (remainingPercent / 100.0) * batteryCapacityKwh; // promoted to double
    }

    public abstract String getVehicleCategory();
}

