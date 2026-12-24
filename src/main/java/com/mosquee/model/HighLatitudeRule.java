package com.mosquee.model;

/**
 * Regles de repli pour le calcul de Fajr et d'Isha aux hautes latitudes (> 48° en ete).
 */
public enum HighLatitudeRule {
    NONE,
    MIDNIGHT,
    ONE_SEVENTH,
    ANGLE_BASED
}
