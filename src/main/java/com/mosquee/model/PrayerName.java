package com.mosquee.model;

/**
 * Represente les 6 horaires quotidiens et l'horaire special du vendredi (Jumu'ah).
 */
public enum PrayerName {
    FAJR("Fajr", "الفجر", true),
    CHOUROUQ("Chourouq", "الشروق", false),
    DHUHR("Dhuhr", "الظهر", true),
    ASR("Asr", "العصر", true),
    MAGHRIB("Maghrib", "المغرب", true),
    ISHA("Isha", "العشاء", true),
    JUMUAH("Jumu'ah", "الجمعة", true);

    private final String labelFr;
    private final String labelAr;
    private final boolean hasIqama;

    PrayerName(String labelFr, String labelAr, boolean hasIqama) {
        this.labelFr = labelFr;
        this.labelAr = labelAr;
        this.hasIqama = hasIqama;
    }

    public String getLabelFr() {
        return labelFr;
    }

    public String getLabelAr() {
        return labelAr;
    }

    public boolean hasIqama() {
        return hasIqama;
    }
}
