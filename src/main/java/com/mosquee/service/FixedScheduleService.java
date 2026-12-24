package com.mosquee.service;

import com.mosquee.dao.FixedPrayerScheduleDao;
import com.mosquee.model.FixedScheduleEntry;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Gere l'import et la consultation d'horaires fixes annuels (CSV fourni par une autorite locale).
 * Format attendu : date(YYYY-MM-DD),fajr(HH:mm),chourouq,dhuhr,asr,maghrib,isha
 */
public class FixedScheduleService {

    private final FixedPrayerScheduleDao scheduleDao;
    private final AuditService auditService;

    public FixedScheduleService(FixedPrayerScheduleDao scheduleDao, AuditService auditService) {
        this.scheduleDao = scheduleDao;
        this.auditService = auditService;
    }

    public Optional<FixedScheduleEntry> findForDate(LocalDate date) {
        return scheduleDao.findByDate(date);
    }

    public int countEntries() {
        return scheduleDao.countAll();
    }

    public int importFromCsv(InputStream inputStream, String sourceLabel, String actor) throws IOException {
        List<FixedScheduleEntry> entries = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                String sep = trimmed.contains(";") ? ";" : ",";
                String[] cols = trimmed.split(sep, -1);
                if (cols.length < 7) {
                    continue;
                }
                if ("date".equalsIgnoreCase(cols[0].trim()) || "schedule_date".equalsIgnoreCase(cols[0].trim())) {
                    continue;
                }
                try {
                    FixedScheduleEntry entry = new FixedScheduleEntry(
                            LocalDate.parse(cols[0].trim()),
                            LocalTime.parse(cols[1].trim()),
                            LocalTime.parse(cols[2].trim()),
                            LocalTime.parse(cols[3].trim()),
                            LocalTime.parse(cols[4].trim()),
                            LocalTime.parse(cols[5].trim()),
                            LocalTime.parse(cols[6].trim()),
                            sourceLabel
                    );
                    entries.add(entry);
                } catch (Exception ignored) {
                    // Ignore les lignes mal formees sans bloquer le reste du fichier.
                }
            }
        }
        int saved = scheduleDao.upsertBatch(entries);
        if (saved > 0) {
            auditService.log(actor, "IMPORT_FIXED_SCHEDULE", "fixed_prayer_schedule", sourceLabel, null, saved + " jours");
        }
        return saved;
    }

    public void clearAll(String actor) {
        scheduleDao.deleteAll();
        auditService.log(actor, "CLEAR_FIXED_SCHEDULE", "fixed_prayer_schedule", null, null, "cleared");
    }
}
