package com.mosquee.model;

/**
 * Categories de contenus affiches dans le bandeau inferieur.
 */
public enum ContentCategory {
    VERSET("Verset du Coran"),
    INVOCATION("Invocation"),
    ADHKAR_APRES_PRIERE("Adhkar apres la priere"),
    HADITH("Hadith"),
    RAPPEL_VENDREDI("Rappel du vendredi"),
    RAPPEL_JOURS_BLANCS("Rappel des jours blancs");

    private final String displayName;

    ContentCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
