package com.evnetwork.model;

/**
 * Standard Level-2 AC Charger (TYPE2).
 */
public class ACCharger extends Charger {
    public ACCharger(String chargerId) {
        super(chargerId, 22.0, 0.18, "TYPE2");
    }

    @Override
    public String getChargerType() {
        return "AC Level-2 (22kW)";
    }
}

