package com.mosquee.service;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.AuditLogDao;
import com.mosquee.dao.SettingDao;
import com.mosquee.model.MosqueConfig;
import com.mosquee.model.PrayerName;
import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AladhanSyncServiceTest {

    private static final String JSON = """
            {"data":{"timings":{"Fajr":"00:00","Sunrise":"12:00","Dhuhr":"23:59",
            "Asr":"00:00","Maghrib":"23:59","Isha":"23:59"}}}""";

    @TempDir
    Path dir;
    private MosqueConfig config;

    @BeforeEach
    void setUp() {
        DatabaseManager database = new DatabaseManager(dir.resolve("t.db").toString());
        new DatabaseInitializer(database).initialize();
        config = new ConfigService(new SettingDao(database), new AuditService(new AuditLogDao(database)))
                .loadConfig();
    }

    @Test
    void shouldBuildTheRequestAndBoundTheOffsets() throws Exception {
        List<String> urls = new ArrayList<>();
        AladhanSyncService service = new AladhanSyncService(new PrayerTimeCalculator(), url -> {
            urls.add(url);
            return JSON;
        });
        var offsets = service.fetchCalculatedOffsets(34.03, -5.0, "Africa/Casablanca", config);
        service.fetchCalculatedOffsets(48.85, 2.35, "Europe/Paris", config);

        assertTrue(urls.get(0).contains("latitude=34.030000&longitude=-5.000000&method=21"));
        assertTrue(urls.get(1).contains("method=3&"));
        assertEquals(-60, offsets.get(PrayerName.FAJR));
        assertEquals(60, offsets.get(PrayerName.ISHA));
    }

    @Test
    void shouldFailWhenATimeIsMissing() {
        AladhanSyncService service = new AladhanSyncService(new PrayerTimeCalculator(), url -> "{}");
        assertThrows(IllegalStateException.class,
                () -> service.fetchCalculatedOffsets(34, -5, "Africa/Casablanca", config));
    }
}
