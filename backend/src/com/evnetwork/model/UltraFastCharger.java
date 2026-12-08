package com.evnetwork.model;

/**
 * Ultra-Fast DC Charger extending DCFastCharger (Multilevel inheritance: Charger -> DCFastCharger -> UltraFastCharger).
 */
public class UltraFastCharger extends DCFastCharger {
    private final boolean liquidCooledCable;

    public UltraFastCharger(String chargerId) {
        super(chargerId, 150.0, 0.45);
        this.liquidCooledCable = true;
    }

    public boolean hasLiquidCooledCable() {
        return liquidCooledCable;
    }

    @Override
    public String getChargerType() {
        return "Ultra-Fast DC (150kW)";
    }
}

