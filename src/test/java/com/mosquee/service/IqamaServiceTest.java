package com.mosquee.service;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.AuditLogDao;
import com.mosquee.dao.IqamaRuleDao;
import com.mosquee.model.IqamaMode;
import com.mosquee.model.IqamaRule;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerTimes;
import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IqamaServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldApplyJumuahRuleOnFridayAndValidateBounds() {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("iqama.db").toString());
        new DatabaseInitializer(manager).initialize();

        IqamaService iqamaService = new IqamaService(
                new IqamaRuleDao(manager),
                new AuditService(new AuditLogDao(manager))
        );
        Map<PrayerName, IqamaRule> rules = iqamaService.loadAllRules();

        // 2026-11-27 est un vendredi.
        PrayerTimes fridayPrayers = new PrayerTimes(
                LocalDate.of(2026, 11, 27),
                LocalTime.of(6, 15),
                LocalTime.of(7, 45),
                LocalTime.of(13, 10),
                LocalTime.of(16, 0),
                LocalTime.of(18, 25),
                LocalTime.of(19, 45)
        );
        Map<PrayerName, LocalTime> fridayIqamas = iqamaService.computeIqamaTimes(fridayPrayers, rules);
        assertEquals(LocalTime.of(13, 30), fridayIqamas.get(PrayerName.DHUHR));
        assertEquals(LocalTime.of(6, 35), fridayIqamas.get(PrayerName.FAJR));

        // Un iqama fixe avant l'adhan ou apres la priere suivante doit etre rejete.
        IqamaRule beforeAdhan = new IqamaRule(PrayerName.DHUHR, IqamaMode.FIXED, 0, LocalTime.of(13, 5), null);
        assertThrows(IllegalArgumentException.class, () -> iqamaService.validateRule(beforeAdhan, fridayPrayers));

        IqamaRule afterNextPrayer = new IqamaRule(PrayerName.DHUHR, IqamaMode.FIXED, 0, LocalTime.of(16, 10), null);
        assertThrows(IllegalArgumentException.class, () -> iqamaService.validateRule(afterNextPrayer, fridayPrayers));
    }
}
