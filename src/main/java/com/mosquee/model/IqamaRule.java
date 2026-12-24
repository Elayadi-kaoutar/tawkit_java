package com.mosquee.model;

import java.time.LocalTime;

/**
 * Regle d'iqama persistee dans la table iqama_rule.
 */
public record IqamaRule(
        PrayerName prayerName,
        IqamaMode mode,
        int offsetMinutes,
        LocalTime fixedTime,
        String updatedAt
) {
}
