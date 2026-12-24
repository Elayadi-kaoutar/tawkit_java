package com.mosquee.service;

import com.mosquee.model.AsrMethod;
import com.mosquee.model.CalculationMethod;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerTimes;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PrayerTimeCalculatorTest {

    private final PrayerTimeCalculator calculator = new PrayerTimeCalculator();

    @Test
    void shouldMatchAstronomicalReferenceTimesForFesCasablancaAndMeccaWithinOneMinute() {
        LocalDate date = LocalDate.of(2026, 5, 15);

        // 1. Fes (Maroc, methode personnalisee 19° / 17°, UTC+1)
        PrayerTimes fes = calculator.calculate(
                34.0331, -5.0003, ZoneId.of("Africa/Casablanca"), date,
                CalculationMethod.CUSTOM, 19.0, 17.0, AsrMethod.STANDARD, Map.of()
        );
        assertWithinOneMinute(LocalTime.of(4, 35), fes.fajr(), "Fes Fajr");
        assertWithinOneMinute(LocalTime.of(6, 18), fes.chourouq(), "Fes Chourouq");
        assertWithinOneMinute(LocalTime.of(13, 16), fes.dhuhr(), "Fes Dhuhr");
        assertWithinOneMinute(LocalTime.of(17, 1), fes.asr(), "Fes Asr");
        assertWithinOneMinute(LocalTime.of(20, 14), fes.maghrib(), "Fes Maghrib");
        assertWithinOneMinute(LocalTime.of(21, 45), fes.isha(), "Fes Isha");

        // 2. Casablanca (Maroc, methode personnalisee 19° / 17°, UTC+1)
        PrayerTimes casablanca = calculator.calculate(
                33.5731, -7.5898, ZoneId.of("Africa/Casablanca"), date,
                CalculationMethod.CUSTOM, 19.0, 17.0, AsrMethod.STANDARD, Map.of()
        );
        assertWithinOneMinute(LocalTime.of(4, 48), casablanca.fajr(), "Casablanca Fajr");
        assertWithinOneMinute(LocalTime.of(6, 29), casablanca.chourouq(), "Casablanca Chourouq");
        assertWithinOneMinute(LocalTime.of(13, 27), casablanca.dhuhr(), "Casablanca Dhuhr");
        assertWithinOneMinute(LocalTime.of(17, 11), casablanca.asr(), "Casablanca Asr");
        assertWithinOneMinute(LocalTime.of(20, 24), casablanca.maghrib(), "Casablanca Maghrib");
        assertWithinOneMinute(LocalTime.of(21, 54), casablanca.isha(), "Casablanca Isha");

        // 3. La Mecque (Arabie Saoudite, Umm al-Qura 18.5° / +90 min, UTC+3)
        PrayerTimes mecca = calculator.calculate(
                21.4225, 39.8262, ZoneId.of("Asia/Riyadh"), date,
                CalculationMethod.UMM_AL_QURA, 18.5, 0.0, AsrMethod.STANDARD, Map.of()
        );
        assertWithinOneMinute(LocalTime.of(4, 18), mecca.fajr(), "Mecca Fajr");
        assertWithinOneMinute(LocalTime.of(5, 42), mecca.chourouq(), "Mecca Chourouq");
        assertWithinOneMinute(LocalTime.of(12, 17), mecca.dhuhr(), "Mecca Dhuhr");
        assertWithinOneMinute(LocalTime.of(15, 35), mecca.asr(), "Mecca Asr");
        assertWithinOneMinute(LocalTime.of(18, 52), mecca.maghrib(), "Mecca Maghrib");
        assertWithinOneMinute(LocalTime.of(20, 22), mecca.isha(), "Mecca Isha");
    }

    @Test
    void shouldComputeHanafiAsrLaterThanStandardAndApplyManualOffsets() {
        LocalDate date = LocalDate.of(2026, 5, 15);
        PrayerTimes standard = calculator.calculate(
                34.0331, -5.0003, ZoneId.of("Africa/Casablanca"), date,
                CalculationMethod.MWL, 18.0, 17.0, AsrMethod.STANDARD, Map.of()
        );
        PrayerTimes hanafi = calculator.calculate(
                34.0331, -5.0003, ZoneId.of("Africa/Casablanca"), date,
                CalculationMethod.MWL, 18.0, 17.0, AsrMethod.HANAFI, Map.of()
        );
        assertTrue(hanafi.asr().isAfter(standard.asr().plusMinutes(30)),
                "L'Asr hanafite doit etre nettement plus tardif que l'Asr standard.");

        Map<PrayerName, Integer> offsets = new EnumMap<>(PrayerName.class);
        offsets.put(PrayerName.FAJR, 4);
        offsets.put(PrayerName.MAGHRIB, -2);
        PrayerTimes shifted = calculator.calculate(
                34.0331, -5.0003, ZoneId.of("Africa/Casablanca"), date,
                CalculationMethod.MWL, 18.0, 17.0, AsrMethod.STANDARD, offsets
        );
        assertTrue(ChronoUnit.MINUTES.between(standard.fajr(), shifted.fajr()) == 4);
        assertTrue(ChronoUnit.MINUTES.between(standard.maghrib(), shifted.maghrib()) == -2);
    }

    private void assertWithinOneMinute(LocalTime expected, LocalTime actual, String label) {
        long diff = Math.abs(ChronoUnit.MINUTES.between(expected, actual));
        assertTrue(diff <= 1, label + " attendu ~" + expected + " mais obtenu " + actual + " (ecart=" + diff + " min)");
    }
}
