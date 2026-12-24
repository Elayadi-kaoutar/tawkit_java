package com.mosquee.service;

import com.mosquee.model.MosqueConfig;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerTimes;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AladhanSyncService {

    /** Recupere le corps d'une reponse HTTP ; remplace par un faux dans les tests. */
    @FunctionalInterface
    interface Fetcher {
        String get(String url) throws Exception;
    }

    private final PrayerTimeCalculator localCalculator;
    private final Fetcher fetcher;

    public AladhanSyncService(PrayerTimeCalculator localCalculator) {
        this(localCalculator, AladhanSyncService::httpGet);
    }

    AladhanSyncService(PrayerTimeCalculator localCalculator, Fetcher fetcher) {
        this.localCalculator = localCalculator;
        this.fetcher = fetcher;
    }

    private static String httpGet(String url) throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .header("User-Agent", "MosqueDisplayJava/1.0")
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        return response.body();
    }

    public Map<PrayerName, Integer> fetchCalculatedOffsets(
            double lat, double lon, String timezoneId, MosqueConfig baseConfig) throws Exception {

        ZoneId zone = ZoneId.of(timezoneId);
        LocalDate today = LocalDate.now(zone);
        String dateStr = today.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

        // Methode 21 = Maroc (Ministere des Habous), 3 = MWL
        int apiMethod = "Africa/Casablanca".equalsIgnoreCase(timezoneId) ? 21 : 3;

        String sub = "api";
        String domain = "aladhan.com";
        String host = "https://" + sub + "." + domain + "/v1/timings/";
        String url = String.format(Locale.US,
                "%s%s?latitude=%.6f&longitude=%.6f&method=%d&timezonestring=%s",
                host, dateStr, lat, lon, apiMethod, timezoneId);

        System.out.println("[API ALADHAN] Requete vers : " + url);

        String json = fetcher.get(url);
        Map<PrayerName, LocalTime> apiTimes = parseTimingsFromJson(json);

        MosqueConfig zeroOffsetCfg = new MosqueConfig(
                baseConfig.mosqueName(), baseConfig.city(), lat, lon,
                zone, baseConfig.calculationMethod(),
                baseConfig.customFajrAngle(), baseConfig.customIshaAngle(),
                baseConfig.asrMethod(), Map.of(), baseConfig.hijriAdjustmentDays(),
                baseConfig.preAdhanMinutes(), baseConfig.adhanDurationSeconds(),
                baseConfig.prayerDimMinutes(), baseConfig.adhanFile(),
                baseConfig.audioVolume(), baseConfig.preAdhanBeep(),
                baseConfig.iqamaBeep(), baseConfig.iqamaVolume(),
                baseConfig.orientation(), baseConfig.theme(),
                baseConfig.backgroundImage(), baseConfig.contentRotationSeconds(),
                baseConfig.schemaVersion());
        PrayerTimes localTimes = localCalculator.calculate(today, zeroOffsetCfg);

        Map<PrayerName, Integer> syncedOffsets = new EnumMap<>(PrayerName.class);
        syncedOffsets.put(PrayerName.FAJR,
                clampOffset(ChronoUnit.MINUTES.between(localTimes.fajr(), apiTimes.get(PrayerName.FAJR))));
        syncedOffsets.put(PrayerName.CHOUROUQ,
                clampOffset(ChronoUnit.MINUTES.between(localTimes.chourouq(), apiTimes.get(PrayerName.CHOUROUQ))));
        syncedOffsets.put(PrayerName.DHUHR,
                clampOffset(ChronoUnit.MINUTES.between(localTimes.dhuhr(), apiTimes.get(PrayerName.DHUHR))));
        syncedOffsets.put(PrayerName.ASR,
                clampOffset(ChronoUnit.MINUTES.between(localTimes.asr(), apiTimes.get(PrayerName.ASR))));
        syncedOffsets.put(PrayerName.MAGHRIB,
                clampOffset(ChronoUnit.MINUTES.between(localTimes.maghrib(), apiTimes.get(PrayerName.MAGHRIB))));
        syncedOffsets.put(PrayerName.ISHA,
                clampOffset(ChronoUnit.MINUTES.between(localTimes.isha(), apiTimes.get(PrayerName.ISHA))));

        return syncedOffsets;
    }

    private Map<PrayerName, LocalTime> parseTimingsFromJson(String json) {
        Map<PrayerName, LocalTime> map = new EnumMap<>(PrayerName.class);
        map.put(PrayerName.FAJR, extractTime(json, "Fajr"));
        map.put(PrayerName.CHOUROUQ, extractTime(json, "Sunrise"));
        map.put(PrayerName.DHUHR, extractTime(json, "Dhuhr"));
        map.put(PrayerName.ASR, extractTime(json, "Asr"));
        map.put(PrayerName.MAGHRIB, extractTime(json, "Maghrib"));
        map.put(PrayerName.ISHA, extractTime(json, "Isha"));
        return map;
    }

    private LocalTime extractTime(String json, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*\"(\\d{2}:\\d{2})");
        Matcher m = p.matcher(json);
        if (!m.find()) {
            throw new IllegalStateException("Champ manquant dans JSON : " + key);
        }
        return LocalTime.parse(m.group(1));
    }

    private int clampOffset(long diffMinutes) {
        return (int) Math.max(-60, Math.min(60, diffMinutes));
    }
}
