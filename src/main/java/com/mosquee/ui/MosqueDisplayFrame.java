package com.mosquee.ui;

import com.mosquee.model.MosqueConfig;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerState;
import com.mosquee.model.PrayerTimes;
import com.mosquee.model.SchedulerSnapshot;
import com.mosquee.model.ScreenOrientation;
import com.mosquee.service.AuditService;
import com.mosquee.service.AuthService;
import com.mosquee.service.ConfigExportService;
import com.mosquee.service.ConfigService;
import com.mosquee.service.ContentService;
import com.mosquee.service.HijriService;
import com.mosquee.service.I18nService;
import com.mosquee.service.IqamaService;
import com.mosquee.service.LocationService;
import com.mosquee.service.PrayerScheduler;
import com.mosquee.service.PrayerTimeCalculator;
import com.mosquee.ui.display.BackgroundPanel;
import com.mosquee.ui.display.DimmingOverlay;
import com.mosquee.ui.display.HeaderPanel;
import com.mosquee.ui.display.HeroPanel;
import com.mosquee.util.AudioPlayer;
import com.mosquee.util.TimeFormatUtil;

import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLayeredPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Ecran d'affichage principal en lecture seule.
 * Se met a jour chaque seconde via javax.swing.Timer en interrogeant le
 * PrayerScheduler.
 */
public class MosqueDisplayFrame extends JFrame {

    private static final PrayerName[] DISPLAY_PRAYERS = {
            PrayerName.FAJR, PrayerName.CHOUROUQ, PrayerName.DHUHR,
            PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA
    };

    private final ConfigService configService;
    private final PrayerScheduler scheduler;
    private final HijriService hijriService;
    private final ContentService contentService;
    private final IqamaService iqamaService;
    private final PrayerTimeCalculator calculator;
    private final AuthService authService;
    private final ConfigExportService exportService;
    private final AuditService auditService;
    private final AudioPlayer audioPlayer;
    private final I18nService i18n;

    private MosqueConfig currentConfig;
    private ThemePalette palette;
    private BufferedImage backgroundImage;
    private boolean fullscreen = false;
    private boolean format12h = false;
    private int fontScale = 100;
    private boolean showHijri = true;
    private boolean showGregorian = true;

    private final JPanel rootPanel;
    private final HeaderPanel headerPanel;

    private final JLabel stateTitleLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel countdownLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel secondaryCountdownLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel hintLabel = new JLabel("", SwingConstants.TRAILING);

    private static final int SETTINGS_WIDTH = 320;

    private final SideBar sideBar = new SideBar(this::toggleClientSettings);
    private ClientSettingsPanel settingsPanel;

    private final JPanel cardsGridPanel = new JPanel();
    private final Map<PrayerName, PrayerCardPanel> prayerCards = new EnumMap<>(PrayerName.class);
    private final BannerPanel bannerPanel;
    private final DimmingOverlay dimmingOverlay = new DimmingOverlay();

    private PrayerState lastState = null;
    private Instant lastBannerRotation = Instant.EPOCH;

    private final LocationService locationService;

    public MosqueDisplayFrame(
            ConfigService configService,
            PrayerScheduler scheduler,
            HijriService hijriService,
            ContentService contentService,
            IqamaService iqamaService,
            PrayerTimeCalculator calculator,
            AuthService authService,
            ConfigExportService exportService,
            AuditService auditService,
            AudioPlayer audioPlayer,
            I18nService i18n,
            LocationService locationService) {
        super("Mosque Display");
        this.configService = configService;
        this.scheduler = scheduler;
        this.hijriService = hijriService;
        this.contentService = contentService;
        this.iqamaService = iqamaService;
        this.calculator = calculator;
        this.authService = authService;
        this.exportService = exportService;
        this.auditService = auditService;
        this.audioPlayer = audioPlayer;
        this.i18n = i18n;
        this.locationService = locationService;

        this.currentConfig = configService.loadConfig();
        this.palette = ThemePalette.forTheme(currentConfig.theme(), configService.isDarkMode());
        this.bannerPanel = new BannerPanel(palette);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1024, 680));
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        rootPanel = new BackgroundPanel(() -> palette, () -> backgroundImage);
        rootPanel.setLayout(new BorderLayout(12, 10));
        rootPanel.setBorder(BorderFactory.createEmptyBorder(18, 28, 16, 28)); // Espace confortable autour des coins
        // dores

        headerPanel = new HeaderPanel(i18n, () -> palette, () -> fontScale, this::showBlackScreen);
        // La barre laterale prend toute la hauteur ; le reste de l'ecran est a sa droite.
        JPanel screen = new JPanel(new BorderLayout(12, 10));
        screen.setOpaque(false);
        screen.add(headerPanel, BorderLayout.NORTH);
        rootPanel.add(sideBar, BorderLayout.WEST); // toujours a gauche, meme en RTL
        screen.add(buildCenterPanel(), BorderLayout.CENTER);
        screen.add(buildFooterPanel(), BorderLayout.SOUTH);
        rootPanel.add(screen, BorderLayout.CENTER);

        setContentPane(rootPanel);
        setGlassPane(dimmingOverlay);
        dimmingOverlay.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                audioPlayer.stopIqamaBeep();
            }
        });
        registerKeyShortcuts();
        applyConfiguration();
        refreshTick();
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                rebuildPrayerCardsGrid();
                cardsGridPanel.revalidate();
                cardsGridPanel.repaint();
                placeSettingsPanel();
            }
        });

        Timer timer = new Timer(1000, e -> refreshTick());
        timer.start();

    }

    private JPanel buildCenterPanel() {
        JPanel center = new JPanel(new BorderLayout(8, 6));
        center.setOpaque(false);

        HeroPanel heroPanel = new HeroPanel(() -> palette);
        heroPanel.setOpaque(false);
        heroPanel.setLayout(new BoxLayout(heroPanel, BoxLayout.Y_AXIS));
        // Ecrase legerement vers le haut (8px en haut, 16px d'air au-dessus des cartes)
        heroPanel.setBorder(BorderFactory.createEmptyBorder(8, 24, 24, 24));

        stateTitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        countdownLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        secondaryCountdownLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        heroPanel.add(stateTitleLabel);
        heroPanel.add(Box.createVerticalStrut(2));
        heroPanel.add(countdownLabel);
        heroPanel.add(Box.createVerticalStrut(1));
        heroPanel.add(secondaryCountdownLabel);

        cardsGridPanel.setOpaque(false);
        for (PrayerName p : DISPLAY_PRAYERS) {
            prayerCards.put(p, new PrayerCardPanel(p, palette));
        }

        center.add(heroPanel, BorderLayout.NORTH);
        center.add(cardsGridPanel, BorderLayout.CENTER);
        return center;
    }

    private JPanel buildFooterPanel() {
        JPanel footer = new JPanel(new BorderLayout(8, 6));
        footer.setOpaque(false);
        hintLabel.setHorizontalAlignment(SwingConstants.CENTER);
        footer.add(bannerPanel, BorderLayout.CENTER);
        footer.add(hintLabel, BorderLayout.SOUTH);
        return footer;
    }

    private void registerKeyShortcuts() {
        JComponent root = getRootPane();

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK | InputEvent.ALT_DOWN_MASK),
                "openAdmin");
        root.getActionMap().put("openAdmin", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openAdminWorkflow();
            }
        });

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0),
                "toggleFullscreen");
        root.getActionMap().put("toggleFullscreen", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleFullscreen();
            }
        });
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK), "openSettings");
        root.getActionMap().put("openSettings", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleClientSettings();
            }
        });

        // pour couper la boucle Bib d'Iqama avec la touche Échap ou Espace
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "stopAlarm");
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "stopAlarm");
        root.getActionMap().put("stopAlarm", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                audioPlayer.stopIqamaBeep();
            }
        });

    }

    private void toggleFullscreen() {
        fullscreen = !fullscreen;
        dispose();
        setUndecorated(fullscreen);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setVisible(true);
    }

    private void openAdminWorkflow() {
        LoginDialog login = new LoginDialog(this, authService, i18n);
        login.setVisible(true);
        if (!login.isAuthenticated()) {
            return;
        }
        closeClientSettings();
        String adminUser = authService.getAdmin().map(a -> a.username()).orElse("admin");
        AdminPanelDialog adminPanel = new AdminPanelDialog(
                this,
                adminUser,
                configService,
                iqamaService,
                calculator,
                contentService,
                authService,
                exportService,
                auditService,
                audioPlayer,
                i18n,
                locationService,
                this::reloadAfterSettings);
        adminPanel.setVisible(true);
    }

    /** Menu lateral des parametres, accessible sans mot de passe. */
    private void toggleClientSettings() {
        if (settingsPanel != null) {
            closeClientSettings();
            return;
        }
        settingsPanel = new ClientSettingsPanel(configService, locationService, i18n, palette,
                this::reloadAfterSettings, this::closeClientSettings);
        // Pose par-dessus l'ecran, qui garde sa mise en page.
        getLayeredPane().add(settingsPanel, JLayeredPane.PALETTE_LAYER);
        placeSettingsPanel();
        settingsPanel.languageCombo.requestFocusInWindow();
    }

    private void closeClientSettings() {
        if (settingsPanel == null) {
            return;
        }
        getLayeredPane().remove(settingsPanel);
        settingsPanel = null;
        getLayeredPane().repaint();
    }

    /** Le menu commence au bord gauche et prend toute la hauteur. */
    private void placeSettingsPanel() {
        if (settingsPanel == null) {
            return;
        }
        settingsPanel.setBounds(0, 0, SETTINGS_WIDTH, getLayeredPane().getHeight());
        settingsPanel.revalidate();
    }

    private void reloadAfterSettings() {
        scheduler.reload();
        applyConfiguration();
        lastBannerRotation = Instant.EPOCH;
        refreshTick();
    }

    private void applyConfiguration() {
        this.currentConfig = configService.loadConfig();
        i18n.setLanguage(configService.getLanguage());
        i18n.setNumeralStyle(configService.getNumeralStyle());
        this.format12h = configService.isFormat12h();
        this.fontScale = configService.getFontScale();
        this.showHijri = configService.isShowHijri();
        this.showGregorian = configService.isShowGregorian();

        boolean darkMode = configService.isDarkMode();
        this.palette = ThemePalette.forTheme(currentConfig.theme(), darkMode);
        loadBackgroundImage(currentConfig.backgroundImage());

        ComponentOrientation orientation = i18n.getComponentOrientation();
        rootPanel.applyComponentOrientation(orientation);
        headerPanel.applyComponentOrientation(orientation);

        String city = currentConfig.city();
        String country = locationService
                .findCountryFor(city, currentConfig.latitude(), currentConfig.longitude())
                .map(c -> c.localizedName(i18n.getCurrentLanguageCode()))
                .orElse("");
        String location = Stream.of(country, city).filter(part -> !part.isBlank())
                .collect(Collectors.joining(", "));
        setTitle(currentConfig.mosqueName() + (city.isBlank() ? "" : " — " + city));
        headerPanel.showLocation(location, currentConfig.mosqueName(),
                HeaderPanel.formatCoordinates(currentConfig.latitude(), currentConfig.longitude()));

        String lastSync = configService.getSetting("sync.aladhan.last", "");
        boolean synced = !lastSync.isBlank();
        headerPanel.showSyncState(synced,
                synced ? i18n.t("ui.sync.api", lastSync) : i18n.t("ui.sync.local"));

        stateTitleLabel.setFont(ThemePalette.uiFont(i18n, Font.BOLD, 19, fontScale, i18n.t("state.ATTENTE")));
        countdownLabel.setFont(ThemePalette.uiFont(i18n, Font.BOLD, 44, fontScale, "00:00:00"));
        secondaryCountdownLabel.setFont(ThemePalette.uiFont(i18n, Font.PLAIN, 16, fontScale, i18n.t("ui.iqama_in")));

        headerPanel.setDatesVisible(showGregorian, showHijri);

        // Seul le raccourci F11 est affiche ; Ctrl+Alt+A reste actif mais discret.
        hintLabel.setText(i18n.t("ui.hint.shortcuts").split("\\|")[0].trim());
        hintLabel.setFont(ThemePalette.uiFont(i18n, Font.PLAIN, 12, fontScale, hintLabel.getText()));

        sideBar.applyTheme(palette, i18n.t("client.title"));

        stateTitleLabel.setForeground(palette.accent());
        countdownLabel.setForeground(palette.textPrimary());
        secondaryCountdownLabel.setForeground(palette.textSecondary());
        hintLabel.setForeground(palette.textSecondary());

        headerPanel.applyTheme();
        rebuildPrayerCardsGrid();

        for (PrayerCardPanel card : prayerCards.values()) {
            card.applyTheme(palette);
        }
        bannerPanel.applyTheme(palette);
        rootPanel.revalidate();
        rootPanel.repaint();
    }

    /**
     * Reconstruit la grille des 6 prieres en inversant l'ordre des colonnes en mode
     * RTL
     * afin que Fajr apparaisse a droite et Isha a gauche.
     */
    private void rebuildPrayerCardsGrid() {
        cardsGridPanel.removeAll();

        int width = getWidth() > 0 ? getWidth() : 1280;
        boolean isNarrow = width < 720;
        boolean isMedium = width >= 720 && width < 1080;
        boolean isFullDesktop = width >= 1080;
        boolean vertical = currentConfig.orientation() == ScreenOrientation.VERTICAL || isMedium;
        boolean rtl = i18n.isRtl();

        headerPanel.arrange(isFullDesktop, isNarrow);

        if (isFullDesktop) {
            rootPanel.setBorder(BorderFactory.createEmptyBorder(18, 26, 16, 26));
        } else {
            rootPanel.setBorder(BorderFactory.createEmptyBorder(16, 26, 14, 26));
        }

        // 3. Ajustement des tailles de polices selon la largeur
        int titleSize = isNarrow ? 12 : 14;
        int stateSize = isNarrow ? 15 : 19;
        int countSize = isNarrow ? 30 : 44;
        int secSize = isNarrow ? 13 : 16;

        headerPanel.setMosqueFontSize(titleSize, fontScale);
        stateTitleLabel.setFont(ThemePalette.uiFont(i18n, Font.BOLD, stateSize, fontScale, stateTitleLabel.getText()));
        countdownLabel.setFont(ThemePalette.uiFont(i18n, Font.BOLD, countSize, fontScale, "00:00:00"));
        secondaryCountdownLabel.setFont(ThemePalette.uiFont(i18n, Font.PLAIN, secSize, fontScale, secondaryCountdownLabel.getText()));

        // 4. Mise a jour du mode des cartes de priere
        for (PrayerCardPanel card : prayerCards.values()) {
            card.setLayoutMode(isNarrow, !isNarrow && vertical);
        }

        if (isNarrow) {
            // Petit ecran : 6 lignes horizontales propres
            cardsGridPanel.setLayout(new GridLayout(6, 1, 4, 4));
            for (PrayerName p : DISPLAY_PRAYERS) {
                cardsGridPanel.add(prayerCards.get(p));
            }
        } else if (vertical) {
            // Ecran moyen (720px - 1080px) : grille 3x2
            cardsGridPanel.setLayout(new GridLayout(3, 2, 10, 10));
            PrayerName[] order = rtl
                    ? new PrayerName[]{PrayerName.CHOUROUQ, PrayerName.FAJR, PrayerName.ASR, PrayerName.DHUHR, PrayerName.ISHA, PrayerName.MAGHRIB}
                    : DISPLAY_PRAYERS;
            for (PrayerName p : order) {
                cardsGridPanel.add(prayerCards.get(p));
            }
        } else {
            // Grand ecran (>= 1080px) : 6 colonnes equilibrees
            cardsGridPanel.setLayout(new GridLayout(1, 6, 12, 12));
            if (rtl) {
                for (int i = DISPLAY_PRAYERS.length - 1; i >= 0; i--) {
                    cardsGridPanel.add(prayerCards.get(DISPLAY_PRAYERS[i]));
                }
            } else {
                for (PrayerName p : DISPLAY_PRAYERS) {
                    cardsGridPanel.add(prayerCards.get(p));
                }
            }
        }

        headerPanel.revalidate();
        headerPanel.repaint();
    }

    private void loadBackgroundImage(String path) {
        if (path == null || path.isBlank()) {
            backgroundImage = null;
            return;
        }
        try {
            File f = new File(path);
            backgroundImage = f.isFile() ? ImageIO.read(f) : null;
        } catch (Exception ignored) {
            backgroundImage = null;
        }
    }

    private void showBlackScreen() {
        javax.swing.JWindow black = new javax.swing.JWindow(this);
        black.getContentPane().setBackground(java.awt.Color.BLACK);
        black.setBounds(getBounds());
        black.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) { black.dispose(); }
        });
        black.setVisible(true);
    }

    private void refreshTick() {
        SchedulerSnapshot snap = scheduler.evaluateNow();
        LocalDate today = snap.currentTime().toLocalDate();

        headerPanel.setTime(snap.currentTime().toLocalTime());

        String fullGreg = TimeFormatUtil.formatGregorianDate(today, i18n);
        String dayName = fullGreg.contains(" ") ? fullGreg.substring(0, fullGreg.indexOf(' ')) : "";
        String dayCapitalized = dayName.isEmpty()
                ? ""
                : dayName.substring(0, 1).toUpperCase() + dayName.substring(1);

        if (showHijri) {
            String hijri = hijriService.formatLocalized(today, currentConfig.hijriAdjustmentDays(), i18n);
            String hijriWithDay = dayCapitalized.isEmpty() ? hijri : dayCapitalized + " " + hijri;
            headerPanel.showHijriDate(hijriWithDay);
        }
        if (showGregorian) {
            headerPanel.showGregorianDate(fullGreg);
        }

        updateHeroSection(snap);
        updatePrayerCards(snap);
        handleStateTransitions(snap);
        updateBannerIfDue(snap);
        updateDimmingOverlay(snap);
    }

    private void updateHeroSection(SchedulerSnapshot snap) {
        PrayerName target = snap.activePrayer() != null ? snap.activePrayer() : snap.nextPrayer();
        PrayerName effectiveTarget = (target == PrayerName.DHUHR && snap.friday()) ? PrayerName.JUMUAH : target;
        String targetLabel = i18n.prayerName(effectiveTarget);

        switch (snap.state()) {
            case ATTENTE -> {
                stateTitleLabel.setText(i18n.t("state.ATTENTE") + " : " + targetLabel);
                countdownLabel.setText(TimeFormatUtil.formatCountdown(snap.secondsToNextAdhan(), i18n));
                if (snap.secondsToIqama() >= 0) {
                    secondaryCountdownLabel.setText(i18n.t("ui.iqama_in") + " "
                            + TimeFormatUtil.formatCountdown(snap.secondsToIqama(), i18n));
                } else {
                    secondaryCountdownLabel.setText(i18n.t("ui.sunrise"));
                }
            }
            case AVANT_ADHAN -> {
                stateTitleLabel.setText(i18n.t("state.AVANT_ADHAN") + " — " + targetLabel);
                countdownLabel.setText(TimeFormatUtil.formatCountdown(snap.secondsToNextAdhan(), i18n));
                secondaryCountdownLabel.setText(i18n.t("ui.prepare_prayer"));
            }
            case ADHAN -> {
                stateTitleLabel.setText(i18n.t("state.ADHAN") + " — " + targetLabel);
                countdownLabel.setText(TimeFormatUtil.formatCountdown(snap.secondsToIqama(), i18n));
                secondaryCountdownLabel.setText(i18n.t("ui.iqama_in"));
            }
            case COMPTE_A_REBOURS_IQAMA -> {
                stateTitleLabel.setText(i18n.t("ui.iqama") + " — " + targetLabel);
                countdownLabel.setText(TimeFormatUtil.formatCountdown(snap.secondsToIqama(), i18n));
                secondaryCountdownLabel.setText(i18n.t("ui.align_rows"));
            }
            case PRIERE_EN_COURS -> {
                stateTitleLabel.setText(i18n.t("state.PRIERE_EN_COURS") + " — " + targetLabel);
                countdownLabel.setText(TimeFormatUtil.formatCountdown(snap.secondsRemainingInState(), i18n));
                secondaryCountdownLabel.setText(i18n.t("ui.next_prayer") + " : " + i18n.prayerName(snap.nextPrayer()));
            }
        }
        stateTitleLabel.setFont(ThemePalette.uiFont(i18n, Font.BOLD, 26, fontScale, stateTitleLabel.getText()));
        secondaryCountdownLabel
                .setFont(ThemePalette.uiFont(i18n, Font.PLAIN, 20, fontScale, secondaryCountdownLabel.getText()));
    }

    private void updatePrayerCards(SchedulerSnapshot snap) {
        PrayerTimes prayers = snap.todayPrayers();
        PrayerName highlighted = snap.activePrayer() != null ? snap.activePrayer() : snap.nextPrayer();
        for (PrayerName p : DISPLAY_PRAYERS) {
            PrayerCardPanel card = prayerCards.get(p);
            card.updateData(
                    prayers.getTime(p),
                    snap.iqamaTimes().get(p),
                    p == highlighted,
                    snap.friday(),
                    i18n,
                    format12h,
                    fontScale);
        }
    }

    private void handleStateTransitions(SchedulerSnapshot snap) {
        PrayerState newState = snap.state();
        if (newState == lastState) {
            return;
        }
        if (lastState != null) {
            if (newState == PrayerState.AVANT_ADHAN && currentConfig.preAdhanBeep()) {
                audioPlayer.playPreAdhanBeep(currentConfig.audioVolume());
            } else if (newState == PrayerState.ADHAN) {
                audioPlayer.playAdhan(currentConfig.adhanFile(), currentConfig.audioVolume());
            } else if (newState == PrayerState.PRIERE_EN_COURS) {
                lastBannerRotation = Instant.EPOCH;
                if (currentConfig.iqamaBeep()) {
                    audioPlayer.startIqamaBeepLoop(currentConfig.iqamaVolume());
                }
            } else if (lastState == PrayerState.PRIERE_EN_COURS) {
                audioPlayer.stopIqamaBeep(); // <--- SECURITE : coupe le son si la priere se termine
            }
        }
        lastState = newState;
    }

    private void updateBannerIfDue(SchedulerSnapshot snap) {
        Instant now = snap.currentTime().toInstant();
        if (lastBannerRotation.plusSeconds(currentConfig.contentRotationSeconds()).isAfter(now)) {
            return;
        }
        lastBannerRotation = now;
        bannerPanel.display(contentService.nextBannerItem(snap, currentConfig.hijriAdjustmentDays()), i18n, fontScale);
    }

    private void updateDimmingOverlay(SchedulerSnapshot snap) {
        boolean shouldDim = snap.state() == PrayerState.PRIERE_EN_COURS;
        if (shouldDim) {
            String prayerLabel = snap.activePrayer() != null ? i18n.prayerName(snap.activePrayer()) : "";
            dimmingOverlay.setInfo(
                    i18n.t("ui.prayer_dim_msg") + " — " + prayerLabel,
                    TimeFormatUtil.formatCountdown(snap.secondsRemainingInState(), i18n),
                    i18n,
                    fontScale);
        }
        if (dimmingOverlay.isVisible() != shouldDim) {
            dimmingOverlay.setVisible(shouldDim);
        }
    }

}