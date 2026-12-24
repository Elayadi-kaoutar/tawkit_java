package com.mosquee.model;

/**
 * Ville avec noms multilingues (AR/FR/EN/Tifinagh), coordonnees GPS, altitude et fuseau IANA (table cities).
 */
public record City(
        long id,
        String countryCode,
        String nameAr,
        String nameFr,
        String nameEn,
        String nameTifinagh,
        double latitude,
        double longitude,
        double altitude,
        String timezone,
        long population
) {
    public String localizedName(String langCode) {
        if ("ar".equalsIgnoreCase(langCode) && nameAr != null && !nameAr.isBlank()) {
            return nameAr;
        }
        if ("fr".equalsIgnoreCase(langCode) && nameFr != null && !nameFr.isBlank()) {
            return nameFr;
        }
        return (nameEn != null && !nameEn.isBlank()) ? nameEn : nameFr;
    }

    @Override
    public String toString() {
        return nameFr + " — " + nameAr + " (" + countryCode + ")";
    }
}
