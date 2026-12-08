package com.evnetwork.server;

import com.evnetwork.concurrency.SimulationManager;
import com.evnetwork.exception.EvNetworkException;
import com.evnetwork.interfaces.Billable;
import com.evnetwork.model.ChargingSession;
import com.evnetwork.model.Vehicle;
import com.evnetwork.service.EvNetworkService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Pure Java HTTP Server exposing REST endpoints and serving the Web UI.
 */
public class EvHttpServer {
    private final int port;
    private final EvNetworkService service;
    private final SimulationManager simManager;
    private final Path webRoot;
    private HttpServer server;

    public EvHttpServer(int port, EvNetworkService service, SimulationManager simManager, Path webRoot) {
        this.port = port;
        this.service = service;
        this.simManager = simManager;
        this.webRoot = webRoot;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        server.createContext("/api/status", this::handleStatus);
        server.createContext("/api/charge", this::handleCharge);
        server.createContext("/api/stop", this::handleStop);
        server.createContext("/api/simulate", this::handleSimulate);
        server.createContext("/api/simulate-peak", this::handleSimulatePeak);
        server.createContext("/api/offpeak", this::handleOffPeak);
        server.createContext("/", this::handleStatic);

        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handleStatus(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.buildMessageJson(false, "Method not allowed", "METHOD_NOT_ALLOWED"));
            return;
        }
        sendJson(ex, 200, JsonHelper.buildStatusJson(service, simManager));
    }

    private void handleCharge(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.buildMessageJson(false, "Method not allowed", "METHOD_NOT_ALLOWED"));
            return;
        }
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> params = JsonHelper.parseFormBody(body);

            String type = params.getOrDefault("type", "SEDAN");
            String vehicleId = params.getOrDefault("vehicleId", "EV-" + (100 + Vehicle.getTotalVehiclesCreated()));
            if (vehicleId.isBlank()) {
                vehicleId = "EV-" + (100 + Vehicle.getTotalVehiclesCreated());
            }
            String owner = params.getOrDefault("owner", "Driver");
            if (owner.isBlank()) {
                owner = "Driver";
            }
            int battery = Integer.parseInt(params.getOrDefault("battery", "35"));
            int station = Integer.parseInt(params.getOrDefault("station", "-1"));
            String bayId = params.getOrDefault("bayId", "");

            Vehicle vehicle = service.createVehicle(type, vehicleId.trim(), owner.trim(), battery);
            ChargingSession session = bayId.isBlank()
                ? service.startCharging(vehicle, station)
                : service.startChargingAtBay(vehicle, bayId.trim());

            String msg = String.format(
                "Started %s on %s at %.1f kW",
                session.getSessionId(),
                session.getBay().getBayId(),
                session.getAllocatedKw()
            );
            sendJson(ex, 200, JsonHelper.buildMessageJson(true, msg, null));
        } catch (EvNetworkException evEx) {
            sendJson(ex, 400, JsonHelper.buildMessageJson(false, evEx.getMessage(), evEx.getErrorCode()));
        } catch (IllegalArgumentException argEx) {
            sendJson(ex, 400, JsonHelper.buildMessageJson(false, "Invalid input: " + argEx.getMessage(), "BAD_INPUT"));
        }
    }

    private void handleStop(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.buildMessageJson(false, "Method not allowed", "METHOD_NOT_ALLOWED"));
            return;
        }
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> params = JsonHelper.parseFormBody(body);
            String bayId = params.getOrDefault("bayId", "");

            ChargingSession receipt = service.stopCharging(bayId);
            String msg = String.format(
                "Session %s completed: %.2f kWh | %s | +%d pts",
                receipt.getSessionId(),
                receipt.getKwhDelivered(),
                Billable.formatCurrency(receipt.getFinalCost()),
                receipt.getLoyaltyPoints()
            );
            sendJson(ex, 200, JsonHelper.buildMessageJson(true, msg, null));
        } catch (EvNetworkException evEx) {
            sendJson(ex, 400, JsonHelper.buildMessageJson(false, evEx.getMessage(), evEx.getErrorCode()));
        }
    }

    private void handleSimulate(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.buildMessageJson(false, "Method not allowed", "METHOD_NOT_ALLOWED"));
            return;
        }
        String msg = simManager.startRushHourSimulation(false);
        sendJson(ex, 200, JsonHelper.buildMessageJson(true, msg, null));
    }

    private void handleSimulatePeak(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.buildMessageJson(false, "Method not allowed", "METHOD_NOT_ALLOWED"));
            return;
        }
        String msg = simManager.startPeakLoadSimulation(false);
        sendJson(ex, 200, JsonHelper.buildMessageJson(true, msg, null));
    }

    private void handleOffPeak(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.buildMessageJson(false, "Method not allowed", "METHOD_NOT_ALLOWED"));
            return;
        }
        boolean next = !service.isOffPeakMode();
        service.setOffPeakMode(next);
        sendJson(ex, 200, JsonHelper.buildMessageJson(true, "Off-peak mode: " + (next ? "ON" : "OFF"), null));
    }

    private void handleStatic(HttpExchange ex) throws IOException {
        String reqPath = ex.getRequestURI().getPath();
        if ("/".equals(reqPath)) {
            reqPath = "/index.html";
        }
        Path resolved = webRoot.resolve(reqPath.substring(1)).normalize();
        if (!resolved.startsWith(webRoot) || !Files.exists(resolved) || Files.isDirectory(resolved)) {
            byte[] notFound = "404 Not Found".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, notFound.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(notFound);
            }
            return;
        }

        String contentType = "text/plain; charset=utf-8";
        if (reqPath.endsWith(".html")) contentType = "text/html; charset=utf-8";
        else if (reqPath.endsWith(".css")) contentType = "text/css; charset=utf-8";
        else if (reqPath.endsWith(".js")) contentType = "application/javascript; charset=utf-8";

        byte[] bytes = Files.readAllBytes(resolved);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}

