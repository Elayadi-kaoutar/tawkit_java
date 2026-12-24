package com.mosquee.ui;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.*;
import com.mosquee.model.MosqueConfig;
import com.mosquee.service.*;
import com.mosquee.util.DatabaseManager;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class ClientSettingsTest {

    @Test
    void shouldKeepCoordinatesUnlessTheCityChanges() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        Path directory = Files.createTempDirectory("mosquee-client");
        DatabaseManager database = new DatabaseManager(directory.resolve("t.db").toString());
        new DatabaseInitializer(database).initialize();
        AuditService audit = new AuditService(new AuditLogDao(database));
        ConfigService config = new ConfigService(new SettingDao(database), audit);
        I18nService i18n = new I18nService(new LanguageDao(database));
        LocationService locations = new LocationService(new CountryDao(database), new CityDao(database),
                new CalculationMethodDao(database), audit);

        SwingUtilities.invokeAndWait(() -> {
            MosqueConfig before = config.loadConfig();
            ClientSettingsPanel dialog = new ClientSettingsPanel(config, locations, i18n,
                    ThemePalette.forTheme(before.theme()), () -> { }, () -> { });
            dialog.save();
            MosqueConfig same = config.loadConfig();
            assertEquals(before.latitude(), same.latitude());
            assertEquals(before.longitude(), same.longitude());
            assertEquals(before.city(), same.city());
            assertEquals(before.calculationMethod(), same.calculationMethod());

            for (int i = 0; i < dialog.countryCombo.getItemCount(); i++) {
                if ("FR".equals(dialog.countryCombo.getItemAt(i).code())) {
                    dialog.countryCombo.setSelectedIndex(i);
                }
            }
            for (int i = 0; i < dialog.cityCombo.getItemCount(); i++) {
                if ("Paris".equals(dialog.cityCombo.getItemAt(i).nameFr())) {
                    dialog.cityCombo.setSelectedIndex(i);
                }
            }
            dialog.save();
            MosqueConfig paris = config.loadConfig();
            assertEquals("Paris", paris.city());
            assertEquals("Europe/Paris", paris.zoneId().getId());
        });
    }
}
