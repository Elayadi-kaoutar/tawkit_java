package com.mosquee.service;

import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

/**
 * Gere la conversion vers le calendrier Hijri (java.time.chrono.HijrahDate)
 * avec ajustement manuel de -1, 0 ou +1 jour selon l'observation lunaire.
 */
public class HijriService {

    private static final String[] MONTHS_FR = {
            "Mouharram",
            "Safar",
            "Rabi' al-awwal",
            "Rabi' ath-thani",
            "Joumada al-oula",
            "Joumada ath-thania",
            "Rajab",
            "Chaabane",
            "Ramadan",
            "Chawwal",
            "Dhou al-qi'da",
            "Dhou al-hijja"
    };

    private static final String[] MONTHS_AR = {
            "محرم",
            "صفر",
            "ربيع الأول",
            "ربيع الآخر",
            "جمادى الأولى",
            "جمادى الآخرة",
            "رجب",
            "شعبان",
            "رمضان",
            "شوال",
            "ذو القعدة",
            "ذو الحجة"
    };

    /**
     * Retourne la date Hijri ajustee de -1, 0 ou +1 jour.
     */
    public HijrahDate toHijriDate(LocalDate gregorianDate, int adjustmentDays) {
        if (adjustmentDays < -1 || adjustmentDays > 1) {
            throw new IllegalArgumentException("L'ajustement Hijri doit etre -1, 0 ou +1 jour.");
        }
        return HijrahDate.from(gregorianDate.plusDays(adjustmentDays));
    }

    /**
     * Formate la date Hijri en francais (ex: "16 Joumada ath-thania 1448").
     */
    public String formatFrench(LocalDate gregorianDate, int adjustmentDays) {
        HijrahDate hijri = toHijriDate(gregorianDate, adjustmentDays);
        int day = hijri.get(ChronoField.DAY_OF_MONTH);
        int monthIndex = hijri.get(ChronoField.MONTH_OF_YEAR) - 1;
        int year = hijri.get(ChronoField.YEAR);
        return day + " " + MONTHS_FR[monthIndex] + " " + year;
    }

    /**
     * Formate la date Hijri dans la langue active via I18nService (mois traduits + style de chiffres).
     */
    public String formatLocalized(LocalDate gregorianDate, int adjustmentDays, I18nService i18n) {
        HijrahDate hijri = toHijriDate(gregorianDate, adjustmentDays);
        int day = hijri.get(ChronoField.DAY_OF_MONTH);
        int month = hijri.get(ChronoField.MONTH_OF_YEAR);
        int year = hijri.get(ChronoField.YEAR);
        String suffix = i18n.isRtl() ? " هـ" : "";
        return i18n.formatDigits(day + " " + i18n.hijriMonth(month) + " " + year) + suffix;
    }

    /**
     * Formate la date Hijri en arabe (ex: "16 جمادى الآخرة 1448 هـ").
     */
    public String formatArabic(LocalDate gregorianDate, int adjustmentDays) {
        HijrahDate hijri = toHijriDate(gregorianDate, adjustmentDays);
        int day = hijri.get(ChronoField.DAY_OF_MONTH);
        int monthIndex = hijri.get(ChronoField.MONTH_OF_YEAR) - 1;
        int year = hijri.get(ChronoField.YEAR);
        return day + " " + MONTHS_AR[monthIndex] + " " + year + " هـ";
    }

    /**
     * Retourne le jour du mois hijri (1..30), utile pour detecter les jours blancs (13, 14, 15).
     */
    public int getDayOfMonth(LocalDate gregorianDate, int adjustmentDays) {
        return toHijriDate(gregorianDate, adjustmentDays).get(ChronoField.DAY_OF_MONTH);
    }

    /**
     * Indique si la date tombre pendant les jours blancs (13, 14 ou 15 du mois hijri).
     */
    public boolean isWhiteDay(LocalDate gregorianDate, int adjustmentDays) {
        int day = getDayOfMonth(gregorianDate, adjustmentDays);
        return day == 13 || day == 14 || day == 15;
    }
}
