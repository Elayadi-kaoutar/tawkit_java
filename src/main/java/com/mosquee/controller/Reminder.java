package com.mosquee.controller;

import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerTimes;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Une ligne de rappels.txt, par exemple 15.BEFORE.FAJR.(message). */
record Reminder(int minutes, boolean before, PrayerName prayer, String message) {

    private static final Pattern LINE = Pattern.compile(
            "(\\d{1,4})\\.(BEFORE|AFTER)\\.(FAJR|SHRQ|DOHR|ASSR|MGRB|ISHA)\\.\\((.*)\\)");
    private static final Map<String, PrayerName> KEYS = Map.of(
            "FAJR", PrayerName.FAJR, "SHRQ", PrayerName.CHOUROUQ, "DOHR", PrayerName.DHUHR,
            "ASSR", PrayerName.ASR, "MGRB", PrayerName.MAGHRIB, "ISHA", PrayerName.ISHA);

    static Optional<Reminder> parse(String line) {
        // Le Bloc-notes de Windows peut ajouter un marqueur BOM en tete de fichier.
        Matcher m = LINE.matcher(line.replace("\uFEFF", "").trim());
        if (!m.matches()) {
            return Optional.empty();
        }
        return Optional.of(new Reminder(Integer.parseInt(m.group(1)), m.group(2).equals("BEFORE"),
                KEYS.get(m.group(3)), m.group(4)));
    }

    LocalTime timeFor(PrayerTimes prayers) {
        return prayers.getTime(prayer).truncatedTo(ChronoUnit.MINUTES)
                .plusMinutes(before ? -minutes : minutes);
    }
}
