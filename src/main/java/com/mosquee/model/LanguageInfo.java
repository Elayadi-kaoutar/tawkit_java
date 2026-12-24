package com.mosquee.model;

/**
 * Represente une langue supportee par l'application (table languages).
 */
public record LanguageInfo(
        String code,
        String nativeName,
        boolean rtl,
        String preferredFont,
        NumeralStyle defaultNumerals,
        boolean enabled
) {
    @Override
    public String toString() {
        return nativeName + " (" + code.toUpperCase() + ")";
    }
}
