package com.evnetwork.service;

import com.evnetwork.exception.BayOccupiedException;
import com.evnetwork.exception.EvNetworkException;
import com.evnetwork.exception.GridOverloadException;
import com.evnetwork.exception.IncompatibleConnectorException;
import com.evnetwork.exception.InvalidSessionException;
import com.evnetwork.interfaces.Billable;
import com.evnetwork.model.ACCharger;
import com.evnetwork.model.Charger;
import com.evnetwork.model.ChargingBay;
import com.evnetwork.model.ChargingSession;
import com.evnetwork.model.DCFastCharger;
import com.evnetwork.model.ElectricTwoWheeler;
import com.evnetwork.model.SedanEV;
import com.evnetwork.model.SuvEV;
import com.evnetwork.model.UltraFastCharger;
import com.evnetwork.model.Vehicle;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

/**
 * Core EV Network Service managing a 2D array of stations & bays,
 * overloaded charging methods, nested exception handling, and synchronized state.
 */
public class EvNetworkService {
    public static final int STATION_COUNT = 3;
    public static final int BAYS_PER_STATION = 4;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ChargingBay[][] stationBays; // Module 1: 2D Array
    private final String[] stationNames = {
        "Station A - Downtown Hub",
        "Station B - Highway Express",
        "Station C - Tech Park"
    };
    private final GridLoadBalancer loadBalancer;
    private final List<ChargingSession> completedSessions;
    private final LinkedList<String> activityLogs;
    private double totalRevenue = 0.0;
    private boolean offPeakMode = false;

    public EvNetworkService(double maxGridCapacityKw) {
        this.loadBalancer = new GridLoadBalancer(maxGridCapacityKw);
        this.stationBays = new ChargingBay[STATION_COUNT][BAYS_PER_STATION];
        this.completedSessions = new ArrayList<>();
        this.activityLogs = new LinkedList<>();
        initializeNetwork();
    }

    private void initializeNetwork() {
        for (int s = 0; s < STATION_COUNT; s++) {
            for (int b = 0; b < BAYS_PER_STATION; b++) {
                String bayId = "S" + (s + 1) + "-B" + (b + 1);
                Charger charger;
                switch (b) { // Module 1: switch statement
                    case 0:
                        charger = new ACCharger("CHG-AC-" + bayId);
                        break;
                    case 1:
                    case 2:
                        charger = new DCFastCharger("CHG-DC-" + bayId);
                        break;
                    default:
                        charger = new UltraFastCharger("CHG-UF-" + bayId);
                        break;
                }
                stationBays[s][b] = new ChargingBay(bayId, s, b, charger);
            }
        }
        log("INFO", "Initialized 3 stations x 4 bays (12 chargers) | Grid Cap: " + loadBalancer.getMaxGridCapacityKw() + " kW");
    }

    public synchronized boolean isOffPeakMode() {
        return offPeakMode;
    }

    public synchronized void setOffPeakMode(boolean offPeakMode) {
        this.offPeakMode = offPeakMode;
        log("INFO", "Off-peak tariff mode set to: " + (offPeakMode ? "ON (15% discount)" : "OFF"));
    }

    public GridLoadBalancer getLoadBalancer() {
        return loadBalancer;
    }

    public ChargingBay[][] getStationBays() {
        return stationBays;
    }

    public String[] getStationNames() {
        return stationNames;
    }

    public synchronized double getTotalRevenue() {
        return totalRevenue;
    }

    public synchronized List<ChargingSession> getCompletedSessions() {
        return Collections.unmodifiableList(new ArrayList<>(completedSessions));
    }

    public synchronized List<String> getRecentLogs() {
        return new ArrayList<>(activityLogs);
    }

    public synchronized void log(String level, String message) {
        String entry = "[" + LocalTime.now().format(TIME_FMT) + "] [" + level + "] " + message;
        activityLogs.addFirst(entry);
        while (activityLogs.size() > 60) {
            activityLogs.removeLast();
        }
    }

    /**
     * Helper factory using switch to create Vehicle subclasses (Module 1 & 3).
     */
    public Vehicle createVehicle(String type, String vehicleId, String ownerName, int batteryPercent) {
        String normalized = type == null ? "SEDAN" : type.trim().toUpperCase();
        switch (normalized) {
            case "TWOWHEELER":
            case "SCOOTER":
            case "BIKE":
                return new ElectricTwoWheeler(vehicleId, ownerName, batteryPercent, true);
            case "SUV":
                return new SuvEV(vehicleId, ownerName, batteryPercent, true);
            case "SEDAN":
            default:
                return new SedanEV(vehicleId, ownerName, batteryPercent);
        }
    }

    /**
     * Overloaded method #1: Auto-assign best available bay across all stations (Module 2).
     */
    public ChargingSession startCharging(Vehicle vehicle) throws EvNetworkException {
        return startCharging(vehicle, -1);
    }

    /**
     * Overloaded method #2: Prefer a specific station index, or -1 for any station (Module 2).
     */
    public synchronized ChargingSession startCharging(Vehicle vehicle, int preferredStation) throws EvNetworkException {
        ChargingBay selectedBay = findAvailableBay(vehicle, preferredStation);
        if (selectedBay == null) {
            throw new BayOccupiedException("ALL_COMPATIBLE_BAYS");
        }

        double effectiveKw = selectedBay.getCharger().computeEffectivePowerKw(vehicle);
        boolean powerAllocated = false;

        try {
            loadBalancer.allocatePower(effectiveKw);
            powerAllocated = true;

            ChargingSession session = new ChargingSession(vehicle, selectedBay, effectiveKw, offPeakMode);
            selectedBay.occupy(session);
            log(
                "CHARGE",
                String.format(
                    "%s (%s, %d%%) plugged into %s @ %.1f kW [Thread: %s]",
                    vehicle.getVehicleId(),
                    vehicle.getVehicleCategory(),
                    vehicle.getBatteryPercent(),
                    selectedBay.getBayId(),
                    effectiveKw,
                    Thread.currentThread().getName()
                )
            );
            return session;
        } catch (BayOccupiedException | IncompatibleConnectorException ex) { // Module 4: multi-catch
            if (powerAllocated) {
                loadBalancer.releasePower(effectiveKw);
            }
            log("WARN", ex.getMessage());
            throw ex;
        } catch (GridOverloadException ex) {
            log("ERROR", ex.getMessage());
            throw ex;
        }
    }

    /**
     * Starts charging on an explicit bayId (used when user clicks a specific bay in UI).
     */
    public synchronized ChargingSession startChargingAtBay(Vehicle vehicle, String bayId) throws EvNetworkException {
        ChargingBay target = findBayById(bayId);
        if (target == null) {
            throw new InvalidSessionException("Unknown bay ID: " + bayId);
        }
        if (target.isOccupied()) {
            throw new BayOccupiedException(bayId);
        }
        if (!target.isCompatibleWith(vehicle)) {
            throw new IncompatibleConnectorException(
                vehicle.getRequiredConnector(),
                target.getCharger().getSupportedConnector()
            );
        }

        double effectiveKw = target.getCharger().computeEffectivePowerKw(vehicle);
        loadBalancer.allocatePower(effectiveKw);
        try {
            ChargingSession session = new ChargingSession(vehicle, target, effectiveKw, offPeakMode);
            target.occupy(session);
            log("CHARGE", vehicle.getVehicleId() + " plugged into " + bayId + " @ " + effectiveKw + " kW");
            return session;
        } catch (EvNetworkException ex) {
            loadBalancer.releasePower(effectiveKw);
            throw ex;
        }
    }

    /**
     * Stops charging at a bay; demonstrates nested try-catch-finally (Module 4).
     */
    public synchronized ChargingSession stopCharging(String bayId) throws EvNetworkException {
        ChargingBay bay = findBayById(bayId);
        if (bay == null) {
            throw new InvalidSessionException("Bay not found: " + bayId);
        }

        ChargingSession session = null;
        try { // Outer try
            if (!bay.isOccupied() || bay.getActiveSession() == null) {
                throw new InvalidSessionException("Bay " + bayId + " has no active charging session.");
            }
            session = bay.release();
            try { // Nested try (Module 4)
                session.completeSession();
                totalRevenue += session.getFinalCost();
                completedSessions.add(0, session);
                if (completedSessions.size() > 30) {
                    completedSessions.remove(completedSessions.size() - 1);
                }
                log(
                    "RECEIPT",
                    String.format(
                        "%s finished at %s | %.2f kWh | %s | +%d pts",
                        session.getVehicle().getVehicleId(),
                        bayId,
                        session.getKwhDelivered(),
                        Billable.formatCurrency(session.getFinalCost()),
                        session.getLoyaltyPoints()
                    )
                );
            } catch (IllegalArgumentException billingEx) {
                log("ERROR", "Billing calculation failed for " + bayId + ": " + billingEx.getMessage());
                throw new InvalidSessionException("Billing error: " + billingEx.getMessage());
            }
            return session;
        } finally {
            if (session != null) {
                loadBalancer.releasePower(session.getAllocatedKw());
            }
        }
    }

    private ChargingBay findAvailableBay(Vehicle vehicle, int preferredStation) {
        // First pass: check preferred station if valid
        if (preferredStation >= 0 && preferredStation < STATION_COUNT) {
            for (ChargingBay bay : stationBays[preferredStation]) { // for-each loop (Module 1)
                if (bay.isOccupied()) {
                    continue; // Module 1: continue
                }
                if (bay.isCompatibleWith(vehicle)) {
                    return bay;
                }
            }
        }

        // Second pass: scan all stations in 2D array
        for (int s = 0; s < stationBays.length; s++) {
            for (int b = 0; b < stationBays[s].length; b++) {
                ChargingBay bay = stationBays[s][b];
                if (!bay.isOccupied() && bay.isCompatibleWith(vehicle)) {
                    return bay; // Module 1: return
                }
            }
        }
        return null;
    }

    private ChargingBay findBayById(String bayId) {
        for (ChargingBay[] row : stationBays) {
            for (ChargingBay bay : row) {
                if (bay.getBayId().equalsIgnoreCase(bayId)) {
                    return bay;
                }
            }
        }
        return null;
    }
}

