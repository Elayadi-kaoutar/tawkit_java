package com.mosquee.service;

import com.mosquee.model.AsrMethod;
import com.mosquee.model.CalculationMethod;
import com.mosquee.model.CalculationMethodRule;
import com.mosquee.model.FixedScheduleEntry;
import com.mosquee.model.HighLatitudeRule;
import com.mosquee.model.MosqueConfig;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerTimes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Map;

/**
 * Calcule les 6 horaires de priere par astronomie solaire (declinaison, equation du temps, angle horaire).
 * Supporte toutes les methodes parametrees en SQLite, les hautes latitudes, le mode Ramadan et les horaires fixes.
 */
public class PrayerTimeCalculator {

    // Depression standard pour le lever/coucher du soleil : 0.50 deg (refraction) + 0.33 deg (demi-diametre solaire).
    private static final double SUNRISE_SUNSET_ANGLE = 0.833;

    /**
     * Calcule les horaires a partir d'une MosqueConfig simple (sans regle DB externe).
     */
    public PrayerTimes calculate(LocalDate date, MosqueConfig config) {
        CalculationMethodRule rule = ruleFromEnum(config.calculationMethod(), config.customFajrAngle(),
                config.customIshaAngle(), config.asrMethod());
        return calculate(date, config, rule, HighLatitudeRule.NONE, false, 0, null);
    }

    /**
     * Calcule les horaires complets avec methode DB, regle hautes latitudes, mode Ramadan et horaire fixe optionnel.
     */
    public PrayerTimes calculate(
            LocalDate date,
            MosqueConfig config,
            CalculationMethodRule dbRule,
            HighLatitudeRule highLatOverride,
            boolean ramadanMode,
            int ramadanIshaPlusMin,
            FixedScheduleEntry fixedEntry
    ) {
        if (fixedEntry != null) {
            return new PrayerTimes(
                    date,
                    fixedEntry.fajr(),
                    fixedEntry.chourouq(),
                    fixedEntry.dhuhr(),
                    fixedEntry.asr(),
                    fixedEntry.maghrib(),
                    fixedEntry.isha()
            );
        }

        CalculationMethodRule effectiveRule = dbRule != null
                ? dbRule
                : ruleFromEnum(config.calculationMethod(), config.customFajrAngle(),
                        config.customIshaAngle(), config.asrMethod());

        boolean isCustom = "CUSTOM".equalsIgnoreCase(effectiveRule.code());
        double fajrAngle = isCustom ? config.customFajrAngle() : effectiveRule.fajrAngle();
        double ishaAngle = isCustom ? config.customIshaAngle() : effectiveRule.ishaAngle();
        HighLatitudeRule highLatRule = (highLatOverride != null && highLatOverride != HighLatitudeRule.NONE)
                ? highLatOverride
                : effectiveRule.highLatitudeRule();

        Integer fixedIshaAfterMaghrib = (ramadanMode && ramadanIshaPlusMin > 0)
                ? Integer.valueOf(ramadanIshaPlusMin)
                : effectiveRule.ishaFixedMinutes();

        return calculateInternal(
                config.latitude(),
                config.longitude(),
                config.zoneId(),
                date,
                fajrAngle,
                ishaAngle,
                fixedIshaAfterMaghrib,
                effectiveRule.maghribAngle(),
                config.asrMethod(),
                effectiveRule.dhuhrOffsetMin(),
                effectiveRule.maghribOffsetMin(),
                highLatRule,
                config.offsets()
        );
    }

    /**
     * Calcule les horaires a partir des parametres astronomiques explicites.
     */
    public PrayerTimes calculate(
            double latitude,
            double longitude,
            ZoneId zoneId,
            LocalDate date,
            CalculationMethod method,
            double customFajrAngle,
            double customIshaAngle,
            AsrMethod asrMethod,
            Map<PrayerName, Integer> manualOffsets
    ) {
        CalculationMethodRule rule = ruleFromEnum(method, customFajrAngle, customIshaAngle, asrMethod);
        return calculateInternal(
                latitude,
                longitude,
                zoneId,
                date,
                rule.fajrAngle(),
                rule.ishaAngle(),
                rule.ishaFixedMinutes(),
                rule.maghribAngle(),
                asrMethod,
                rule.dhuhrOffsetMin(),
                rule.maghribOffsetMin(),
                rule.highLatitudeRule(),
                manualOffsets
        );
    }

    private PrayerTimes calculateInternal(
            double latitude,
            double longitude,
            ZoneId zoneId,
            LocalDate date,
            double fajrAngle,
            double ishaAngle,
            Integer ishaFixedMinutesAfterMaghrib,
            double maghribAngle,
            AsrMethod asrMethod,
            int methodDhuhrOffsetMin,
            int methodMaghribOffsetMin,
            HighLatitudeRule highLatRule,
            Map<PrayerName, Integer> manualOffsets
    ) {
        Map<PrayerName, Integer> offsets = manualOffsets == null ? Collections.emptyMap() : manualOffsets;

        // Decalage UTC officiel de la mosquee a midi ce jour-la (gere automatiquement l'heure d'ete et Ramadan au Maroc).
        double tzHours = zoneId.getRules().getOffset(date.atTime(12, 0)).getTotalSeconds() / 3600.0;
        double jd0 = toJulianDate(date.getYear(), date.getMonthValue(), date.getDayOfMonth());

        // Passe 1 : estimations initiales
        double fajrH = sunAngleTimeOrNaN(jd0, 5.0 / 24.0, latitude, longitude, tzHours, fajrAngle, true);
        double sunriseH = sunAngleTimeClamped(jd0, 6.0 / 24.0, latitude, longitude, tzHours, SUNRISE_SUNSET_ANGLE, true);
        double dhuhrH = midDay(jd0, 12.0 / 24.0, longitude, tzHours);
        double asrH = asrTime(jd0, 15.0 / 24.0, latitude, longitude, tzHours, asrMethod.getShadowFactor());
        double sunsetH = sunAngleTimeClamped(jd0, 18.0 / 24.0, latitude, longitude, tzHours, SUNRISE_SUNSET_ANGLE, false);
        double maghribBaseH = Math.abs(maghribAngle - SUNRISE_SUNSET_ANGLE) < 0.01
                ? sunsetH
                : sunAngleTimeClamped(jd0, 18.0 / 24.0, latitude, longitude, tzHours, maghribAngle, false);
        double ishaH = ishaFixedMinutesAfterMaghrib != null
                ? maghribBaseH + (ishaFixedMinutesAfterMaghrib / 60.0)
                : sunAngleTimeOrNaN(jd0, 19.0 / 24.0, latitude, longitude, tzHours, ishaAngle, false);

        // Passe 2 : raffinement astronomique a l'instant exact de chaque priere
        if (!Double.isNaN(fajrH)) {
            fajrH = sunAngleTimeOrNaN(jd0, toUtDayFraction(fajrH, tzHours), latitude, longitude, tzHours, fajrAngle, true);
        }
        sunriseH = sunAngleTimeClamped(jd0, toUtDayFraction(sunriseH, tzHours), latitude, longitude, tzHours, SUNRISE_SUNSET_ANGLE, true);
        dhuhrH = midDay(jd0, toUtDayFraction(dhuhrH, tzHours), longitude, tzHours);
        asrH = asrTime(jd0, toUtDayFraction(asrH, tzHours), latitude, longitude, tzHours, asrMethod.getShadowFactor());
        sunsetH = sunAngleTimeClamped(jd0, toUtDayFraction(sunsetH, tzHours), latitude, longitude, tzHours, SUNRISE_SUNSET_ANGLE, false);
        maghribBaseH = Math.abs(maghribAngle - SUNRISE_SUNSET_ANGLE) < 0.01
                ? sunsetH
                : sunAngleTimeClamped(jd0, toUtDayFraction(maghribBaseH, tzHours), latitude, longitude, tzHours, maghribAngle, false);

        if (ishaFixedMinutesAfterMaghrib != null) {
            ishaH = maghribBaseH + (ishaFixedMinutesAfterMaghrib / 60.0);
        } else if (!Double.isNaN(ishaH)) {
            ishaH = sunAngleTimeOrNaN(jd0, toUtDayFraction(ishaH, tzHours), latitude, longitude, tzHours, ishaAngle, false);
        }

        // Gestion des hautes latitudes (ex: Londres, Stockholm, Oslo, Reykjavik en ete)
        double nightHours = Math.max(0.5, 24.0 - (sunsetH - sunriseH));
        fajrH = applyHighLatitudeFajr(fajrH, sunriseH, nightHours, fajrAngle, highLatRule);
        if (ishaFixedMinutesAfterMaghrib == null) {
            ishaH = applyHighLatitudeIsha(ishaH, sunsetH, nightHours, ishaAngle, highLatRule);
        }

        return new PrayerTimes(
                date,
                toLocalTime(fajrH, offsets.getOrDefault(PrayerName.FAJR, 0)),
                toLocalTime(sunriseH, offsets.getOrDefault(PrayerName.CHOUROUQ, 0)),
                toLocalTime(dhuhrH, methodDhuhrOffsetMin + offsets.getOrDefault(PrayerName.DHUHR, 0)),
                toLocalTime(asrH, offsets.getOrDefault(PrayerName.ASR, 0)),
                toLocalTime(maghribBaseH, methodMaghribOffsetMin + offsets.getOrDefault(PrayerName.MAGHRIB, 0)),
                toLocalTime(ishaH, offsets.getOrDefault(PrayerName.ISHA, 0)
                        // Isha fixe : compte a partir du Maghrib affiche (decalages inclus)
                        + (ishaFixedMinutesAfterMaghrib != null
                                ? methodMaghribOffsetMin + offsets.getOrDefault(PrayerName.MAGHRIB, 0) : 0))
        );
    }

    private double applyHighLatitudeFajr(
            double fajrH, double sunriseH, double nightHours, double fajrAngle, HighLatitudeRule rule) {
        HighLatitudeRule effective = rule == null ? HighLatitudeRule.NONE : rule;
        if (effective == HighLatitudeRule.NONE) {
            return Double.isNaN(fajrH) ? (sunriseH - nightHours / 7.0) : fajrH;
        }
        double portion = nightPortion(effective, nightHours, fajrAngle);
        double diff = Double.isNaN(fajrH) ? Double.POSITIVE_INFINITY : (sunriseH - fajrH);
        return diff > portion ? (sunriseH - portion) : fajrH;
    }

    private double applyHighLatitudeIsha(
            double ishaH, double sunsetH, double nightHours, double ishaAngle, HighLatitudeRule rule) {
        HighLatitudeRule effective = rule == null ? HighLatitudeRule.NONE : rule;
        if (effective == HighLatitudeRule.NONE) {
            return Double.isNaN(ishaH) ? (sunsetH + nightHours / 7.0) : ishaH;
        }
        double portion = nightPortion(effective, nightHours, ishaAngle);
        double diff = Double.isNaN(ishaH) ? Double.POSITIVE_INFINITY : (ishaH - sunsetH);
        return diff > portion ? (sunsetH + portion) : ishaH;
    }

    private double nightPortion(HighLatitudeRule rule, double nightHours, double angle) {
        return switch (rule) {
            case MIDNIGHT -> nightHours / 2.0;
            case ONE_SEVENTH -> nightHours / 7.0;
            case ANGLE_BASED -> (angle / 60.0) * nightHours;
            case NONE -> nightHours / 7.0;
        };
    }

    private CalculationMethodRule ruleFromEnum(
            CalculationMethod method, double customFajrAngle, double customIshaAngle, AsrMethod asrMethod) {
        CalculationMethod m = method == null ? CalculationMethod.MOROCCO : method;
        double fajr = m == CalculationMethod.CUSTOM ? customFajrAngle : m.getDefaultFajrAngle();
        double isha = m == CalculationMethod.CUSTOM ? customIshaAngle : m.getDefaultIshaAngle();
        Integer fixedIsha = m.isIshaFixedAfterMaghrib() ? 90 : null;
        double maghribAngle = switch (m) {
            case TEHRAN -> 4.5;
            case JAFARI -> 4.0;
            default -> SUNRISE_SUNSET_ANGLE;
        };
        int dhuhrOff = m == CalculationMethod.MOROCCO ? 5 : 0;
        int maghribOff = m == CalculationMethod.MOROCCO ? 5 : 0;
        HighLatitudeRule hl = (m == CalculationMethod.ISNA || m == CalculationMethod.UOIF || m == CalculationMethod.DIYANET)
                ? HighLatitudeRule.ANGLE_BASED
                : HighLatitudeRule.NONE;
        return new CalculationMethodRule(
                m.name(), m.getDisplayName(), fajr, isha, fixedIsha, maghribAngle,
                dhuhrOff, maghribOff, asrMethod, hl
        );
    }

    private double midDay(double jd0, double dayFractionUt, double longitude, double tzHours) {
        SolarPosition sun = computeSolarPosition(jd0 + dayFractionUt);
        return 12.0 + tzHours - (longitude / 15.0) - sun.equationOfTimeHours();
    }

    private double sunAngleTimeClamped(
            double jd0, double dayFractionUt, double latitude, double longitude,
            double tzHours, double depressionAngleDeg, boolean beforeNoon) {
        SolarPosition sun = computeSolarPosition(jd0 + dayFractionUt);
        double noon = 12.0 + tzHours - (longitude / 15.0) - sun.equationOfTimeHours();

        double numerator = -sinDeg(depressionAngleDeg) - sinDeg(latitude) * sinDeg(sun.declinationDeg());
        double denominator = cosDeg(latitude) * cosDeg(sun.declinationDeg());
        double cosH = clamp(numerator / denominator, -1.0, 1.0);
        double hourAngleHours = acosDeg(cosH) / 15.0;

        return beforeNoon ? (noon - hourAngleHours) : (noon + hourAngleHours);
    }

    private double sunAngleTimeOrNaN(
            double jd0, double dayFractionUt, double latitude, double longitude,
            double tzHours, double depressionAngleDeg, boolean beforeNoon) {
        SolarPosition sun = computeSolarPosition(jd0 + dayFractionUt);
        double noon = 12.0 + tzHours - (longitude / 15.0) - sun.equationOfTimeHours();

        double numerator = -sinDeg(depressionAngleDeg) - sinDeg(latitude) * sinDeg(sun.declinationDeg());
        double denominator = cosDeg(latitude) * cosDeg(sun.declinationDeg());
        if (Math.abs(denominator) < 1e-9) {
            return Double.NaN;
        }
        double rawCosH = numerator / denominator;
        if (rawCosH < -1.0 || rawCosH > 1.0) {
            return Double.NaN;
        }
        double hourAngleHours = acosDeg(rawCosH) / 15.0;
        return beforeNoon ? (noon - hourAngleHours) : (noon + hourAngleHours);
    }

    private double asrTime(
            double jd0, double dayFractionUt, double latitude, double longitude,
            double tzHours, double shadowFactor) {
        SolarPosition sun = computeSolarPosition(jd0 + dayFractionUt);
        double noon = 12.0 + tzHours - (longitude / 15.0) - sun.equationOfTimeHours();

        double zenithDistanceAtNoon = Math.abs(latitude - sun.declinationDeg());
        double asrAltitudeDeg = atanDeg(1.0 / (shadowFactor + tanDeg(zenithDistanceAtNoon)));

        double numerator = sinDeg(asrAltitudeDeg) - sinDeg(latitude) * sinDeg(sun.declinationDeg());
        double denominator = cosDeg(latitude) * cosDeg(sun.declinationDeg());
        double cosH = clamp(numerator / denominator, -1.0, 1.0);
        double hourAngleHours = acosDeg(cosH) / 15.0;

        return noon + hourAngleHours;
    }

    private SolarPosition computeSolarPosition(double julianDate) {
        double d = julianDate - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g));
        double e = 23.439 - 0.00000036 * d;

        double declinationDeg = asinDeg(sinDeg(e) * sinDeg(l));
        double rightAscensionHours = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0;
        rightAscensionHours = fixHour(rightAscensionHours);

        double eqTimeHours = (q / 15.0) - rightAscensionHours;
        if (eqTimeHours > 12.0) {
            eqTimeHours -= 24.0;
        } else if (eqTimeHours < -12.0) {
            eqTimeHours += 24.0;
        }
        return new SolarPosition(declinationDeg, eqTimeHours);
    }

    private double toJulianDate(int year, int month, int day) {
        if (month <= 2) {
            year -= 1;
            month += 12;
        }
        int a = year / 100;
        int b = 2 - a + (a / 4);
        return Math.floor(365.25 * (year + 4716))
                + Math.floor(30.6001 * (month + 1))
                + day + b - 1524.5;
    }

    private double toUtDayFraction(double localHours, double tzHours) {
        return (localHours - tzHours) / 24.0;
    }

    private LocalTime toLocalTime(double decimalHours, int offsetMinutes) {
        long totalMinutes = Math.round(decimalHours * 60.0) + offsetMinutes;
        int normalized = (int) Math.floorMod(totalMinutes, 24 * 60);
        return LocalTime.of(normalized / 60, normalized % 60);
    }

    private double sinDeg(double deg) {
        return Math.sin(Math.toRadians(deg));
    }

    private double cosDeg(double deg) {
        return Math.cos(Math.toRadians(deg));
    }

    private double tanDeg(double deg) {
        return Math.tan(Math.toRadians(deg));
    }

    private double asinDeg(double x) {
        return Math.toDegrees(Math.asin(clamp(x, -1.0, 1.0)));
    }

    private double acosDeg(double x) {
        return Math.toDegrees(Math.acos(clamp(x, -1.0, 1.0)));
    }

    private double atanDeg(double x) {
        return Math.toDegrees(Math.atan(x));
    }

    private double atan2Deg(double y, double x) {
        return Math.toDegrees(Math.atan2(y, x));
    }

    private double fixAngle(double deg) {
        double res = deg % 360.0;
        return res < 0 ? res + 360.0 : res;
    }

    private double fixHour(double hours) {
        double res = hours % 24.0;
        return res < 0 ? res + 24.0 : res;
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private record SolarPosition(double declinationDeg, double equationOfTimeHours) {
    }
}
