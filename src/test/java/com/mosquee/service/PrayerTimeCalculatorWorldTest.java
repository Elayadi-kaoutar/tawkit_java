package com.mosquee.service;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.AuditLogDao;
import com.mosquee.dao.CalculationMethodDao;
import com.mosquee.dao.IqamaRuleDao;
import com.mosquee.model.AsrMethod;
import com.mosquee.model.CalculationMethod;
import com.mosquee.model.CalculationMethodRule;
import com.mosquee.model.FixedScheduleEntry;
import com.mosquee.model.HighLatitudeRule;
import com.mosquee.model.MosqueConfig;
//import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerTimes;
import com.mosquee.model.ScreenOrientation;
import com.mosquee.model.ThemeType;
import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrayerTimeCalculatorWorldTest {

    @TempDir
    Path tempDir;

    private final PrayerTimeCalculator calculator = new PrayerTimeCalculator();

    @Test
    void shouldMatchHabousReferenceTimesWithinOneMinuteFor12MoroccanCities() {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("morocco.db").toString());
        new DatabaseInitializer(manager).initialize();
        CalculationMethodDao methodDao = new CalculationMethodDao(manager);
        CalculationMethodRule moroccoRule = methodDao.findByCode("MOROCCO").orElseThrow();

        LocalDate date = LocalDate.of(2026, 5, 15);
        record RefCity(String name, double lat, double lon, String tz,
                       String fajr, String chourouq, String dhuhr, String asr, String maghrib, String isha) {
        }

        List<RefCity> cities = List.of(
                new RefCity("Casablanca", 33.5731, -7.5898, "Africa/Casablanca", "04:48", "06:30", "13:32", "17:10", "20:29", "21:54"),
                new RefCity("Rabat", 34.0209, -6.8416, "Africa/Casablanca", "04:43", "06:26", "13:29", "17:08", "20:27", "21:53"),
                new RefCity("Fes", 34.0331, -5.0003, "Africa/Casablanca", "04:35", "06:19", "13:21", "17:01", "20:20", "21:46"),
                new RefCity("Marrakech", 31.6295, -7.9811, "Africa/Casablanca", "04:57", "06:35", "13:33", "17:08", "20:27", "21:49"),
                new RefCity("Tanger", 35.7595, -5.8340, "Africa/Casablanca", "04:31", "06:18", "13:25", "17:07", "20:27", "21:56"),
                new RefCity("Tetouan", 35.5889, -5.3626, "Africa/Casablanca", "04:30", "06:17", "13:23", "17:05", "20:24", "21:53"),
                new RefCity("Oujda", 34.6814, -1.9086, "Africa/Casablanca", "04:20", "06:05", "13:09", "16:50", "20:09", "21:36"),
                new RefCity("Agadir", 30.4278, -9.5981, "Africa/Casablanca", "05:07", "06:44", "13:40", "17:12", "20:31", "21:51"),
                new RefCity("Meknes", 33.8935, -5.5473, "Africa/Casablanca", "04:38", "06:21", "13:24", "17:03", "20:21", "21:47"),
                new RefCity("Ouarzazate", 30.9189, -6.8934, "Africa/Casablanca", "04:55", "06:32", "13:29", "17:03", "20:21", "21:42"),
                new RefCity("Laayoune", 27.1536, -13.2033, "Africa/El_Aaiun", "05:32", "07:05", "13:54", "17:20", "20:39", "21:56"),
                new RefCity("Dakhla", 23.6848, -15.9570, "Africa/El_Aaiun", "05:53", "07:22", "14:05", "17:23", "20:44", "21:57")
        );

        for (RefCity c : cities) {
            MosqueConfig cfg = configFor(c.lat(), c.lon(), c.tz(), CalculationMethod.MOROCCO);
            PrayerTimes pt = calculator.calculate(date, cfg, moroccoRule, HighLatitudeRule.NONE, false, 0, null);
            assertWithinOneMinute(LocalTime.parse(c.fajr()), pt.fajr(), c.name() + " Fajr");
            assertWithinOneMinute(LocalTime.parse(c.chourouq()), pt.chourouq(), c.name() + " Chourouq");
            assertWithinOneMinute(LocalTime.parse(c.dhuhr()), pt.dhuhr(), c.name() + " Dhuhr");
            assertWithinOneMinute(LocalTime.parse(c.asr()), pt.asr(), c.name() + " Asr");
            assertWithinOneMinute(LocalTime.parse(c.maghrib()), pt.maghrib(), c.name() + " Maghrib");
            assertWithinOneMinute(LocalTime.parse(c.isha()), pt.isha(), c.name() + " Isha");
        }
    }

    @Test
    void shouldCalculateWorldCitiesHighLatitudesAndMoroccoRamadanTimezone() {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("world-calc.db").toString());
        new DatabaseInitializer(manager).initialize();
        CalculationMethodDao methodDao = new CalculationMethodDao(manager);

        LocalDate date = LocalDate.of(2026, 5, 15);

        // Paris (UOIF 12/12)
        PrayerTimes paris = calculator.calculate(
                date, configFor(48.8566, 2.3522, "Europe/Paris", CalculationMethod.UOIF),
                methodDao.findByCode("UOIF").orElseThrow(), HighLatitudeRule.NONE, false, 0, null);
        assertWithinOneMinute(LocalTime.of(4, 41), paris.fajr(), "Paris Fajr");
        assertWithinOneMinute(LocalTime.of(21, 26), paris.maghrib(), "Paris Maghrib");

        // La Mecque (Umm al-Qura +90 min)
        PrayerTimes mecca = calculator.calculate(
                date, configFor(21.4225, 39.8262, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
                methodDao.findByCode("UMM_AL_QURA").orElseThrow(), HighLatitudeRule.NONE, false, 0, null);
        assertEquals(90, ChronoUnit.MINUTES.between(mecca.maghrib(), mecca.isha()));

        // Jakarta (KEMENAG)
        PrayerTimes jakarta = calculator.calculate(
                date, configFor(-6.2088, 106.8456, "Asia/Jakarta", CalculationMethod.KEMENAG),
                methodDao.findByCode("KEMENAG").orElseThrow(), HighLatitudeRule.NONE, false, 0, null);
        assertWithinOneMinute(LocalTime.of(4, 33), jakarta.fajr(), "Jakarta Fajr");
        assertWithinOneMinute(LocalTime.of(17, 44), jakarta.maghrib(), "Jakarta Maghrib");

        // Istanbul (DIYANET)
        PrayerTimes istanbul = calculator.calculate(
                date, configFor(41.0082, 28.9784, "Europe/Istanbul", CalculationMethod.DIYANET),
                methodDao.findByCode("DIYANET").orElseThrow(), HighLatitudeRule.NONE, false, 0, null);
        assertWithinOneMinute(LocalTime.of(3, 53), istanbul.fajr(), "Istanbul Fajr");
        assertWithinOneMinute(LocalTime.of(20, 15), istanbul.maghrib(), "Istanbul Maghrib");

        // Londres en ete (21 juin) + hautes latitudes Stockholm, Oslo, Reykjavik
        LocalDate summerSolstice = LocalDate.of(2026, 6, 21);
        CalculationMethodRule mwl = methodDao.findByCode("MWL").orElseThrow();
        for (HighLatitudeRule rule : List.of(HighLatitudeRule.MIDNIGHT, HighLatitudeRule.ONE_SEVENTH, HighLatitudeRule.ANGLE_BASED)) {
            PrayerTimes london = calculator.calculate(
                    summerSolstice, configFor(51.5074, -0.1278, "Europe/London", CalculationMethod.MWL),
                    mwl, rule, false, 0, null);
            assertChronologicalOrder(london, "London " + rule);

            PrayerTimes stockholm = calculator.calculate(
                    summerSolstice, configFor(59.3293, 18.0686, "Europe/Stockholm", CalculationMethod.MWL),
                    mwl, rule, false, 0, null);
            assertChronologicalOrder(stockholm, "Stockholm " + rule);

            PrayerTimes reykjavik = calculator.calculate(
                    summerSolstice, configFor(64.1466, -21.9426, "Atlantic/Reykjavik", CalculationMethod.MWL),
                    mwl, rule, false, 0, null);
            assertChronologicalOrder(reykjavik, "Reykjavik " + rule);
        }

        // Mode Ramadan Maroc : Isha fixe +90 min apres Maghrib et changement GMT+0 pendant Ramadan (ex: 1er mars 2026)
        CalculationMethodRule morocco = methodDao.findByCode("MOROCCO").orElseThrow();
        MosqueConfig casaCfg = configFor(33.5731, -7.5898, "Africa/Casablanca", CalculationMethod.MOROCCO);
        PrayerTimes ramadanCasa = calculator.calculate(
                LocalDate.of(2026, 3, 1), casaCfg, morocco, HighLatitudeRule.NONE, true, 90, null);
        assertEquals(90, ChronoUnit.MINUTES.between(ramadanCasa.maghrib(), ramadanCasa.isha()));
        assertTrue(ramadanCasa.dhuhr().getHour() == 12, "Pendant Ramadan au Maroc (GMT+0), Dhuhr est autour de 12h40");

        // Mode horaire fixe prioritaire + arrondi iqama aux 5 minutes
        FixedScheduleEntry fixed = new FixedScheduleEntry(
                date, LocalTime.of(4, 30), LocalTime.of(6, 15), LocalTime.of(13, 21),
                LocalTime.of(17, 2), LocalTime.of(20, 22), LocalTime.of(21, 50), "Habous");
        PrayerTimes fromFixed = calculator.calculate(date, casaCfg, morocco, HighLatitudeRule.NONE, false, 0, fixed);
        assertEquals(LocalTime.of(4, 30), fromFixed.fajr());

        IqamaService iqamaService = new IqamaService(new IqamaRuleDao(manager), new AuditService(new AuditLogDao(manager)));
        assertEquals(LocalTime.of(13, 25), iqamaService.roundUpTo5Minutes(LocalTime.of(13, 22)));
        assertEquals(LocalTime.of(13, 25), iqamaService.roundUpTo5Minutes(LocalTime.of(13, 25)));
    }

    private MosqueConfig configFor(double lat, double lon, String tz, CalculationMethod method) {
        return new MosqueConfig(
                "Mosquee Test", "Test", lat, lon, ZoneId.of(tz), method,
                19.0, 17.0, AsrMethod.STANDARD, Map.of(),
                0, 5, 180, 10, "default.wav", 80, true, true,  // iqamaBeep (NOUVEAU)
                85,    // iqamaVolume (NOUVEAU)
                ScreenOrientation.HORIZONTAL, ThemeType.DARK_EMERALD, "", 15, 1
        );
    }

    private void assertChronologicalOrder(PrayerTimes pt, String label) {
        assertTrue(pt.fajr().isBefore(pt.chourouq()), label + ": Fajr < Chourouq");
        assertTrue(pt.chourouq().isBefore(pt.dhuhr()), label + ": Chourouq < Dhuhr");
        assertTrue(pt.dhuhr().isBefore(pt.asr()), label + ": Dhuhr < Asr");
        // En haute latitude, Maghrib et Isha peuvent tomber apres minuit :
        // on compte les minutes ecoulees depuis Dhuhr.
        java.util.function.ToIntFunction<LocalTime> depuisDhuhr =
                t -> (t.toSecondOfDay() / 60 - pt.dhuhr().toSecondOfDay() / 60 + 1440) % 1440;
        assertTrue(depuisDhuhr.applyAsInt(pt.asr()) < depuisDhuhr.applyAsInt(pt.maghrib()), label + ": Asr < Maghrib");
        assertTrue(depuisDhuhr.applyAsInt(pt.maghrib()) <= depuisDhuhr.applyAsInt(pt.isha()), label + ": Maghrib <= Isha");
    }

    private void assertWithinOneMinute(LocalTime expected, LocalTime actual, String label) {
        long diff = Math.abs(ChronoUnit.MINUTES.between(expected, actual));
        assertTrue(diff <= 1, label + " attendu ~" + expected + " mais obtenu " + actual + " (ecart=" + diff + " min)");
    }
}
