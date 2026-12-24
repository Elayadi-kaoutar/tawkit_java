package com.mosquee.ui.admin;

import java.awt.GridBagLayout;
import static com.mosquee.ui.admin.Forms.defaultGbc;
import static com.mosquee.ui.admin.Forms.addRow;

import com.mosquee.model.AsrMethod;
import com.mosquee.model.CalculationMethod;
import com.mosquee.model.City;
import com.mosquee.model.Country;
import com.mosquee.model.MosqueConfig;
import com.mosquee.model.PrayerName;
import com.mosquee.service.AladhanSyncService;
import com.mosquee.service.ConfigService;
import com.mosquee.service.I18nService;
import com.mosquee.service.LocationService;
import com.mosquee.service.PrayerTimeCalculator;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/** Onglet du lieu et des horaires, avec la synchronisation Aladhan. */
public final class LocationTab extends JPanel {

    private final I18nService i18n;
    private final String actor;
    private final ConfigService configService;
    private final PrayerTimeCalculator calculator;
    private final LocationService locationService;
    private final Runnable save;
    private final Runnable onChanged;
    private JComboBox<Country> countryCombo;
    private JComboBox<City> cityCombo;
    private JComboBox<MosquePreset> mosquePresetCombo;
     JTextField mosqueNameField;
     JTextField cityField;
     JTextField latField;
     JTextField lonField;
     JComboBox<String> timezoneCombo;
     JComboBox<CalculationMethod> methodCombo;
     JTextField customFajrField;
     JTextField customIshaField;
     JComboBox<AsrMethod> asrCombo;
     JSpinner hijriAdjustSpinner;
    final Map<PrayerName, JSpinner> offsetSpinners = new EnumMap<>(PrayerName.class);

    public LocationTab(I18nService i18n, String actor, ConfigService configService, PrayerTimeCalculator calculator, LocationService locationService, Runnable save, Runnable onChanged) {
        super(new GridBagLayout());
        this.i18n = i18n;
        this.actor = actor;
        this.configService = configService;
        this.calculator = calculator;
        this.locationService = locationService;
        this.save = save;
        this.onChanged = onChanged;
        build(configService.loadConfig());
    }

    private void build(MosqueConfig config) {
        JPanel panel = this;
        panel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        GridBagConstraints g = defaultGbc();

        mosqueNameField = new JTextField(config.mosqueName(), 22);
        cityField = new JTextField(config.city(), 22);
        latField = new JTextField(Double.toString(config.latitude()), 12);
        lonField = new JTextField(Double.toString(config.longitude()), 12);

        String[] zones = ZoneId.getAvailableZoneIds().stream().sorted().toArray(String[]::new);
        timezoneCombo = new JComboBox<>(zones);
        timezoneCombo.setSelectedItem(config.zoneId().getId());

        methodCombo = new JComboBox<>(CalculationMethod.values());
        methodCombo.setSelectedItem(config.calculationMethod());
        customFajrField = new JTextField(Double.toString(config.customFajrAngle()), 6);
        customIshaField = new JTextField(Double.toString(config.customIshaAngle()), 6);

        asrCombo = new JComboBox<>(AsrMethod.values());
        asrCombo.setSelectedItem(config.asrMethod());
        hijriAdjustSpinner = new JSpinner(new SpinnerNumberModel(config.hijriAdjustmentDays(), -1, 1, 1));

        javax.swing.ListCellRenderer<Object> cleanRenderer = new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, false);
                setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
                return this;
            }
        };

        List<Country> countries = locationService.findAllCountries();
        countryCombo = new JComboBox<>(countries.toArray(new Country[0]));
        countryCombo.setFocusable(false);
        countryCombo.setRenderer(cleanRenderer);

        cityCombo = new JComboBox<>();
        cityCombo.setFocusable(false);
        cityCombo.setRenderer(cleanRenderer);

        mosquePresetCombo = new JComboBox<>();
        mosquePresetCombo.setFocusable(false);
        mosquePresetCombo.setRenderer(cleanRenderer);

        countryCombo.addActionListener(e -> {
            if (countryCombo.getSelectedItem() instanceof Country selectedCountry) {
                cityCombo.removeAllItems();
                List<City> cities = locationService.findCitiesByCountry(selectedCountry.code());
                for (City c : cities) {
                    cityCombo.addItem(c);
                }
                if (selectedCountry.defaultTimezone() != null) {
                    timezoneCombo.setSelectedItem(selectedCountry.defaultTimezone());
                }
                applyCountryDefaultMethod(selectedCountry);
            }
        });

        cityCombo.addActionListener(e -> {
            if (cityCombo.getSelectedItem() instanceof City selectedCity) {
                cityField.setText(selectedCity.nameFr());
                latField.setText(Double.toString(selectedCity.latitude()));
                lonField.setText(Double.toString(selectedCity.longitude()));
                if (selectedCity.timezone() != null) {
                    timezoneCombo.setSelectedItem(selectedCity.timezone());
                }
                updateMosquePresets(selectedCity);
            }
        });

        mosquePresetCombo.addActionListener(e -> {
            if (mosquePresetCombo.getSelectedItem() instanceof MosquePreset preset) {
                if (preset.lat() != 0.0 || preset.lon() != 0.0) {
                    mosqueNameField.setText(preset.name());
                    latField.setText(Double.toString(preset.lat()));
                    lonField.setText(Double.toString(preset.lon()));
                }
            }
        });

        preselectCurrentLocation(countries, config.city());

        int row = 0;
        addRow(panel, g, row++, i18n.t("admin.loc.country"), countryCombo);
        addRow(panel, g, row++, i18n.t("admin.loc.city"), cityCombo);
        addRow(panel, g, row++, i18n.t("admin.loc.preset"), mosquePresetCombo);
        addRow(panel, g, row++, i18n.t("admin.loc.name"), mosqueNameField);
        addRow(panel, g, row++, i18n.t("admin.loc.city_shown"), cityField);
        addRow(panel, g, row++, i18n.t("admin.loc.lat"), latField);
        addRow(panel, g, row++, i18n.t("admin.loc.lon"), lonField);
        addRow(panel, g, row++, i18n.t("admin.loc.tz"), timezoneCombo);
        addRow(panel, g, row++, i18n.t("admin.loc.method"), methodCombo);
        addRow(panel, g, row++, i18n.t("admin.loc.fajr_angle"), customFajrField);
        addRow(panel, g, row++, i18n.t("admin.loc.isha_angle"), customIshaField);
        addRow(panel, g, row++, i18n.t("admin.loc.asr"), asrCombo);
        addRow(panel, g, row++, i18n.t("admin.loc.hijri"), hijriAdjustSpinner);

        JPanel offsetsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        offsetsPanel.setBorder(BorderFactory.createTitledBorder(i18n.t("admin.loc.offsets")));
        for (PrayerName p : new PrayerName[] {
                PrayerName.FAJR, PrayerName.CHOUROUQ, PrayerName.DHUHR,
                PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA }) {
            int val = config.offsets().getOrDefault(p, 0);
            JSpinner sp = new JSpinner(new SpinnerNumberModel(val, -60, 60, 1));
            offsetSpinners.put(p, sp);
            offsetsPanel.add(new JLabel(i18n.prayerName(p) + ":"));
            offsetsPanel.add(sp);
        }
        g.gridx = 0;
        g.gridy = row++;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        panel.add(offsetsPanel, g);

        JPanel bottomActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        JButton syncApiBtn = new JButton(i18n.t("admin.sync.button"));
        JButton saveBtn = new JButton(i18n.t("admin.loc.save"));

        syncApiBtn.addActionListener(e -> synchronize(syncApiBtn));

        saveBtn.addActionListener(e -> save.run());

        bottomActions.add(syncApiBtn);
        bottomActions.add(saveBtn);

        g.gridy = row;
        g.fill = GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.EAST;
        panel.add(bottomActions, g);

    }
    private void synchronize(JButton syncApiBtn) {
        syncApiBtn.setEnabled(false);
            syncApiBtn.setText(i18n.t("admin.sync.running"));
            double lat = Double.parseDouble(latField.getText().trim().replace(',', '.'));
            double lon = Double.parseDouble(lonField.getText().trim().replace(',', '.'));
            String tz = String.valueOf(timezoneCombo.getSelectedItem());

            new javax.swing.SwingWorker<Map<PrayerName, Integer>, Void>() {
                @Override
                protected Map<PrayerName, Integer> doInBackground() throws Exception {
                    AladhanSyncService syncService = new AladhanSyncService(calculator);
                    return syncService.fetchCalculatedOffsets(lat, lon, tz, configService.loadConfig());
                }

                @Override
                protected void done() {
                    syncApiBtn.setEnabled(true);
                    syncApiBtn.setText(i18n.t("admin.sync.button"));
                    try {
                        Map<PrayerName, Integer> offsets = get();
                        for (Map.Entry<PrayerName, Integer> entry : offsets.entrySet()) {
                            JSpinner sp = offsetSpinners.get(entry.getKey());
                            if (sp != null) {
                                sp.setValue(entry.getValue());
                            }
                        }
                        save.run();
                        // apres saveSettings
                        configService.saveSettings(
                                Map.of("sync.aladhan.last", java.time.LocalDate.now().toString()),
                                actor);
                        onChanged.run();
                        JOptionPane.showMessageDialog(LocationTab.this,
                                i18n.t("admin.sync.ok"),
                                i18n.t("admin.sync.ok_title"), JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        String reason = ex.getCause() != null ? ex.getCause().toString() : ex.getMessage();
                        JOptionPane.showMessageDialog(LocationTab.this,
                                i18n.t("admin.sync.failed", reason),
                                i18n.t("admin.sync.failed_title"), JOptionPane.WARNING_MESSAGE);
                    }
                }
            }.execute();
    }
    private void updateMosquePresets(City city) {
        mosquePresetCombo.removeAllItems();
        mosquePresetCombo.addItem(new MosquePreset(i18n.t("admin.loc.free_entry"), 0.0, 0.0));

        List<MosquePreset> presets = MosquePresets.forCity(city);

        for (MosquePreset preset : presets) {
            mosquePresetCombo.addItem(preset);
        }
    }
    private void applyCountryDefaultMethod(Country country) {
        if ("MA".equalsIgnoreCase(country.code())) {
            methodCombo.setSelectedItem(CalculationMethod.CUSTOM);
            customFajrField.setText("19.0");
            customIshaField.setText("17.0");
            return;
        }
        if (country.defaultMethodCode() != null) {
            try {
                methodCombo.setSelectedItem(CalculationMethod.valueOf(country.defaultMethodCode()));
            } catch (IllegalArgumentException ignored) {
                // Garde la méthode actuelle si code personnalisé
            }
        }
    }
    private void preselectCurrentLocation(List<Country> countries, String currentCityName) {
        for (Country c : countries) {
            List<City> cities = locationService.findCitiesByCountry(c.code());
            for (City city : cities) {
                if (city.nameFr().equalsIgnoreCase(currentCityName)
                        || city.nameEn().equalsIgnoreCase(currentCityName)) {
                    countryCombo.setSelectedItem(c);
                    cityCombo.setSelectedItem(city);
                    return;
                }
            }
        }
    }
}
