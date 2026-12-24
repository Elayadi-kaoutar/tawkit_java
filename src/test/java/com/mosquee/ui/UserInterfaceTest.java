package com.mosquee.ui;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.*;
import com.mosquee.service.*;
import com.mosquee.ui.display.HeaderPanel;
import com.mosquee.util.AudioPlayer;
import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** Test de fumee : les fenetres se construisent. Ignore sans affichage graphique. */
class UserInterfaceTest {

    @Test
    void shouldFormatHemispheresAndFindTheCountry() throws Exception {
        assertEquals("34.0300° N, 5.0000° W", HeaderPanel.formatCoordinates(34.03, -5));
        DatabaseManager database = database();
        LocationService locations = new LocationService(new CountryDao(database), new CityDao(database),
                new CalculationMethodDao(database), new AuditService(new AuditLogDao(database)));
        assertEquals("MA", locations.findCountryFor("Fès", 34.03, -5.0).orElseThrow().code());
        assertEquals("FR", locations.findCountryFor("Paris", 48.85, 2.35).orElseThrow().code());
        assertTrue(locations.findCountryFor("Inconnue", 0, -140).isEmpty());
    }

    @Test
    void shouldBuildTheDisplayAndEveryAdminTab() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        DatabaseManager database = database();
        AuditService audit = new AuditService(new AuditLogDao(database));
        SettingDao settings = new SettingDao(database);
        settings.upsertAll(Map.of("ui.language", "en"));
        ConfigService config = new ConfigService(settings, audit);
        I18nService i18n = new I18nService(new LanguageDao(database));
        i18n.setLanguage("en");
        PrayerTimeCalculator calculator = new PrayerTimeCalculator();
        IqamaService iqama = new IqamaService(new IqamaRuleDao(database), audit);
        CalculationMethodDao methods = new CalculationMethodDao(database);
        PrayerScheduler scheduler = new PrayerScheduler(config, calculator, iqama, methods,
                new FixedPrayerScheduleDao(database), Clock.systemUTC());
        ContentItemDao contents = new ContentItemDao(database);
        AnnouncementDao announcements = new AnnouncementDao(database);
        ContentService content = new ContentService(contents, announcements, new HijriService(), audit);
        AuthService auth = new AuthService(new AdminDao(database), audit);
        ConfigExportService export = new ConfigExportService(
                settings, new IqamaRuleDao(database), contents, announcements, audit);
        LocationService locations = new LocationService(
                new CountryDao(database), new CityDao(database), methods, audit);
        AudioPlayer audio = new AudioPlayer();

        SwingUtilities.invokeAndWait(() -> {
            MosqueDisplayFrame frame = new MosqueDisplayFrame(config, scheduler, new HijriService(), content,
                    iqama, calculator, auth, export, audit, audio, i18n, locations);
            AdminPanelDialog dialog = new AdminPanelDialog(frame, "admin", config, iqama, calculator,
                    content, auth, export, audit, audio, i18n, locations, () -> { });
            JTabbedPane tabs = all(dialog.getContentPane(), JTabbedPane.class).get(0);
            assertEquals(7, tabs.getTabCount());
            assertTrue(all(tabs, JButton.class).stream()
                    .anyMatch(b -> "Save these settings".equals(b.getText())));
            assertTrue(all(frame.getContentPane(), JLabel.class).stream()
                    .anyMatch(l -> l.getText().startsWith("Morocco")));
            dialog.dispose();
            frame.dispose();
        });
    }

    private static DatabaseManager database() throws Exception {
        Path directory = Files.createTempDirectory("mosquee-ui");
        DatabaseManager database = new DatabaseManager(directory.resolve("t.db").toString());
        new DatabaseInitializer(database).initialize();
        return database;
    }

    private static <T> List<T> all(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container container) {
                found.addAll(all(container, type));
            }
        }
        return found;
    }
}
