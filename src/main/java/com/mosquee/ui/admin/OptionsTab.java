package com.mosquee.ui.admin;

import java.awt.GridBagLayout;
import static com.mosquee.ui.admin.Forms.defaultGbc;
import static com.mosquee.ui.admin.Forms.addRow;

import com.mosquee.model.LanguageInfo;
import com.mosquee.model.MosqueConfig;
import com.mosquee.model.NumeralStyle;
import com.mosquee.model.ScreenOrientation;
import com.mosquee.model.ThemeType;
import com.mosquee.service.ConfigService;
import com.mosquee.service.I18nService;
import com.mosquee.util.AudioPlayer;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Onglet audio et affichage. */
public final class OptionsTab extends JPanel {

    private final I18nService i18n;
    private final ConfigService configService;
    private final AudioPlayer audioPlayer;
    private final Runnable save;
     JComboBox<String> adhanFileCombo;
     JSlider volumeSlider;
     JCheckBox preAdhanBeepBox;
     JCheckBox iqamaBeepBox;
     JSlider iqamaVolumeSlider;
     JSpinner preAdhanMinSpinner;
     JSpinner adhanDurationSecSpinner;
     JSpinner prayerDimMinSpinner;
     JComboBox<ScreenOrientation> orientationCombo;
     JComboBox<ThemeType> themeCombo;
     JComboBox<LanguageInfo> languageCombo;
     JComboBox<NumeralStyle> numeralCombo;
     JCheckBox format12hBox;
     JCheckBox darkModeBox;
     JTextField backgroundField;
     JSpinner rotationSecSpinner;

    public OptionsTab(I18nService i18n, ConfigService configService, AudioPlayer audioPlayer, Runnable save) {
        super(new GridBagLayout());
        this.i18n = i18n;
        this.configService = configService;
        this.audioPlayer = audioPlayer;
        this.save = save;
        build(configService.loadConfig());
    }

    private void build(MosqueConfig config) {
        JPanel panel = this;
        panel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        GridBagConstraints g = defaultGbc();

        adhanFileCombo = new JComboBox<>();
        adhanFileCombo.setEditable(true);
        adhanFileCombo.addItem("default.wav");
        for (String wav : audioPlayer.listAvailableWavFiles()) {
            if (!"default.wav".equals(wav)) {
                adhanFileCombo.addItem(wav);
            }
        }
        adhanFileCombo.setSelectedItem(config.adhanFile());

        volumeSlider = new JSlider(0, 100, config.audioVolume());
        volumeSlider.setMajorTickSpacing(25);
        volumeSlider.setPaintTicks(true);
        volumeSlider.setPaintLabels(true);

        preAdhanBeepBox = new JCheckBox(i18n.t("admin.opt.beep_pre"), config.preAdhanBeep());
        iqamaBeepBox = new JCheckBox(i18n.t("admin.opt.beep_iqama"), config.iqamaBeep());
        iqamaVolumeSlider = new JSlider(0, 100, config.iqamaVolume());
        iqamaVolumeSlider.setMajorTickSpacing(25);
        iqamaVolumeSlider.setPaintTicks(true);
        iqamaVolumeSlider.setPaintLabels(true);

        preAdhanMinSpinner = new JSpinner(new SpinnerNumberModel(config.preAdhanMinutes(), 0, 60, 1));
        adhanDurationSecSpinner = new JSpinner(new SpinnerNumberModel(config.adhanDurationSeconds(), 10, 600, 10));
        prayerDimMinSpinner = new JSpinner(new SpinnerNumberModel(config.prayerDimMinutes(), 1, 60, 1));
        orientationCombo = new JComboBox<>(ScreenOrientation.values());
        orientationCombo.setSelectedItem(config.orientation());
        themeCombo = new JComboBox<>(ThemeType.values());
        themeCombo.setSelectedItem(config.theme());

        List<LanguageInfo> langs = i18n.getAvailableLanguages();
        languageCombo = new JComboBox<>(langs.toArray(new LanguageInfo[0]));
        String activeLang = configService.getLanguage();
        for (LanguageInfo li : langs) {
            if (li.code().equalsIgnoreCase(activeLang)) {
                languageCombo.setSelectedItem(li);
                break;
            }
        }
        numeralCombo = new JComboBox<>(NumeralStyle.values());
        numeralCombo.setSelectedItem(configService.getNumeralStyle());
        format12hBox = new JCheckBox("12H (AM/PM)", configService.isFormat12h());
        darkModeBox = new JCheckBox(i18n.t("admin.opt.dark"), configService.isDarkMode());

        backgroundField = new JTextField(config.backgroundImage(), 22);
        rotationSecSpinner = new JSpinner(new SpinnerNumberModel(config.contentRotationSeconds(), 3, 300, 1));

        int row = 0;
        addRow(panel, g, row++, i18n.t("admin.opt.language"), languageCombo);
        addRow(panel, g, row++, i18n.t("admin.opt.numerals"), numeralCombo);
        addRow(panel, g, row++, i18n.t("admin.opt.time_format"), format12hBox);
        addRow(panel, g, row++, i18n.t("admin.opt.dark_label"), darkModeBox);
        addRow(panel, g, row++, i18n.t("admin.opt.adhan_file"), adhanFileCombo);
        addRow(panel, g, row++, i18n.t("admin.opt.volume"), volumeSlider);
        addRow(panel, g, row++, i18n.t("admin.opt.beep_pre_label"), preAdhanBeepBox);
        addRow(panel, g, row++, i18n.t("admin.opt.beep_iqama_label"), iqamaBeepBox);
        addRow(panel, g, row++, i18n.t("admin.opt.iqama_volume"), iqamaVolumeSlider);

        JPanel testAudioPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton testAdhanBtn = new JButton(i18n.t("admin.opt.test_adhan"));
        JButton testBeepBtn = new JButton(i18n.t("admin.opt.test_beep"));
        // JButton stopAudioBtn = new JButton(i18n.t("admin.opt.stop_audio"));
        JButton testIqamaBtn = new JButton(i18n.t("admin.opt.test_iqama"));
        JButton stopAudioBtn = new JButton(i18n.t("admin.opt.stop_audio"));
        testAdhanBtn.addActionListener(e -> audioPlayer.playAdhan(
                String.valueOf(adhanFileCombo.getSelectedItem()), volumeSlider.getValue()));
        testBeepBtn.addActionListener(e -> audioPlayer.playPreAdhanBeep(volumeSlider.getValue()));
        testIqamaBtn.addActionListener(e -> audioPlayer.startIqamaBeepLoop(iqamaVolumeSlider.getValue()));
        stopAudioBtn.addActionListener(e -> audioPlayer.stop());
        testAudioPanel.add(testAdhanBtn);
        testAudioPanel.add(testBeepBtn);
        testAudioPanel.add(testIqamaBtn);
        testAudioPanel.add(stopAudioBtn);
        addRow(panel, g, row++, i18n.t("admin.opt.test_label"), testAudioPanel);

        addRow(panel, g, row++, i18n.t("admin.opt.pre_adhan_min"), preAdhanMinSpinner);
        addRow(panel, g, row++, i18n.t("admin.opt.adhan_sec"), adhanDurationSecSpinner);
        addRow(panel, g, row++, i18n.t("admin.opt.dim_min"), prayerDimMinSpinner);
        addRow(panel, g, row++, i18n.t("admin.opt.orientation"), orientationCombo);
        addRow(panel, g, row++, i18n.t("admin.opt.theme"), themeCombo);

        JPanel bgPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        bgPanel.add(backgroundField);
        JButton browseBgBtn = new JButton(i18n.t("btn.browse"));
        browseBgBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter(i18n.t("admin.opt.images"), "png", "jpg", "jpeg"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                backgroundField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        JButton clearBgBtn = new JButton(i18n.t("btn.clear"));
        clearBgBtn.addActionListener(e -> backgroundField.setText(""));
        bgPanel.add(browseBgBtn);
        bgPanel.add(clearBgBtn);
        addRow(panel, g, row++, i18n.t("admin.opt.background"), bgPanel);

        addRow(panel, g, row++, i18n.t("admin.opt.rotation"), rotationSecSpinner);

        JButton saveBtn = new JButton(i18n.t("admin.opt.save"));
        saveBtn.addActionListener(e -> save.run());
        g.gridx = 0;
        g.gridy = row;
        g.gridwidth = 2;
        g.anchor = GridBagConstraints.EAST;
        panel.add(saveBtn, g);
    }
}
