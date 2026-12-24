package com.mosquee.util;

import com.mosquee.service.I18nService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Fonctions utilitaires de formatage des heures, durees et dates.
 */
public final class TimeFormatUtil {

    private static final DateTimeFormatter TIME_HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TIME_HMS = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter TIME_12_HM = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_12_HMS = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_FR =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    private TimeFormatUtil() {
    }

    public static String formatTimeHm(LocalTime time) {
        return time == null ? "--:--" : time.format(TIME_HM);
    }

    public static String formatTimeHm(LocalTime time, boolean format12h, I18nService i18n) {
        if (time == null) {
            return "--:--";
        }
        String raw = time.format(format12h ? TIME_12_HM : TIME_HM);
        return i18n != null ? i18n.formatDigits(raw) : raw;
    }

    public static String formatTimeHms(LocalTime time) {
        return time == null ? "--:--:--" : time.format(TIME_HMS);
    }

    public static String formatTimeHms(LocalTime time, boolean format12h, I18nService i18n) {
        if (time == null) {
            return "--:--:--";
        }
        String raw = time.format(format12h ? TIME_12_HMS : TIME_HMS);
        return i18n != null ? i18n.formatDigits(raw) : raw;
    }

    /**
     * Formate une date gregorienne dans la langue active (nom du jour et du mois traduits).
     */
    public static String formatGregorianDate(LocalDate date, I18nService i18n) {
        if (date == null) {
            return "";
        }
        if (i18n == null) {
            return formatGregorianDateFr(date);
        }
        String raw = i18n.dayOfWeek(date.getDayOfWeek()) + " "
                + date.getDayOfMonth() + " "
                + i18n.gregorianMonth(date.getMonthValue()) + " "
                + date.getYear();
        return i18n.formatDigits(raw);
    }

    /**
     * Formate une date gregorienne en francais avec une majuscule initiale.
     */
    public static String formatGregorianDateFr(LocalDate date) {
        if (date == null) {
            return "";
        }
        String formatted = date.format(DATE_FR);
        return Character.toUpperCase(formatted.charAt(0)) + formatted.substring(1);
    }

    /**
     * Formate un nombre de secondes en HH:mm:ss (ou mm:ss si inferieur a 1 heure).
     */
    public static String formatCountdown(long totalSeconds) {
        long clamped = Math.max(0L, totalSeconds);
        long hours = clamped / 3600;
        long minutes = (clamped % 3600) / 60;
        long seconds = clamped % 60;
        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%02d:%02d", minutes, seconds);
    }

    public static String formatCountdown(long totalSeconds, I18nService i18n) {
        String raw = formatCountdown(totalSeconds);
        return i18n != null ? i18n.formatDigits(raw) : raw;
    }
}
