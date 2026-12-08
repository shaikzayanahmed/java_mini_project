package com.evnetwork.cli;

import com.evnetwork.concurrency.SimulationManager;
import com.evnetwork.exception.EvNetworkException;
import com.evnetwork.interfaces.Billable;
import com.evnetwork.model.ChargingBay;
import com.evnetwork.model.ChargingSession;
import com.evnetwork.model.Vehicle;
import com.evnetwork.service.EvNetworkService;

import java.util.List;
import java.util.Scanner;

/**
 * Interactive console menu for operating and modifying the EV Charging Network (Modules 1-5).
 */
public class InteractiveCli {
    private final EvNetworkService service;
    private final SimulationManager simManager;
    private final Scanner scanner;

    public InteractiveCli(EvNetworkService service, SimulationManager simManager) {
        this.service = service;
        this.simManager = simManager;
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        System.out.println("====================================================");
        System.out.println("  EV Charging Network - Interactive CLI             ");
        System.out.println("  Main Thread: " + Thread.currentThread().getName());
        System.out.println("====================================================");

        boolean running = true;
        while (running) { // Module 1: while loop
            printMenu();
            System.out.print("Choose an option: ");
            String choice = scanner.nextLine().trim();

            switch (choice) { // Module 1: switch statement
                case "1":
                    printNetworkStatus();
                    break;
                case "2":
                    handlePlugIn();
                    break;
                case "3":
                    handleUnplug();
                    break;
                case "4":
                    toggleOffPeak();
                    break;
                case "5":
                    runSimulation();
                    break;
                case "6":
                    printReceiptsAndLogs();
                    break;
                case "0":
                    running = false;
                    System.out.println("Exiting EV Charging Network CLI. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid option. Please enter 0-6.");
            }
        }
    }

    private void printMenu() {
        System.out.println("\n----------------------------------------------------");
        System.out.printf(
            "Grid Load: %.1f / %.1f kW | Off-Peak: %s | Revenue: %s%n",
            service.getLoadBalancer().getCurrentLoadKw(),
            service.getLoadBalancer().getMaxGridCapacityKw(),
            service.isOffPeakMode() ? "ON (15% off)" : "OFF",
            Billable.formatCurrency(service.getTotalRevenue())
        );
        System.out.println("----------------------------------------------------");
        System.out.println("1. View Stations & Bays (2D Grid)");
        System.out.println("2. Plug In Vehicle (Start Charging)");
        System.out.println("3. Unplug & Bill Vehicle (Stop Charging)");
        System.out.println("4. Toggle Off-Peak Discount Mode");
        System.out.println("5. Run Concurrent Rush-Hour Simulation (6 Threads)");
        System.out.println("6. View Recent Receipts & Activity Logs");
        System.out.println("0. Exit");
    }

    private void printNetworkStatus() {
        ChargingBay[][] grid = service.getStationBays();
        String[] names = service.getStationNames();
        System.out.println("\n=== Station & Bay Grid ===");
        for (int s = 0; s < grid.length; s++) {
            System.out.println("\n[" + s + "] " + names[s]);
            for (ChargingBay bay : grid[s]) {
                if (bay.isOccupied() && bay.getActiveSession() != null) {
                    ChargingSession ses = bay.getActiveSession();
                    Vehicle v = ses.getVehicle();
                    System.out.printf(
                        "  %-6s | %-20s | OCCUPIED by %-10s (%s, %d%%) @ %.1f kW%n",
                        bay.getBayId(),
                        bay.getCharger().getChargerType(),
                        v.getVehicleId(),
                        v.getVehicleCategory(),
                        v.getBatteryPercent(),
                        ses.getAllocatedKw()
                    );
                } else {
                    System.out.printf(
                        "  %-6s | %-20s | FREE (%s, $%.2f/kWh)%n",
                        bay.getBayId(),
                        bay.getCharger().getChargerType(),
                        bay.getCharger().getSupportedConnector(),
                        bay.getCharger().getRatePerKwh()
                    );
                }
            }
        }
    }

    private void handlePlugIn() {
        try {
            System.out.print("Vehicle Type (SEDAN / SUV / TWOWHEELER): ");
            String type = scanner.nextLine().trim();
            if (type.isEmpty()) type = "SEDAN";

            System.out.print("Vehicle ID (e.g. KA-09-EV-101): ");
            String vehicleId = scanner.nextLine().trim();
            if (vehicleId.isEmpty()) vehicleId = "EV-" + (100 + Vehicle.getTotalVehiclesCreated());

            System.out.print("Owner Name: ");
            String owner = scanner.nextLine().trim();
            if (owner.isEmpty()) owner = "Driver";

            System.out.print("Battery SoC % (0-99, <=20 gets MAX_PRIORITY): ");
            int battery = Integer.parseInt(scanner.nextLine().trim());

            System.out.print("Assign by [1] Auto/Station or [2] Specific Bay ID? (1/2): ");
            String mode = scanner.nextLine().trim();

            Vehicle vehicle = service.createVehicle(type, vehicleId, owner, battery);
            ChargingSession session;

            if ("2".equals(mode)) {
                System.out.print("Enter Bay ID (e.g. S1-B1): ");
                String bayId = scanner.nextLine().trim();
                session = service.startChargingAtBay(vehicle, bayId);
            } else {
                System.out.print("Preferred Station (-1 for Auto, 0=Downtown, 1=Highway, 2=Tech Park): ");
                int station = Integer.parseInt(scanner.nextLine().trim());
                session = service.startCharging(vehicle, station);
            }

            System.out.printf(
                "SUCCESS: Session %s started at %s (%.1f kW).%n",
                session.getSessionId(),
                session.getBay().getBayId(),
                session.getAllocatedKw()
            );
        } catch (EvNetworkException ex) {
            System.out.println("ERROR [" + ex.getErrorCode() + "]: " + ex.getMessage());
        } catch (NumberFormatException ex) {
            System.out.println("Invalid number entered. Returning to menu.");
        } catch (IllegalArgumentException ex) {
            System.out.println("Invalid input: " + ex.getMessage());
        }
    }

    private void handleUnplug() {
        System.out.print("Enter Bay ID to unplug (e.g. S1-B1): ");
        String bayId = scanner.nextLine().trim();
        try {
            ChargingSession receipt = service.stopCharging(bayId);
            System.out.println("\n=== Charging Receipt ===");
            System.out.println("Session   : " + receipt.getSessionId());
            System.out.println("Vehicle   : " + receipt.getVehicle().getVehicleId() + " (" + receipt.getVehicle().getVehicleCategory() + ")");
            System.out.printf("Delivered : %.2f kWh%n", receipt.getKwhDelivered());
            System.out.println("New SoC   : " + receipt.getVehicle().getBatteryPercent() + "%");
            System.out.println("Total Paid: " + Billable.formatCurrency(receipt.getFinalCost()));
            System.out.println("Loyalty   : +" + receipt.getLoyaltyPoints() + " pts");
        } catch (EvNetworkException ex) {
            System.out.println("ERROR [" + ex.getErrorCode() + "]: " + ex.getMessage());
        }
    }

    private void toggleOffPeak() {
        boolean next = !service.isOffPeakMode();
        service.setOffPeakMode(next);
        System.out.println("Off-Peak Discount is now: " + (next ? "ON (15% off)" : "OFF"));
    }

    private void runSimulation() {
        System.out.println("Launching 6 concurrent ChargingWorker threads (watching isAlive() & join())...");
        String result = simManager.startRushHourSimulation(true);
        System.out.println(result);
        System.out.println("Updated Total Revenue: " + Billable.formatCurrency(service.getTotalRevenue()));
    }

    private void printReceiptsAndLogs() {
        System.out.println("\n=== Recent Receipts ===");
        List<ChargingSession> receipts = service.getCompletedSessions();
        if (receipts.isEmpty()) {
            System.out.println("  No completed sessions yet.");
        } else {
            for (int i = 0; i < Math.min(10, receipts.size()); i++) {
                ChargingSession r = receipts.get(i);
                System.out.printf(
                    "  %s | %s | %s | %.2f kWh | %s | +%d pts%n",
                    r.getSessionId(),
                    r.getBay().getBayId(),
                    r.getVehicle().getVehicleId(),
                    r.getKwhDelivered(),
                    Billable.formatCurrency(r.getFinalCost()),
                    r.getLoyaltyPoints()
                );
            }
        }

        System.out.println("\n=== Recent Activity & Exception Logs ===");
        List<String> logs = service.getRecentLogs();
        for (int i = 0; i < Math.min(12, logs.size()); i++) {
            System.out.println("  " + logs.get(i));
        }
    }
}

