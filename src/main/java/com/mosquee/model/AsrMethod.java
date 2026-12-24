package com.mosquee.model;

/**
 * Methode de calcul de la priere d'Asr selon le ratio de longueur de l'ombre.
 */
public enum AsrMethod {
    STANDARD("Standard / Maliki / Shafi'i / Hanbali (ombre x1)", 1.0),
    HANAFI("Hanafite (ombre x2)", 2.0);

    private final String displayName;
    private final double shadowFactor;

    AsrMethod(String displayName, double shadowFactor) {
        this.displayName = displayName;
        this.shadowFactor = shadowFactor;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getShadowFactor() {
        return shadowFactor;
    }
}
