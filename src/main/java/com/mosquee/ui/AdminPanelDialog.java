package com.mosquee.ui;

import com.mosquee.service.AuditService;
import com.mosquee.service.AuthService;
import com.mosquee.service.ConfigExportService;
import com.mosquee.service.ConfigService;
import com.mosquee.service.ContentService;
import com.mosquee.service.I18nService;
import com.mosquee.service.IqamaService;
import com.mosquee.service.LocationService;
import com.mosquee.service.PrayerTimeCalculator;
import com.mosquee.model.MosqueConfig;
import com.mosquee.ui.admin.AboutTab;
import com.mosquee.ui.admin.AnnouncementTab;
import com.mosquee.ui.admin.ContentTab;
import com.mosquee.ui.admin.IqamaTab;
import com.mosquee.ui.admin.LocationTab;
import com.mosquee.ui.admin.OptionsTab;
import com.mosquee.ui.admin.SecurityTab;
import com.mosquee.ui.admin.SettingsSaver;
import com.mosquee.util.AudioPlayer;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/**
 * Panneau de configuration reserve a l'administrateur connecte.
 * Chaque sauvegarde declenche un rafraichissement immediat de l'ecran
 * d'affichage.
 */
public class AdminPanelDialog extends JDialog {

    private final String actor;
    private final ConfigService configService;
    private final I18nService i18n;
    private final Runnable onSettingsChanged;

    private LocationTab locationTab;
    private OptionsTab optionsTab;
    private ContentTab contentTab;
    private AnnouncementTab announcementTab;
    private SecurityTab securityTab;

    public AdminPanelDialog(
            JFrame owner,
            String actor,
            ConfigService configService,
            IqamaService iqamaService,
            PrayerTimeCalculator calculator,
            ContentService contentService,
            AuthService authService,
            ConfigExportService exportService,
            AuditService auditService,
            AudioPlayer audioPlayer,
            I18nService i18n,
            LocationService locationService,
            Runnable onSettingsChanged) {
        super(owner, i18n.t("admin.title"), true);
        this.actor = actor;
        this.configService = configService;
        this.i18n = i18n;
        this.onSettingsChanged = onSettingsChanged;

        locationTab = new LocationTab(i18n, actor, configService, calculator, locationService,
                this::saveSettings, onSettingsChanged);
        IqamaTab iqamaTab = new IqamaTab(i18n, actor, configService, iqamaService, calculator,
                this::refreshAudit, onSettingsChanged);
        contentTab = new ContentTab(i18n, actor, contentService, this::refreshAudit, onSettingsChanged);
        announcementTab = new AnnouncementTab(i18n, actor, contentService, this::refreshAudit, onSettingsChanged);
        optionsTab = new OptionsTab(i18n, configService, audioPlayer, this::saveSettings);
        securityTab = new SecurityTab(i18n, actor, authService, exportService, auditService,
                () -> {
                    contentTab.refresh();
                    announcementTab.refresh();
                },
                onSettingsChanged);

        setLayout(new BorderLayout(8, 8));
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab(i18n.t("tab.location"), locationTab);
        tabs.addTab(i18n.t("tab.prayers_iqama"), iqamaTab);
        tabs.addTab(i18n.t("tab.adhkar"), contentTab);
        tabs.addTab(i18n.t("tab.announcements"), announcementTab);
        tabs.addTab(i18n.t("tab.options"), optionsTab);
        tabs.addTab(i18n.t("tab.security"), securityTab);
        tabs.addTab(i18n.t("tab.about"), new AboutTab(i18n));

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton closeBtn = new JButton(i18n.t("admin.close"));
        closeBtn.addActionListener(e -> dispose());
        bottomBar.add(closeBtn);

        add(tabs, BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);
        applyComponentOrientation(i18n.getComponentOrientation());

        setSize(980, 700);
        setLocationRelativeTo(getOwner());
    }

    private void saveSettings() {
        SettingsSaver.save(this, i18n, configService, actor, locationTab, optionsTab, () -> {
            refreshAudit();
            onSettingsChanged.run();
        });
    }

    private void refreshAudit() {
        if (securityTab != null) {
            securityTab.refresh();
        }
    }
}
