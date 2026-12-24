package com.mosquee.ui.admin;

import com.mosquee.model.AsrMethod;
import com.mosquee.model.CalculationMethod;
import com.mosquee.model.LanguageInfo;
import com.mosquee.model.MosqueConfig;
import com.mosquee.model.NumeralStyle;
import com.mosquee.model.PrayerName;
import com.mosquee.model.ScreenOrientation;
import com.mosquee.model.ThemeType;
import com.mosquee.service.ConfigService;
import com.mosquee.service.I18nService;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;

/** Relit les champs des deux onglets de reglages et les enregistre. */
public final class SettingsSaver {

    private SettingsSaver() {
    }

    public static void save(java.awt.Component parent, I18nService i18n, ConfigService configService, String actor,
            LocationTab place, OptionsTab options, Runnable onSaved) {
        try {
            MosqueConfig current = configService.loadConfig();
            Map<PrayerName, Integer> offsets = new EnumMap<>(PrayerName.class);
            for (Map.Entry<PrayerName, JSpinner> entry : place.offsetSpinners.entrySet()) {
                offsets.put(entry.getKey(), (Integer) entry.getValue().getValue());
            }

            MosqueConfig updated = new MosqueConfig(
                    place.mosqueNameField.getText(),
                    place.cityField.getText(),
                    Double.parseDouble(place.latField.getText().trim().replace(',', '.')),
                    Double.parseDouble(place.lonField.getText().trim().replace(',', '.')),
                    ZoneId.of(String.valueOf(place.timezoneCombo.getSelectedItem())),
                    (CalculationMethod) place.methodCombo.getSelectedItem(),
                    Double.parseDouble(place.customFajrField.getText().trim().replace(',', '.')),
                    Double.parseDouble(place.customIshaField.getText().trim().replace(',', '.')),
                    (AsrMethod) place.asrCombo.getSelectedItem(),
                    offsets,
                    (Integer) place.hijriAdjustSpinner.getValue(),
                    (Integer) options.preAdhanMinSpinner.getValue(),
                    (Integer) options.adhanDurationSecSpinner.getValue(),
                    (Integer) options.prayerDimMinSpinner.getValue(),
                    String.valueOf(options.adhanFileCombo.getSelectedItem()),
                    options.volumeSlider.getValue(),
                    options.preAdhanBeepBox.isSelected(),
                    options.iqamaBeepBox.isSelected(), options.iqamaVolumeSlider.getValue(),
                    (ScreenOrientation) options.orientationCombo.getSelectedItem(),
                    (ThemeType) options.themeCombo.getSelectedItem(),
                    options.backgroundField.getText(),
                    (Integer) options.rotationSecSpinner.getValue(),
                    current.schemaVersion());

            configService.saveConfig(updated, actor);
            Map<String, String> uiSettings = new LinkedHashMap<>();
            if (options.languageCombo.getSelectedItem() instanceof LanguageInfo li) {
                uiSettings.put("ui.language", li.code());
            }
            if (options.numeralCombo.getSelectedItem() instanceof NumeralStyle ns) {
                uiSettings.put("ui.numeral_style", ns.name());
            }
            uiSettings.put("ui.time_format", options.format12hBox.isSelected() ? "12H" : "24H");
            uiSettings.put("ui.dark_mode", Boolean.toString(options.darkModeBox.isSelected()));
            configService.saveSettings(uiSettings, actor);
            onSaved.run();
            JOptionPane.showMessageDialog(parent, i18n.t("admin.saved_ok"));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, i18n.t("admin.input_error") + ex.getMessage(),
                    i18n.t("admin.error"), JOptionPane.ERROR_MESSAGE);
        }
    }
}
