package com.mosquee.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HijriServiceTest {

    private final HijriService hijriService = new HijriService();

    @Test
    void shouldAdjustHijriDateByPlusOrMinusOneDay() {
        LocalDate date = LocalDate.of(2026, 11, 26);
        HijrahDate base = hijriService.toHijriDate(date, 0);
        HijrahDate plusOne = hijriService.toHijriDate(date, 1);
        HijrahDate minusOne = hijriService.toHijriDate(date, -1);

        assertEquals(base.get(ChronoField.DAY_OF_MONTH) + 1, plusOne.get(ChronoField.DAY_OF_MONTH));
        assertEquals(base.get(ChronoField.DAY_OF_MONTH) - 1, minusOne.get(ChronoField.DAY_OF_MONTH));
        assertThrows(IllegalArgumentException.class, () -> hijriService.toHijriDate(date, 2));
    }

    @Test
    void shouldDetectWhiteDaysCorrectly() {
        LocalDate start = LocalDate.of(2026, 11, 1);
        int whiteDaysFound = 0;
        for (int i = 0; i < 30; i++) {
            LocalDate d = start.plusDays(i);
            int day = hijriService.getDayOfMonth(d, 0);
            if (day == 13 || day == 14 || day == 15) {
                assertTrue(hijriService.isWhiteDay(d, 0));
                whiteDaysFound++;
            } else {
                assertFalse(hijriService.isWhiteDay(d, 0));
            }
        }
        assertEquals(3, whiteDaysFound);
    }
}
