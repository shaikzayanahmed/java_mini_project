package com.evnetwork;

import com.evnetwork.cli.InteractiveCli;
import com.evnetwork.concurrency.SimulationManager;
import com.evnetwork.server.EvHttpServer;
import com.evnetwork.service.EvNetworkService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Application entry point.
 * Run without args for the Java HTTP Backend + Web UI on http://localhost:8080
 * Run with --cli for the interactive console menu.
 */
public class Main {
    public static void main(String[] args) throws Exception {
        // 350 kW shared grid cap so Rush-Hour simulations can trigger & handle GridOverloadException
        EvNetworkService service = new EvNetworkService(350.0);
        SimulationManager simManager = new SimulationManager(service);

        if (args.length > 0 && "--cli".equalsIgnoreCase(args[0])) {
            new InteractiveCli(service, simManager).start();
            return;
        }

        int port = 8080;
        Path webRoot = Files.exists(Paths.get("web"))
            ? Paths.get("web").toAbsolutePath()
            : Paths.get("../web").toAbsolutePath().normalize();
        EvHttpServer server = new EvHttpServer(port, service, simManager, webRoot);
        server.start();

        System.out.println("====================================================");
        System.out.println(" EV Charging Network & Load Balancer (Java Backend) ");
        System.out.println(" Dashboard URL : http://localhost:" + port);
        System.out.println(" Grid Capacity : 350.0 kW | Stations: 3 x 4 Bays    ");
        System.out.println("====================================================");
    }
}

