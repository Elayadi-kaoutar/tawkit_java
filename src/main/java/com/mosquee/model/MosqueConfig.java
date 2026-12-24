package com.mosquee.model;

import java.time.ZoneId;
import java.util.Map;

/**
 * Regroupe tous les parametres metier et visuels de la mosquee lus depuis la table setting.
 */
public record MosqueConfig(
        String mosqueName,
        String city,
        double latitude,
        double longitude,
        ZoneId zoneId,
        CalculationMethod calculationMethod,
        double customFajrAngle,
        double customIshaAngle,
        AsrMethod asrMethod,
        Map<PrayerName, Integer> offsets,
        int hijriAdjustmentDays,
        int preAdhanMinutes,
        int adhanDurationSeconds,
        int prayerDimMinutes,
        String adhanFile,
        int audioVolume,
        boolean preAdhanBeep,
        boolean iqamaBeep,
        int iqamaVolume,
        ScreenOrientation orientation,
        ThemeType theme,
        String backgroundImage,
        int contentRotationSeconds,
        int schemaVersion
) {
}
