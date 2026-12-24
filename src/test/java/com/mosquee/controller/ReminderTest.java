package com.mosquee.controller;

import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerTimes;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class ReminderTest {

    private static final PrayerTimes TIMES = new PrayerTimes(LocalDate.of(2026, 12, 23),
            LocalTime.of(6, 50), LocalTime.of(8, 20), LocalTime.of(13, 25),
            LocalTime.of(15, 55), LocalTime.of(18, 20), LocalTime.of(19, 45));

    @Test
    void shouldParseALineAndComputeItsTime() {
        Reminder before = Reminder.parse("15.BEFORE.FAJR.(Salam (rappel))").orElseThrow();
        assertEquals(PrayerName.FAJR, before.prayer());
        assertEquals("Salam (rappel)", before.message());
        assertEquals(LocalTime.of(6, 35), before.timeFor(TIMES));
        assertEquals(LocalTime.of(19, 55), Reminder.parse("10.AFTER.ISHA.(x)").orElseThrow().timeFor(TIMES));
    }

    @Test
    void shouldAcceptTheWindowsBomAndIgnoreInvalidLines() {
        assertTrue(Reminder.parse("\uFEFF5.AFTER.DOHR.(x)").isPresent());
        for (String bad : new String[] {"", "# commentaire", "15.BEFORE.ASR.(x)", "99999999999.AFTER.ISHA.(x)"}) {
            assertTrue(Reminder.parse(bad).isEmpty(), bad);
        }
    }
}
