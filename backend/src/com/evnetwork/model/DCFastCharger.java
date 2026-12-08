package com.evnetwork.model;

/**
 * DC Fast Charger (CCS2) - intermediate class for multilevel charger hierarchy.
 */
public class DCFastCharger extends Charger {
    public DCFastCharger(String chargerId) {
        super(chargerId, 60.0, 0.32, "CCS2");
    }

    protected DCFastCharger(String chargerId, double maxPowerKw, double ratePerKwh) {
        super(chargerId, maxPowerKw, ratePerKwh, "CCS2");
    }

    @Override
    public String getChargerType() {
        return "DC Fast (60kW)";
    }
}

