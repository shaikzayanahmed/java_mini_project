package com.evnetwork.model;

import com.evnetwork.interfaces.Billable;

/**
 * Represents an active or completed EV charging session (implements Billable).
 */
public class ChargingSession implements Billable {
    private static int sessionCounter = 1000;

    private final String sessionId;
    private final Vehicle vehicle;
    private final ChargingBay bay;
    private final double allocatedKw;
    private final long startTimeMs;
    private final boolean offPeak;
    private long endTimeMs;
    private double kwhDelivered;
    private double finalCost;
    private int loyaltyPoints;
    private boolean active;

    public ChargingSession(Vehicle vehicle, ChargingBay bay, double allocatedKw, boolean offPeak) {
        this.sessionId = "SES-" + (++sessionCounter);
        this.vehicle = vehicle;
        this.bay = bay;
        this.allocatedKw = allocatedKw;
        this.offPeak = offPeak;
        this.startTimeMs = System.currentTimeMillis();
        this.active = true;
    }

    public String getSessionId() {
        return sessionId;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public ChargingBay getBay() {
        return bay;
    }

    public double getAllocatedKw() {
        return allocatedKw;
    }

    public long getStartTimeMs() {
        return startTimeMs;
    }

    public long getEndTimeMs() {
        return endTimeMs;
    }

    public boolean isOffPeak() {
        return offPeak;
    }

    public double getKwhDelivered() {
        return kwhDelivered;
    }

    public double getFinalCost() {
        return finalCost;
    }

    public int getLoyaltyPoints() {
        return loyaltyPoints;
    }

    public boolean isActive() {
        return active;
    }

    /**
     * Completes the session, calculates energy delivered, applies Billable default/static methods,
     * and computes loyalty points using explicit type casting.
     */
    public void completeSession() {
        this.endTimeMs = System.currentTimeMillis();
        long elapsedMs = Math.max(1000L, endTimeMs - startTimeMs);
        // Accelerated simulation scale: 1 real second = 6 simulated minutes (0.1 hour)
        double simulatedHours = (elapsedMs / 1000.0) * 0.1;
        double maxPossibleKwh = vehicle.calculateRequiredKwh();
        this.kwhDelivered = Math.min(maxPossibleKwh, Math.max(1.5, allocatedKw * simulatedHours));

        double rawCost = calculateCost(kwhDelivered, bay.getCharger().getRatePerKwh());
        double discounted = applyOffPeakDiscount(rawCost, offPeak);
        this.finalCost = applyTax(discounted);

        // Explicit narrowing cast (double -> int) for Module 1
        this.loyaltyPoints = (int) Math.round(this.finalCost * 5.0);

        int addedPercent = (int) Math.round((kwhDelivered / vehicle.getBatteryCapacityKwh()) * 100.0);
        vehicle.setBatteryPercent(Math.min(Vehicle.MAX_BATTERY, vehicle.getBatteryPercent() + addedPercent));
        this.active = false;
    }

    @Override
    public double calculateCost(double kwhDelivered, double ratePerKwh) {
        return kwhDelivered * ratePerKwh;
    }
}

