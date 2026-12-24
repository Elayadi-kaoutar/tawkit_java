package com.mosquee.service;

import com.mosquee.dao.CalculationMethodDao;
import com.mosquee.dao.FixedPrayerScheduleDao;
import com.mosquee.model.CalculationMethodRule;
import com.mosquee.model.FixedScheduleEntry;
import com.mosquee.model.HighLatitudeRule;
import com.mosquee.model.IqamaRule;
import com.mosquee.model.MosqueConfig;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerState;
import com.mosquee.model.PrayerTimes;
import com.mosquee.model.SchedulerSnapshot;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;

/**
 * Coeur temporel de l'application.
 * Recalcule l'etat complet a partir de l'horloge systeme (Clock) sans jamais accumuler de secondes.
 */
public class PrayerScheduler {

    private static final PrayerName[] OBLIGATORY_PRAYERS = {
            PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA
    };

    private static final PrayerName[] ALL_DAILY_EVENTS = {
            PrayerName.FAJR, PrayerName.CHOUROUQ, PrayerName.DHUHR,
            PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA
    };

    private static final int POST_PRAYER_ADHKAR_MINUTES = 10;

    private final ConfigService configService;
    private final PrayerTimeCalculator calculator;
    private final IqamaService iqamaService;
    private final CalculationMethodDao methodDao;
    private final FixedPrayerScheduleDao fixedScheduleDao;
    private final Clock clock;

    private volatile MosqueConfig cachedConfig;
    private volatile Map<PrayerName, IqamaRule> cachedRules;
    private volatile CalculationMethodRule cachedMethodRule;
    private volatile HighLatitudeRule cachedHighLatRule = HighLatitudeRule.NONE;
    private volatile boolean cachedUseFixed = false;
    private volatile boolean cachedRamadanMode = false;
    private volatile int cachedRamadanIshaMin = 90;
    private volatile boolean cachedRound5 = false;

    public PrayerScheduler(
            ConfigService configService,
            PrayerTimeCalculator calculator,
            IqamaService iqamaService,
            Clock clock
    ) {
        this(configService, calculator, iqamaService, null, null, clock);
    }

    public PrayerScheduler(
            ConfigService configService,
            PrayerTimeCalculator calculator,
            IqamaService iqamaService,
            CalculationMethodDao methodDao,
            FixedPrayerScheduleDao fixedScheduleDao,
            Clock clock
    ) {
        this.configService = configService;
        this.calculator = calculator;
        this.iqamaService = iqamaService;
        this.methodDao = methodDao;
        this.fixedScheduleDao = fixedScheduleDao;
        this.clock = clock;
        reload();
    }

    /**
     * Recharge les parametres et regles d'iqama depuis la base (appele apres toute modification admin).
     */
    public final void reload() {
        this.cachedConfig = configService.loadConfig();
        this.cachedRules = iqamaService.loadAllRules();
        this.cachedMethodRule = methodDao != null
                ? methodDao.findByCode(cachedConfig.calculationMethod().name()).orElse(null)
                : null;
        this.cachedHighLatRule = configService.getHighLatitudeRule();
        this.cachedUseFixed = configService.isUseFixedSchedule();
        this.cachedRamadanMode = configService.isRamadanMode();
        this.cachedRamadanIshaMin = configService.getRamadanIshaPlusMin();
        this.cachedRound5 = configService.isIqamaRound5();
    }

    /**
     * Evalue l'etat courant a partir de l'instant exact fourni par l'horloge injectee.
     */
    private record Forced(LocalDate date, PrayerName prayer, LocalTime time) {}
    private volatile Forced forcedIqama;

    /** Avance l'iqama de la priere en attente a maintenant (detection micro). */
    public void triggerIqamaNow() {
        SchedulerSnapshot s = evaluateNow();
        if (s.state() == PrayerState.COMPTE_A_REBOURS_IQAMA) {
            forcedIqama = new Forced(s.currentTime().toLocalDate(), s.activePrayer(),
                    s.currentTime().toLocalTime().withNano(0));
        }
    }

    public SchedulerSnapshot evaluateNow() {
        MosqueConfig config = this.cachedConfig;
        Map<PrayerName, IqamaRule> rules = this.cachedRules;
        ZoneId zoneId = config.zoneId();
        ZonedDateTime now = ZonedDateTime.ofInstant(clock.instant(), zoneId);

        LocalDate today = now.toLocalDate();
        LocalDate yesterday = today.minusDays(1);
        LocalDate tomorrow = today.plusDays(1);

        PrayerTimes yesterdayPrayers = computePrayersForDate(yesterday, config);
        PrayerTimes todayPrayers = computePrayersForDate(today, config);
        PrayerTimes tomorrowPrayers = computePrayersForDate(tomorrow, config);

        Map<PrayerName, LocalTime> yesterdayIqamas = iqamaService.computeIqamaTimes(yesterdayPrayers, rules, cachedRound5);
        Map<PrayerName, LocalTime> todayIqamas = new java.util.HashMap<>(iqamaService.computeIqamaTimes(todayPrayers, rules, cachedRound5));
        Forced f = forcedIqama;
        if (f != null && f.date().equals(today)) {
            todayIqamas.put(f.prayer(), f.time());
        }
        Map<PrayerName, LocalTime> tomorrowIqamas = iqamaService.computeIqamaTimes(tomorrowPrayers, rules, cachedRound5);

        boolean isFriday = today.getDayOfWeek() == DayOfWeek.FRIDAY;
        boolean postPrayerWindow = isInPostPrayerAdhkarWindow(
                now, zoneId, config, yesterday, yesterdayPrayers, yesterdayIqamas, today, todayPrayers, todayIqamas);

        // 1. Verifie d'abord Isha d'hier si une priere tardive deborde apres minuit.
        SchedulerSnapshot active = evaluatePrayerWindow(
                now, zoneId, config, yesterday, PrayerName.ISHA,
                yesterdayPrayers.isha(), yesterdayIqamas.get(PrayerName.ISHA),
                today, todayPrayers, todayIqamas, tomorrowPrayers, tomorrowIqamas,
                isFriday, postPrayerWindow
        );
        if (active != null) {
            return active;
        }

        // 2. Verifie chacune des 5 prieres obligatoires d'aujourd'hui.
        for (PrayerName prayer : OBLIGATORY_PRAYERS) {
            active = evaluatePrayerWindow(
                    now, zoneId, config, today, prayer,
                    todayPrayers.getTime(prayer), todayIqamas.get(prayer),
                    today, todayPrayers, todayIqamas, tomorrowPrayers, tomorrowIqamas,
                    isFriday, postPrayerWindow
            );
            if (active != null) {
                return active;
            }
        }

        // 3. Aucune fenetre active : etat ATTENTE vers la prochaine priere (ou Fajr de demain apres Isha).
        NextEvent next = findNextEvent(now, zoneId, today, todayPrayers, todayIqamas, tomorrow, tomorrowPrayers, tomorrowIqamas);
        long secondsToAdhan = Math.max(0L, Duration.between(now, next.adhanAt()).getSeconds());
        long secondsToIqama = next.iqamaAt() != null
                ? Math.max(0L, Duration.between(now, next.iqamaAt()).getSeconds())
                : -1L;

        return new SchedulerSnapshot(
                PrayerState.ATTENTE,
                now,
                todayPrayers,
                tomorrowPrayers.fajr(),
                todayIqamas,
                null,
                next.prayer(),
                secondsToAdhan,
                secondsToIqama,
                secondsToAdhan,
                isFriday,
                postPrayerWindow
        );
    }

    private SchedulerSnapshot evaluatePrayerWindow(
            ZonedDateTime now,
            ZoneId zoneId,
            MosqueConfig config,
            LocalDate prayerDate,
            PrayerName prayer,
            LocalTime adhanLocal,
            LocalTime iqamaLocal,
            LocalDate today,
            PrayerTimes todayPrayers,
            Map<PrayerName, LocalTime> todayIqamas,
            PrayerTimes tomorrowPrayers,
            Map<PrayerName, LocalTime> tomorrowIqamas,
            boolean isFriday,
            boolean postPrayerWindow
    ) {
        if (adhanLocal == null || iqamaLocal == null) {
            return null;
        }

        ZonedDateTime adhanAt = ZonedDateTime.of(prayerDate, adhanLocal, zoneId);
        // Si l'iqama passe apres minuit (ex: Isha 23:50, Iqama 00:05), on l'avance au lendemain.
        LocalDate iqamaDate = iqamaLocal.isBefore(adhanLocal) ? prayerDate.plusDays(1) : prayerDate;
        ZonedDateTime iqamaAt = ZonedDateTime.of(iqamaDate, iqamaLocal, zoneId);

        ZonedDateTime preAdhanStart = adhanAt.minusMinutes(config.preAdhanMinutes());
        ZonedDateTime rawAdhanEnd = adhanAt.plusSeconds(config.adhanDurationSeconds());
        ZonedDateTime adhanEnd = rawAdhanEnd.isAfter(iqamaAt) ? iqamaAt : rawAdhanEnd;
        ZonedDateTime prayerEnd = iqamaAt.plusMinutes(config.prayerDimMinutes());

        if (now.isBefore(preAdhanStart) || !now.isBefore(prayerEnd)) {
            return null;
        }

        long secondsToIqama = Math.max(0L, Duration.between(now, iqamaAt).getSeconds());

        if (now.isBefore(adhanAt)) {
            long secToAdhan = Duration.between(now, adhanAt).getSeconds();
            return new SchedulerSnapshot(
                    PrayerState.AVANT_ADHAN, now, todayPrayers, tomorrowPrayers.fajr(),
                    todayIqamas, prayer, prayer, secToAdhan, secondsToIqama, secToAdhan,
                    isFriday, postPrayerWindow
            );
        }

        if (now.isBefore(adhanEnd)) {
            long remaining = Duration.between(now, adhanEnd).getSeconds();
            return new SchedulerSnapshot(
                    PrayerState.ADHAN, now, todayPrayers, tomorrowPrayers.fajr(),
                    todayIqamas, prayer, prayer, 0L, secondsToIqama, remaining,
                    isFriday, postPrayerWindow
            );
        }

        if (now.isBefore(iqamaAt)) {
            return new SchedulerSnapshot(
                    PrayerState.COMPTE_A_REBOURS_IQAMA, now, todayPrayers, tomorrowPrayers.fajr(),
                    todayIqamas, prayer, prayer, 0L, secondsToIqama, secondsToIqama,
                    isFriday, postPrayerWindow
            );
        }

        NextEvent nextAfter = findNextEvent(
                now, zoneId, today, todayPrayers, todayIqamas, today.plusDays(1), tomorrowPrayers, tomorrowIqamas);
        long secToNextAdhan = Math.max(0L, Duration.between(now, nextAfter.adhanAt()).getSeconds());
        long remainingDim = Math.max(0L, Duration.between(now, prayerEnd).getSeconds());

        return new SchedulerSnapshot(
                PrayerState.PRIERE_EN_COURS, now, todayPrayers, tomorrowPrayers.fajr(),
                todayIqamas, prayer, nextAfter.prayer(), secToNextAdhan, 0L, remainingDim,
                isFriday, true
        );
    }

    private NextEvent findNextEvent(
            ZonedDateTime now,
            ZoneId zoneId,
            LocalDate today,
            PrayerTimes todayPrayers,
            Map<PrayerName, LocalTime> todayIqamas,
            LocalDate tomorrow,
            PrayerTimes tomorrowPrayers,
            Map<PrayerName, LocalTime> tomorrowIqamas
    ) {
        for (PrayerName candidate : ALL_DAILY_EVENTS) {
            ZonedDateTime candidateAdhan = ZonedDateTime.of(today, todayPrayers.getTime(candidate), zoneId);
            if (candidateAdhan.isAfter(now)) {
                LocalTime iqama = todayIqamas.get(candidate);
                ZonedDateTime iqamaAt = iqama != null ? ZonedDateTime.of(today, iqama, zoneId) : null;
                return new NextEvent(candidate, candidateAdhan, iqamaAt);
            }
        }
        // Apres Isha, la prochaine priere est le Fajr de demain.
        ZonedDateTime tomorrowFajrAt = ZonedDateTime.of(tomorrow, tomorrowPrayers.fajr(), zoneId);
        LocalTime tomorrowFajrIqama = tomorrowIqamas.get(PrayerName.FAJR);
        ZonedDateTime tomorrowIqamaAt = tomorrowFajrIqama != null
                ? ZonedDateTime.of(tomorrow, tomorrowFajrIqama, zoneId)
                : null;
        return new NextEvent(PrayerName.FAJR, tomorrowFajrAt, tomorrowIqamaAt);
    }

    private boolean isInPostPrayerAdhkarWindow(
            ZonedDateTime now,
            ZoneId zoneId,
            MosqueConfig config,
            LocalDate yesterday,
            PrayerTimes yesterdayPrayers,
            Map<PrayerName, LocalTime> yesterdayIqamas,
            LocalDate today,
            PrayerTimes todayPrayers,
            Map<PrayerName, LocalTime> todayIqamas
    ) {
        if (matchesPostPrayer(now, zoneId, config, yesterday, yesterdayPrayers.isha(), yesterdayIqamas.get(PrayerName.ISHA))) {
            return true;
        }
        for (PrayerName prayer : OBLIGATORY_PRAYERS) {
            if (matchesPostPrayer(now, zoneId, config, today, todayPrayers.getTime(prayer), todayIqamas.get(prayer))) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesPostPrayer(
            ZonedDateTime now,
            ZoneId zoneId,
            MosqueConfig config,
            LocalDate date,
            LocalTime adhanLocal,
            LocalTime iqamaLocal
    ) {
        if (adhanLocal == null || iqamaLocal == null) {
            return false;
        }
        LocalDate iqamaDate = iqamaLocal.isBefore(adhanLocal) ? date.plusDays(1) : date;
        ZonedDateTime iqamaAt = ZonedDateTime.of(iqamaDate, iqamaLocal, zoneId);
        ZonedDateTime windowEnd = iqamaAt.plusMinutes(config.prayerDimMinutes() + POST_PRAYER_ADHKAR_MINUTES);
        return !now.isBefore(iqamaAt) && now.isBefore(windowEnd);
    }

    private PrayerTimes computePrayersForDate(LocalDate date, MosqueConfig config) {
        FixedScheduleEntry fixed = (cachedUseFixed && fixedScheduleDao != null)
                ? fixedScheduleDao.findByDate(date).orElse(null)
                : null;
        return calculator.calculate(
                date, config, cachedMethodRule, cachedHighLatRule,
                cachedRamadanMode, cachedRamadanIshaMin, fixed
        );
    }

    private record NextEvent(PrayerName prayer, ZonedDateTime adhanAt, ZonedDateTime iqamaAt) {
    }
}
