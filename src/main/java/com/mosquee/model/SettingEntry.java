package com.mosquee.model;

/**
 * Represente une ligne brute de la table setting (cle / valeur).
 */
public record SettingEntry(
        String key,
        String value,
        String description,
        String updatedAt
) {
}
