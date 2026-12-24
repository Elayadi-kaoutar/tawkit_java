package com.mosquee.service;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.AuditLogDao;
import com.mosquee.dao.IqamaRuleDao;
import com.mosquee.dao.SettingDao;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerState;
import com.mosquee.model.PrayerTimes;
import com.mosquee.model.SchedulerSnapshot;
import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrayerSchedulerTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldTransitionThroughAllStatesAndHandleMidnightAndFridayAndReload() {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("scheduler.db").toString());
        new DatabaseInitializer(manager).initialize();

        AuditService auditService = new AuditService(new AuditLogDao(manager));
        SettingDao settingDao = new SettingDao(manager);
        ConfigService configService = new ConfigService(settingDao, auditService);
        PrayerTimeCalculator calculator = new PrayerTimeCalculator();
        IqamaService iqamaService = new IqamaService(new IqamaRuleDao(manager), auditService);

        ZoneId fesZone = configService.loadConfig().zoneId();
        LocalDate thursday = LocalDate.of(2026, 5, 14);
        PrayerTimes thursdayPrayers = calculator.calculate(thursday, configService.loadConfig());

        AtomicReference<Instant> fakeNow = new AtomicReference<>(
                ZonedDateTime.of(thursday, thursdayPrayers.asr().minusMinutes(20), fesZone).toInstant()
        );
        Clock mutableClock = new Clock() {
            @Override
            public ZoneId getZone() {
                return fesZone;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return fakeNow.get();
            }
        };

        PrayerScheduler scheduler = new PrayerScheduler(configService, calculator, iqamaService, mutableClock);

        // 1. ATTENTE 20 min avant Asr
        SchedulerSnapshot s1 = scheduler.evaluateNow();
        assertEquals(PrayerState.ATTENTE, s1.state());
        assertEquals(PrayerName.ASR, s1.nextPrayer());

        // 2. AVANT_ADHAN (2 min avant Asr, fenetre par defaut = 5 min)
        fakeNow.set(ZonedDateTime.of(thursday, thursdayPrayers.asr().minusMinutes(2), fesZone).toInstant());
        SchedulerSnapshot s2 = scheduler.evaluateNow();
        assertEquals(PrayerState.AVANT_ADHAN, s2.state());
        assertEquals(PrayerName.ASR, s2.activePrayer());

        // 3. ADHAN (30 s apres debut d'Asr, duree par defaut = 180 s)
        fakeNow.set(ZonedDateTime.of(thursday, thursdayPrayers.asr().plusSeconds(30), fesZone).toInstant());
        SchedulerSnapshot s3 = scheduler.evaluateNow();
        assertEquals(PrayerState.ADHAN, s3.state());

        // 4. COMPTE_A_REBOURS_IQAMA (5 min apres Asr, iqama par defaut = +15 min)
        fakeNow.set(ZonedDateTime.of(thursday, thursdayPrayers.asr().plusMinutes(5), fesZone).toInstant());
        SchedulerSnapshot s4 = scheduler.evaluateNow();
        assertEquals(PrayerState.COMPTE_A_REBOURS_IQAMA, s4.state());
        assertEquals(10 * 60, s4.secondsToIqama());

        // 5. PRIERE_EN_COURS (2 min apres l'iqama, duree assombrissement = 10 min)
        fakeNow.set(ZonedDateTime.of(thursday, thursdayPrayers.asr().plusMinutes(17), fesZone).toInstant());
        SchedulerSnapshot s5 = scheduler.evaluateNow();
        assertEquals(PrayerState.PRIERE_EN_COURS, s5.state());
        assertEquals(PrayerName.MAGHRIB, s5.nextPrayer());

        // 6. Passage de minuit : a 23:50 puis 00:05 le lendemain, la prochaine priere est FAJR de demain.
        fakeNow.set(ZonedDateTime.of(thursday, LocalTime.of(23, 50), fesZone).toInstant());
        SchedulerSnapshot lateNight = scheduler.evaluateNow();
        assertEquals(PrayerState.ATTENTE, lateNight.state());
        assertEquals(PrayerName.FAJR, lateNight.nextPrayer());

        LocalDate friday = thursday.plusDays(1);
        fakeNow.set(ZonedDateTime.of(friday, LocalTime.of(0, 5), fesZone).toInstant());
        SchedulerSnapshot afterMidnight = scheduler.evaluateNow();
        assertEquals(PrayerState.ATTENTE, afterMidnight.state());
        assertEquals(PrayerName.FAJR, afterMidnight.nextPrayer());
        assertTrue(afterMidnight.friday());
        assertEquals(LocalTime.of(13, 30), afterMidnight.iqamaTimes().get(PrayerName.DHUHR));

        // 7. Changement de reglage en base -> pris en compte immediatement apres reload().
        settingDao.upsert("scheduler.pre_adhan_minutes", "15", null);
        scheduler.reload();
        fakeNow.set(ZonedDateTime.of(friday, calculator.calculate(friday, configService.loadConfig()).asr().minusMinutes(10), fesZone).toInstant());
        assertEquals(PrayerState.AVANT_ADHAN, scheduler.evaluateNow().state());
    }
}
