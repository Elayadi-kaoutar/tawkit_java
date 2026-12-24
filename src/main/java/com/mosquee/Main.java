package com.mosquee;

import com.mosquee.config.DatabaseInitializer;
import com.mosquee.dao.AdminDao;
import com.mosquee.dao.AnnouncementDao;
import com.mosquee.dao.AuditLogDao;
import com.mosquee.dao.CalculationMethodDao;
import com.mosquee.dao.CityDao;
import com.mosquee.dao.ContentItemDao;
import com.mosquee.dao.CountryDao;

import com.mosquee.dao.FixedPrayerScheduleDao;
import com.mosquee.dao.IqamaRuleDao;
import com.mosquee.dao.LanguageDao;
import com.mosquee.dao.SettingDao;
import com.mosquee.service.LocationService;
import com.mosquee.service.AuditService;
import com.mosquee.service.AuthService;
import com.mosquee.service.ConfigExportService;
import com.mosquee.service.ConfigService;
import com.mosquee.service.ContentService;
import com.mosquee.service.HijriService;
import com.mosquee.service.I18nService;
import com.mosquee.service.IqamaService;
import com.mosquee.service.PrayerScheduler;
import com.mosquee.service.PrayerTimeCalculator;
import com.mosquee.ui.FirstRunSetupDialog;
import com.mosquee.ui.MosqueDisplayFrame;
import com.mosquee.util.AppPaths;
import com.mosquee.util.AudioPlayer;
import com.mosquee.util.DatabaseManager;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import java.time.Clock;

/**
 * Point d'entree de l'application Ecran de Mosquee.
 * Assemble les couches (DAO -> Services -> UI Swing) et lance l'ecran
 * d'affichage.
 */
public class Main {

    private static final String DEFAULT_DB_PATH = "mosquee.db";

    public static void main(String[] args) {
        System.setProperty("java.net.preferIPv4Stack", "true");
        System.setProperty("java.net.useSystemProxies", "true");
        DatabaseManager databaseManager = new DatabaseManager(AppPaths.resolve(DEFAULT_DB_PATH).toString());
        new DatabaseInitializer(databaseManager).initialize();

        AdminDao adminDao = new AdminDao(databaseManager);
        SettingDao settingDao = new SettingDao(databaseManager);
        IqamaRuleDao iqamaRuleDao = new IqamaRuleDao(databaseManager);
        ContentItemDao contentItemDao = new ContentItemDao(databaseManager);
        AnnouncementDao announcementDao = new AnnouncementDao(databaseManager);
        AuditLogDao auditLogDao = new AuditLogDao(databaseManager);
        LanguageDao languageDao = new LanguageDao(databaseManager);
        CalculationMethodDao methodDao = new CalculationMethodDao(databaseManager);
        FixedPrayerScheduleDao fixedScheduleDao = new FixedPrayerScheduleDao(databaseManager);

        AuditService auditService = new AuditService(auditLogDao);
        ConfigService configService = new ConfigService(settingDao, auditService);
        I18nService i18nService = new I18nService(languageDao);
        i18nService.setLanguage(configService.getLanguage());
        i18nService.setNumeralStyle(configService.getNumeralStyle());

        PrayerTimeCalculator calculator = new PrayerTimeCalculator();
        IqamaService iqamaService = new IqamaService(iqamaRuleDao, auditService);
        HijriService hijriService = new HijriService();
        PrayerScheduler scheduler = new PrayerScheduler(
                configService, calculator, iqamaService, methodDao, fixedScheduleDao, Clock.systemUTC());
        ContentService contentService = new ContentService(contentItemDao, announcementDao, hijriService, auditService);
        AuthService authService = new AuthService(adminDao, auditService);
        ConfigExportService exportService = new ConfigExportService(
                settingDao, iqamaRuleDao, contentItemDao, announcementDao, auditService);
        AudioPlayer audioPlayer = new AudioPlayer();

        // ajouter county -> ville dans le adminPanelDialog
        CityDao cityDao = new CityDao(databaseManager);
        CountryDao countryDao = new CountryDao(databaseManager);
        LocationService locationService = new LocationService(countryDao, cityDao, methodDao, auditService);
        SwingUtilities.invokeLater(() -> {
            installLookAndFeel();

            MosqueDisplayFrame frame = new MosqueDisplayFrame(
                    configService,
                    scheduler,
                    hijriService,
                    contentService,
                    iqamaService,
                    calculator,
                    authService,
                    exportService,
                    auditService,
                    audioPlayer,
                    i18nService,
                    locationService);
            frame.setVisible(true);
            new com.mosquee.controller.IqamaMicController(scheduler).start();
            new com.mosquee.controller.ReminderController(scheduler, frame).start();

            // Premier lancement : oblige la creation du mot de passe de l'administrateur
            // unique.
            if (!authService.isAdminConfigured()) {
                FirstRunSetupDialog setupDialog = new FirstRunSetupDialog(frame, authService, i18nService);
                setupDialog.setVisible(true);
                if (!setupDialog.isCompleted()) {
                    JOptionPane.showMessageDialog(frame,
                            i18nService.t("setup.welcome"),
                            i18nService.t("admin.error"), JOptionPane.INFORMATION_MESSAGE);
                    System.exit(0);
                }
            }
        });
    }

    private static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Repli automatique sur le LookAndFeel Swing par defaut.
        }
    }
}
