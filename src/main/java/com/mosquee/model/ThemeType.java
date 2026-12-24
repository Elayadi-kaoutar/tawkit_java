package com.mosquee.model;

/**
 * Themes visuels disponibles pour l'ecran d'affichage.
 */
public enum ThemeType {
    DARK_EMERALD("Emeraude nuit"),
    ROYAL_BLUE("Bleu royal"),
    WARM_SAND("Sable dore"),
    CLASSIC_DARK("Noir classique");

    private final String displayName;

    ThemeType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
