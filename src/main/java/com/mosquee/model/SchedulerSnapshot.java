package com.mosquee.model;

import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Map;

/**
 * Photographie complete de l'etat temporel de la mosquee calculee a partir de l'instant courant.
 */
public record SchedulerSnapshot(
        PrayerState state,
        ZonedDateTime currentTime,
        PrayerTimes todayPrayers,
        LocalTime tomorrowFajr,
        Map<PrayerName, LocalTime> iqamaTimes,
        PrayerName activePrayer,
        PrayerName nextPrayer,
        long secondsToNextAdhan,
        long secondsToIqama,
        long secondsRemainingInState,
        boolean friday,
        boolean postPrayerWindow
) {
}
