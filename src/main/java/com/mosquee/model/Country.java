package com.mosquee.model;

/**
 * Pays avec sa methode de calcul et son fuseau horaire par defaut (table countries).
 */
public record Country(
        String code,
        String nameAr,
        String nameFr,
        String nameEn,
        String defaultMethodCode,
        String defaultTimezone
) {
    public String localizedName(String langCode) {
        if ("ar".equalsIgnoreCase(langCode) && nameAr != null && !nameAr.isBlank()) {
            return nameAr;
        }
        if ("fr".equalsIgnoreCase(langCode) && nameFr != null && !nameFr.isBlank()) {
            return nameFr;
        }
        return (nameEn != null && !nameEn.isBlank()) ? nameEn : code;
    }

    @Override
    public String toString() {
        return nameFr + " (" + code + ")";
    }
}
