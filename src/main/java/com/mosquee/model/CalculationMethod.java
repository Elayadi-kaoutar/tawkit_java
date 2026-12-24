package com.mosquee.model;

/**
 * Methodes officielles de calcul astronomique des angles de Fajr et d'Isha.
 */
public enum CalculationMethod {
    MOROCCO("Maroc - Habous (19° / 17°, +5 min)", 19.0, 17.0, false),
    MWL("Muslim World League (18° / 17°)", 18.0, 17.0, false),
    ISNA("ISNA North America (15° / 15°)", 15.0, 15.0, false),
    EGYPT("Egyptian General Authority (19.5° / 17.5°)", 19.5, 17.5, false),
    UMM_AL_QURA("Umm al-Qura Makkah (18.5° / +90 min)", 18.5, 0.0, true),
    KARACHI("University of Karachi (18° / 18°)", 18.0, 18.0, false),
    TEHRAN("Tehran (17.7° / 14°)", 17.7, 14.0, false),
    JAFARI("Jafari (16° / 14°)", 16.0, 14.0, false),
    DIYANET("Diyanet Turkey (18° / 17°)", 18.0, 17.0, false),
    JAKIM("JAKIM Malaysia (20° / 18°)", 20.0, 18.0, false),
    KEMENAG("Kemenag Indonesia (20° / 18°)", 20.0, 18.0, false),
    UOIF("UOIF France (12° / 12°)", 12.0, 12.0, false),
    SINGAPORE("MUIS Singapore (20° / 18°)", 20.0, 18.0, false),
    MIDDLE_EAST("Middle East (18.5° / 17.5°)", 18.5, 17.5, false),
    CUSTOM("Custom (angles libres)", 19.0, 17.0, false);

    private final String displayName;
    private final double defaultFajrAngle;
    private final double defaultIshaAngle;
    private final boolean ishaFixedAfterMaghrib;

    CalculationMethod(String displayName, double defaultFajrAngle, double defaultIshaAngle, boolean ishaFixedAfterMaghrib) {
        this.displayName = displayName;
        this.defaultFajrAngle = defaultFajrAngle;
        this.defaultIshaAngle = defaultIshaAngle;
        this.ishaFixedAfterMaghrib = ishaFixedAfterMaghrib;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getDefaultFajrAngle() {
        return defaultFajrAngle;
    }

    public double getDefaultIshaAngle() {
        return defaultIshaAngle;
    }

    public boolean isIshaFixedAfterMaghrib() {
        return ishaFixedAfterMaghrib;
    }
}
