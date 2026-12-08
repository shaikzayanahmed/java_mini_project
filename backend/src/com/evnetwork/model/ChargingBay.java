package com.evnetwork.model;

import com.evnetwork.exception.BayOccupiedException;
import com.evnetwork.exception.IncompatibleConnectorException;

/**
 * Represents a physical charging bay in the 2D station-bay grid.
 */
public class ChargingBay {
    private final String bayId;
    private final int stationIndex;
    private final int bayIndex;
    private final Charger charger;
    private boolean occupied;
    private ChargingSession activeSession;

    public ChargingBay(String bayId, int stationIndex, int bayIndex, Charger charger) {
        this.bayId = bayId;
        this.stationIndex = stationIndex;
        this.bayIndex = bayIndex;
        this.charger = charger;
        this.occupied = false;
    }

    public String getBayId() {
        return bayId;
    }

    public int getStationIndex() {
        return stationIndex;
    }

    public int getBayIndex() {
        return bayIndex;
    }

    public Charger getCharger() {
        return charger;
    }

    public synchronized boolean isOccupied() {
        return occupied;
    }

    public synchronized ChargingSession getActiveSession() {
        return activeSession;
    }

    public synchronized boolean isCompatibleWith(Vehicle vehicle) {
        String vehicleConn = vehicle.getRequiredConnector();
        String chargerConn = charger.getSupportedConnector();
        if ("TYPE2".equalsIgnoreCase(vehicleConn)) {
            return "TYPE2".equalsIgnoreCase(chargerConn);
        }
        // Four-wheelers (CCS2) can use CCS2 fast/ultra-fast, or fallback to AC TYPE2 with adapter
        return "CCS2".equalsIgnoreCase(chargerConn) || "TYPE2".equalsIgnoreCase(chargerConn);
    }

    public synchronized void occupy(ChargingSession session)
        throws BayOccupiedException, IncompatibleConnectorException {
        if (occupied) {
            throw new BayOccupiedException(bayId);
        }
        if (!isCompatibleWith(session.getVehicle())) {
            throw new IncompatibleConnectorException(
                session.getVehicle().getRequiredConnector(),
                charger.getSupportedConnector()
            );
        }
        this.occupied = true;
        this.activeSession = session;
    }

    public synchronized ChargingSession release() {
        ChargingSession finished = this.activeSession;
        this.occupied = false;
        this.activeSession = null;
        return finished;
    }
}

