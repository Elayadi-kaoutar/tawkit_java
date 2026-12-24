package com.mosquee.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Horaire fixe journalier importe depuis un calendrier officiel local (table fixed_prayer_schedule).
 */
public record FixedScheduleEntry(
        LocalDate scheduleDate,
        LocalTime fajr,
        LocalTime chourouq,
        LocalTime dhuhr,
        LocalTime asr,
        LocalTime maghrib,
        LocalTime isha,
        String sourceLabel
) {
}
