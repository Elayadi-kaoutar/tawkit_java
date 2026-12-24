package com.mosquee.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Contient les 6 horaires d'adhan calcules pour une journee donnee.
 */
public record PrayerTimes(
        LocalDate date,
        LocalTime fajr,
        LocalTime chourouq,
        LocalTime dhuhr,
        LocalTime asr,
        LocalTime maghrib,
        LocalTime isha
) {
    /**
     * Retourne l'heure associee a un nom de priere quotidien (JUMUAH renvoie l'heure de DHUHR).
     */
    public LocalTime getTime(PrayerName prayer) {
        return switch (prayer) {
            case FAJR -> fajr;
            case CHOUROUQ -> chourouq;
            case DHUHR, JUMUAH -> dhuhr;
            case ASR -> asr;
            case MAGHRIB -> maghrib;
            case ISHA -> isha;
        };
    }
}
