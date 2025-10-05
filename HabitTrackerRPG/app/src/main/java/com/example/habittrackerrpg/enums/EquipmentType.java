package com.example.habittrackerrpg.enums;

public enum EquipmentType {
    POTION("NAPITAK"),
    CLOTHING("ODJEĆA"),
    WEAPON("ORUŽJE");

    private final String displayName;

    EquipmentType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
