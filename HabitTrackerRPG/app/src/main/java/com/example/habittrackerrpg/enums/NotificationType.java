package com.example.habittrackerrpg.enums;

public enum NotificationType {
    FRIEND_REQUEST("Zahtjev za prijateljstvo"),
    FRIEND_REQUEST_ACCEPTED("Prihvaćen zahtjev za prijateljstvo"),
    ALLIANCE_INVITE("Poziv u savez"),
    ALLIANCE_INVITE_ACCEPTED("Prihvaćen poziv u savez"),

    MESSAGE("MESSAGE");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

}