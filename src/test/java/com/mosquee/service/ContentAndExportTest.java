package com.mosquee.service;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.AnnouncementDao;
import com.mosquee.dao.AuditLogDao;
import com.mosquee.dao.ContentItemDao;
import com.mosquee.dao.IqamaRuleDao;
import com.mosquee.dao.SettingDao;
import com.mosquee.model.Announcement;
import com.mosquee.model.ContentCategory;
import com.mosquee.model.ContentItem;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerState;
import com.mosquee.model.PrayerTimes;
import com.mosquee.model.SchedulerSnapshot;
import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentAndExportTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldPrioritizeAnnouncementsAndPostPrayerAdhkarAndImportTanzil() throws IOException {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("content.db").toString());
        new DatabaseInitializer(manager).initialize();

        ContentItemDao contentDao = new ContentItemDao(manager);
        AnnouncementDao announcementDao = new AnnouncementDao(manager);
        AuditService auditService = new AuditService(new AuditLogDao(manager));
        ContentService contentService = new ContentService(contentDao, announcementDao, new HijriService(), auditService);

        String sampleTanzil = """
                # Source test format Tanzil
                1|1|بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ
                1|2|الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ
                """;
        int imported = contentService.importQuranFromTanzil(
                new ByteArrayInputStream(sampleTanzil.getBytes(StandardCharsets.UTF_8)),
                "Tanzil", 10, "admin"
        );
        assertEquals(2, imported);

        LocalDate today = LocalDate.of(2026, 11, 27); // Vendredi
        PrayerTimes prayers = new PrayerTimes(today,
                LocalTime.of(6, 15), LocalTime.of(7, 45), LocalTime.of(13, 10),
                LocalTime.of(16, 0), LocalTime.of(18, 25), LocalTime.of(19, 45));

        SchedulerSnapshot normalSnap = new SchedulerSnapshot(
                PrayerState.ATTENTE,
                ZonedDateTime.of(today, LocalTime.of(11, 0), ZoneId.of("Africa/Casablanca")),
                prayers, LocalTime.of(6, 16), Map.of(), null, PrayerName.DHUHR,
                7800, 9000, 7800, true, false
        );

        // Tour pair : priorite a l'annonce active par defaut.
        ContentService.BannerDisplay first = contentService.nextBannerItem(normalSnap, 0);
        assertTrue(first.announcement());

        // Pendant la fenetre apres priere : priorite aux adhkar d'apres-priere.
        SchedulerSnapshot postPrayerSnap = new SchedulerSnapshot(
                PrayerState.PRIERE_EN_COURS,
                ZonedDateTime.of(today, LocalTime.of(16, 20), ZoneId.of("Africa/Casablanca")),
                prayers, LocalTime.of(6, 16), Map.of(), PrayerName.ASR, PrayerName.MAGHRIB,
                7500, 0, 300, true, true
        );
        ContentService.BannerDisplay second = contentService.nextBannerItem(postPrayerSnap, 0);
        assertEquals(ContentCategory.ADHKAR_APRES_PRIERE.getDisplayName(), second.badge());
    }

    @Test
    void shouldExportAndImportVersionedConfigurationJson() throws IOException {
        DatabaseManager sourceDb = new DatabaseManager(tempDir.resolve("source.db").toString());
        new DatabaseInitializer(sourceDb).initialize();
        SettingDao srcSettings = new SettingDao(sourceDb);
        srcSettings.upsert("mosque.city", "Rabat", null);

        ConfigExportService exporter = new ConfigExportService(
                srcSettings,
                new IqamaRuleDao(sourceDb),
                new ContentItemDao(sourceDb),
                new AnnouncementDao(sourceDb),
                new AuditService(new AuditLogDao(sourceDb))
        );
        Path exportFile = tempDir.resolve("export-v1.json");
        exporter.exportToFile(exportFile, "admin");

        // Import dans une base neuve configuree differemment.
        DatabaseManager targetDb = new DatabaseManager(tempDir.resolve("target.db").toString());
        new DatabaseInitializer(targetDb).initialize();
        SettingDao dstSettings = new SettingDao(targetDb);
        assertNotEquals("Rabat", dstSettings.findByKey("mosque.city").orElse(""));

        ConfigExportService importer = new ConfigExportService(
                dstSettings,
                new IqamaRuleDao(targetDb),
                new ContentItemDao(targetDb),
                new AnnouncementDao(targetDb),
                new AuditService(new AuditLogDao(targetDb))
        );
        importer.importFromFile(exportFile, "admin");
        assertEquals("Rabat", dstSettings.findByKey("mosque.city").orElse(""));

        // Verifie que les annonces ont aussi ete restaurees.
        assertTrue(new AnnouncementDao(targetDb).findAll().stream()
                .map(Announcement::title)
                .anyMatch(t -> t.contains("Bienvenue")));
        assertTrue(new ContentItemDao(targetDb).findAll().stream()
                .map(ContentItem::sourceRef)
                .anyMatch(s -> s.contains("Muslim")));
    }
}
