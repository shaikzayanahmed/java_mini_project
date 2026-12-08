package com.evnetwork.concurrency;

import com.evnetwork.exception.EvNetworkException;
import com.evnetwork.model.ChargingSession;
import com.evnetwork.model.Vehicle;
import com.evnetwork.service.EvNetworkService;

/**
 * Worker thread representing an incoming EV arrival, charge cycle, and departure (Module 5).
 */
public class ChargingWorker extends Thread {
    private final EvNetworkService service;
    private final Vehicle vehicle;
    private final int preferredStation;
    private final long chargeDurationMs;
    private boolean succeeded;
    private String outcomeMessage;

    public ChargingWorker(
        String threadName,
        EvNetworkService service,
        Vehicle vehicle,
        int preferredStation,
        long chargeDurationMs
    ) {
        super(threadName);
        this.service = service;
        this.vehicle = vehicle;
        this.preferredStation = preferredStation;
        this.chargeDurationMs = chargeDurationMs;

        // Module 5: Thread Priorities (Low-battery EVs get MAX_PRIORITY)
        if (vehicle.isLowBatteryPriority()) {
            setPriority(Thread.MAX_PRIORITY);
        } else {
            setPriority(Thread.NORM_PRIORITY);
        }
    }

    public boolean isSucceeded() {
        return succeeded;
    }

    public String getOutcomeMessage() {
        return outcomeMessage;
    }

    @Override
    public void run() {
        ChargingSession session = null;
        try {
            session = service.startCharging(vehicle, preferredStation);
            Thread.sleep(chargeDurationMs);
            ChargingSession receipt = service.stopCharging(session.getBay().getBayId());
            succeeded = true;
            outcomeMessage = String.format(
                "%s charged %.2f kWh at %s",
                vehicle.getVehicleId(),
                receipt.getKwhDelivered(),
                session.getBay().getBayId()
            );
        } catch (EvNetworkException ex) {
            succeeded = false;
            outcomeMessage = vehicle.getVehicleId() + " rejected: " + ex.getMessage();
            service.log("SIM-ERR", "[" + getName() + "] " + outcomeMessage);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            succeeded = false;
            outcomeMessage = vehicle.getVehicleId() + " interrupted.";
        }
    }
}

