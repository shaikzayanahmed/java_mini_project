package com.evnetwork.server;

import com.evnetwork.concurrency.SimulationManager;
import com.evnetwork.interfaces.Billable;
import com.evnetwork.model.ChargingBay;
import com.evnetwork.model.ChargingSession;
import com.evnetwork.model.Vehicle;
import com.evnetwork.service.EvNetworkService;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Zero-dependency JSON & form-body helper for the Java HTTP backend.
 */
public final class JsonHelper {
    private JsonHelper() {}

    public static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
    }

    public static Map<String, String> parseFormBody(String body) {
        Map<String, String> params = new HashMap<>();
        if (body == null || body.isBlank()) {
            return params;
        }
        String[] pairs = body.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(key, val);
            }
        }
        return params;
    }

    public static String buildStatusJson(EvNetworkService service, SimulationManager simManager) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"currentLoadKw\":").append(String.format("%.1f", service.getLoadBalancer().getCurrentLoadKw())).append(",");
        sb.append("\"maxGridCapacityKw\":").append(String.format("%.1f", service.getLoadBalancer().getMaxGridCapacityKw())).append(",");
        sb.append("\"availableKw\":").append(String.format("%.1f", service.getLoadBalancer().getAvailableKw())).append(",");
        sb.append("\"totalRevenue\":").append(String.format("%.2f", service.getTotalRevenue())).append(",");
        sb.append("\"totalVehiclesCreated\":").append(Vehicle.getTotalVehiclesCreated()).append(",");
        sb.append("\"offPeakMode\":").append(service.isOffPeakMode()).append(",");
        sb.append("\"simulationRunning\":").append(simManager.isRunning()).append(",");

        // Stations & Bays (2D array)
        sb.append("\"stations\":[");
        ChargingBay[][] grid = service.getStationBays();
        String[] names = service.getStationNames();
        for (int s = 0; s < grid.length; s++) {
            if (s > 0) sb.append(",");
            sb.append("{");
            sb.append("\"index\":").append(s).append(",");
            sb.append("\"name\":\"").append(escape(names[s])).append("\",");
            sb.append("\"bays\":[");
            for (int b = 0; b < grid[s].length; b++) {
                if (b > 0) sb.append(",");
                ChargingBay bay = grid[s][b];
                sb.append("{");
                sb.append("\"bayId\":\"").append(escape(bay.getBayId())).append("\",");
                sb.append("\"chargerType\":\"").append(escape(bay.getCharger().getChargerType())).append("\",");
                sb.append("\"connector\":\"").append(escape(bay.getCharger().getSupportedConnector())).append("\",");
                sb.append("\"maxPowerKw\":").append(bay.getCharger().getMaxPowerKw()).append(",");
                sb.append("\"ratePerKwh\":").append(bay.getCharger().getRatePerKwh()).append(",");
                sb.append("\"occupied\":").append(bay.isOccupied()).append(",");
                if (bay.isOccupied() && bay.getActiveSession() != null) {
                    ChargingSession ses = bay.getActiveSession();
                    Vehicle v = ses.getVehicle();
                    sb.append("\"session\":{");
                    sb.append("\"sessionId\":\"").append(escape(ses.getSessionId())).append("\",");
                    sb.append("\"vehicleId\":\"").append(escape(v.getVehicleId())).append("\",");
                    sb.append("\"ownerName\":\"").append(escape(v.getOwnerName())).append("\",");
                    sb.append("\"category\":\"").append(escape(v.getVehicleCategory())).append("\",");
                    sb.append("\"batteryPercent\":").append(v.getBatteryPercent()).append(",");
                    sb.append("\"allocatedKw\":").append(String.format("%.1f", ses.getAllocatedKw())).append(",");
                    sb.append("\"priority\":").append(v.isLowBatteryPriority());
                    sb.append("}");
                } else {
                    sb.append("\"session\":null");
                }
                sb.append("}");
            }
            sb.append("]}");
        }
        sb.append("],");

        // Recent Receipts
        sb.append("\"receipts\":[");
        List<ChargingSession> receipts = service.getCompletedSessions();
        for (int i = 0; i < receipts.size(); i++) {
            if (i > 0) sb.append(",");
            ChargingSession r = receipts.get(i);
            sb.append("{");
            sb.append("\"sessionId\":\"").append(escape(r.getSessionId())).append("\",");
            sb.append("\"bayId\":\"").append(escape(r.getBay().getBayId())).append("\",");
            sb.append("\"vehicleId\":\"").append(escape(r.getVehicle().getVehicleId())).append("\",");
            sb.append("\"category\":\"").append(escape(r.getVehicle().getVehicleCategory())).append("\",");
            sb.append("\"kwhDelivered\":").append(String.format("%.2f", r.getKwhDelivered())).append(",");
            sb.append("\"finalCost\":\"").append(escape(Billable.formatCurrency(r.getFinalCost()))).append("\",");
            sb.append("\"loyaltyPoints\":").append(r.getLoyaltyPoints()).append(",");
            sb.append("\"offPeak\":").append(r.isOffPeak());
            sb.append("}");
        }
        sb.append("],");

        // Logs
        sb.append("\"logs\":[");
        List<String> logs = service.getRecentLogs();
        for (int i = 0; i < logs.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(escape(logs.get(i))).append("\"");
        }
        sb.append("]");

        sb.append("}");
        return sb.toString();
    }

    public static String buildMessageJson(boolean ok, String message, String errorCode) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"ok\":").append(ok).append(",");
        sb.append("\"message\":\"").append(escape(message)).append("\"");
        if (errorCode != null) {
            sb.append(",\"errorCode\":\"").append(escape(errorCode)).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }
}

