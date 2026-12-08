package com.evnetwork.concurrency;

import com.evnetwork.model.Vehicle;
import com.evnetwork.service.EvNetworkService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Coordinates a multi-threaded rush-hour simulation using isAlive() and join() (Module 5).
 */
public class SimulationManager {
    private final EvNetworkService service;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private int simBatchCounter = 0;

    public SimulationManager(EvNetworkService service) {
        this.service = service;
    }

    public boolean isRunning() {
        return running.get();
    }

    /**
     * Launches a batch of concurrent ChargingWorker threads.
     * If waitForCompletion is true, uses isAlive() and join() directly on the calling thread (CLI mode).
     * Otherwise coordinates via a background monitor thread so the HTTP API responds immediately.
     */
    public String startRushHourSimulation(boolean waitForCompletion) {
        Vehicle[] batchVehicles = new Vehicle[] {
            service.createVehicle("SUV", "EV-EMG-" + (simBatchCounter + 1) + "1", "Aarav (Low Batt)", 10),
            service.createVehicle("SEDAN", "EV-SED-" + (simBatchCounter + 1) + "2", "Diya", 42),
            service.createVehicle("TWOWHEELER", "EV-2W-" + (simBatchCounter + 1) + "3", "Kabir", 15),
            service.createVehicle("SUV", "EV-SUV-" + (simBatchCounter + 1) + "4", "Meera", 35),
            service.createVehicle("SEDAN", "EV-EMG-" + (simBatchCounter + 1) + "5", "Rohan (Low Batt)", 8),
            service.createVehicle("TWOWHEELER", "EV-2W-" + (simBatchCounter + 1) + "6", "Ananya", 55)
        };
        return runBatch("Rush-Hour", batchVehicles, 3500L, waitForCompletion);
    }

    /**
     * Peak-Load Stress Demo: launches 10 concurrent threads demanding > 350 kW simultaneously,
     * demonstrating synchronized GridLoadBalancer, MAX_PRIORITY threads, and GridOverloadException.
     */
    public String startPeakLoadSimulation(boolean waitForCompletion) {
        int nextId = simBatchCounter + 1;
        Vehicle[] peakVehicles = new Vehicle[] {
            service.createVehicle("SUV", "PK-EMG-" + nextId + "1", "Vikram (Low Batt)", 7),
            service.createVehicle("SUV", "PK-EMG-" + nextId + "2", "Neha (Low Batt)", 12),
            service.createVehicle("SUV", "PK-SUV-" + nextId + "3", "Arjun", 28),
            service.createVehicle("SEDAN", "PK-EMG-" + nextId + "4", "Sara (Low Batt)", 14),
            service.createVehicle("SUV", "PK-SUV-" + nextId + "5", "Kiran", 31),
            service.createVehicle("SEDAN", "PK-SED-" + nextId + "6", "Dev", 45),
            service.createVehicle("SUV", "PK-SUV-" + nextId + "7", "Isha", 25),
            service.createVehicle("TWOWHEELER", "PK-2W-" + nextId + "8", "Riya", 19),
            service.createVehicle("SEDAN", "PK-SED-" + nextId + "9", "Manav", 52),
            service.createVehicle("SUV", "PK-SUV-" + nextId + "0", "Tara", 38)
        };
        return runBatch("PEAK-LOAD", peakVehicles, 4500L, waitForCompletion);
    }

    private String runBatch(String label, Vehicle[] vehicles, long baseDurationMs, boolean waitForCompletion) {
        if (!running.compareAndSet(false, true)) {
            return "Simulation already in progress.";
        }

        final int batchId = ++simBatchCounter;
        final List<ChargingWorker> workers = new ArrayList<>();

        for (int i = 0; i < vehicles.length; i++) {
            Vehicle v = vehicles[i];
            String workerName = label + "-" + batchId + "-T" + (i + 1)
                + (v.isLowBatteryPriority() ? "[MAX_PRIO]" : "[NORM]");
            ChargingWorker worker = new ChargingWorker(
                workerName,
                service,
                v,
                i % EvNetworkService.STATION_COUNT,
                baseDurationMs + (i * 350L)
            );
            workers.add(worker);
        }

        service.log(
            "SIM",
            "Starting " + label + " Batch #" + batchId + " with " + workers.size() + " concurrent threads..."
        );
        for (ChargingWorker w : workers) {
            w.start();
        }

        Runnable monitorTask = () -> {
            try {
                for (ChargingWorker w : workers) {
                    if (w.isAlive()) { // Module 5: isAlive()
                        w.join();    // Module 5: join()
                    }
                }
                int successCount = 0;
                for (ChargingWorker w : workers) {
                    if (w.isSucceeded()) {
                        successCount++;
                    }
                }
                service.log(
                    "SIM",
                    label + " Batch #" + batchId + " completed: " + successCount + "/" + workers.size() + " succeeded."
                );
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                service.log("SIM-ERR", "Simulation monitor interrupted.");
            } finally {
                running.set(false);
            }
        };

        if (waitForCompletion) {
            monitorTask.run();
        } else {
            Thread monitorThread = new Thread(monitorTask, "SimMonitor-" + batchId);
            monitorThread.start();
        }

        return "Started " + label + " Batch #" + batchId + " (" + workers.size() + " threads).";
    }
}

