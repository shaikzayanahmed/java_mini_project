package com.evnetwork.service;

import com.evnetwork.exception.GridOverloadException;

/**
 * Thread-safe power grid load balancer (Module 5: Synchronization).
 */
public class GridLoadBalancer {
    private final double maxGridCapacityKw;
    private double currentLoadKw;

    public GridLoadBalancer(double maxGridCapacityKw) {
        this.maxGridCapacityKw = maxGridCapacityKw;
        this.currentLoadKw = 0.0;
    }

    public synchronized double getMaxGridCapacityKw() {
        return maxGridCapacityKw;
    }

    public synchronized double getCurrentLoadKw() {
        return currentLoadKw;
    }

    public synchronized double getAvailableKw() {
        return Math.max(0.0, maxGridCapacityKw - currentLoadKw);
    }

    public synchronized void allocatePower(double requestedKw) throws GridOverloadException {
        double available = getAvailableKw();
        if (requestedKw > available) {
            throw new GridOverloadException(requestedKw, available);
        }
        currentLoadKw += requestedKw;
    }

    public synchronized void releasePower(double kw) {
        currentLoadKw = Math.max(0.0, currentLoadKw - kw);
    }
}

