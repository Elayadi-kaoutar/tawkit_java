package com.mosquee.model;

/**
 * Orientation de la mise en page sur l'ecran d'affichage.
 */
public enum ScreenOrientation {
    HORIZONTAL("Horizontal (paysage)"),
    VERTICAL("Vertical (portrait)");

    private final String displayName;

    ScreenOrientation(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
