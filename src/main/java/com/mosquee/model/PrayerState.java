package com.mosquee.model;

/**
 * Etats possibles de l'ecran de mosquee pilotes par le PrayerScheduler.
 */
public enum PrayerState {
    ATTENTE("Prochaine priere"),
    AVANT_ADHAN("Adhan imminent"),
    ADHAN("Adhan en cours"),
    COMPTE_A_REBOURS_IQAMA("Iqama dans"),
    PRIERE_EN_COURS("Priere en cours");

    private final String labelFr;

    PrayerState(String labelFr) {
        this.labelFr = labelFr;
    }

    public String getLabelFr() {
        return labelFr;
    }
}
