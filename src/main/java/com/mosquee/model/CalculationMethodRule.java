package com.mosquee.model;

/**
 * Parametres d'une methode de calcul stockee dans la table SQLite calculation_method.
 */
public record CalculationMethodRule(
        String code,
        String displayName,
        double fajrAngle,
        double ishaAngle,
        Integer ishaFixedMinutes,
        double maghribAngle,
        int dhuhrOffsetMin,
        int maghribOffsetMin,
        AsrMethod defaultAsrMethod,
        HighLatitudeRule highLatitudeRule
) {
    @Override
    public String toString() {
        return displayName;
    }
}
