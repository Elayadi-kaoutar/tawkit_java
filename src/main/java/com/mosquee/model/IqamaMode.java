package com.mosquee.model;

/**
 * Mode de determination de l'heure d'iqama : delai apres l'adhan ou heure fixe.
 */
public enum IqamaMode {
    OFFSET("Delai en minutes apres l'adhan"),
    FIXED("Heure fixe (HH:mm)");

    private final String displayName;

    IqamaMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
