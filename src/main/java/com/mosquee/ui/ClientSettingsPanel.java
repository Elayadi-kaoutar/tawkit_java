package com.mosquee.ui;

import com.mosquee.model.CalculationMethod;
import com.mosquee.model.City;
import com.mosquee.model.Country;
import com.mosquee.model.LanguageInfo;
import com.mosquee.model.MosqueConfig;
import com.mosquee.model.NumeralStyle;
import com.mosquee.model.ThemeType;
import com.mosquee.service.ConfigService;
import com.mosquee.service.I18nService;
import com.mosquee.service.LocationService;
import com.mosquee.ui.admin.MosquePreset;
import com.mosquee.ui.admin.MosquePresets;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Parametres de la partie client : langue, lieu, mosquee et affichage.
 * Les reglages de calcul avances, l'audio et la securite restent dans
 * l'administration.
 */
public class ClientSettingsPanel extends JPanel {

    private static final String ACTOR = "client";

    private final ConfigService configService;
    private final LocationService locationService;
    private final I18nService i18n;
    private final Runnable onSaved;
    private final Runnable onClose;
    private final ThemePalette palette;

    final JComboBox<LanguageInfo> languageCombo = new JComboBox<>();
    final JComboBox<NumeralStyle> numeralCombo = new JComboBox<>(NumeralStyle.values());
    final JComboBox<Country> countryCombo = new JComboBox<>();
    final JComboBox<City> cityCombo = new JComboBox<>();
    final JComboBox<MosquePreset> mosqueCombo = new JComboBox<>();
    final JTextField mosqueNameField = new JTextField(24);
    final JComboBox<ThemeType> themeCombo = new JComboBox<>(ThemeType.values());
    final JCheckBox format12hBox = new JCheckBox("12H (AM/PM)");
    final JCheckBox darkModeBox = new JCheckBox();

    /** Lieu selectionne a l'ouverture : tant qu'il ne change pas, les coordonnees sont conservees. */
    private City initialCity;

    ClientSettingsPanel(ConfigService configService, LocationService locationService,
            I18nService i18n, ThemePalette palette, Runnable onSaved, Runnable onClose) {
        super(new BorderLayout());
        this.configService = configService;
        this.locationService = locationService;
        this.i18n = i18n;
        this.palette = palette;
        this.onSaved = onSaved;
        this.onClose = onClose;

        fill(configService.loadConfig());
        build();
        applyComponentOrientation(i18n.getComponentOrientation());
        // Les clics dans le menu ne traversent pas vers l'ecran derriere.
        addMouseListener(new java.awt.event.MouseAdapter() { });
    }

    private void fill(MosqueConfig config) {
        for (LanguageInfo language : i18n.getAvailableLanguages()) {
            languageCombo.addItem(language);
            if (language.code().equalsIgnoreCase(configService.getLanguage())) {
                languageCombo.setSelectedItem(language);
            }
        }
        numeralCombo.setSelectedItem(configService.getNumeralStyle());
        // Changer de langue propose les chiffres habituels de cette langue.
        languageCombo.addActionListener(e -> {
            if (languageCombo.getSelectedItem() instanceof LanguageInfo language) {
                numeralCombo.setSelectedItem(language.defaultNumerals());
            }
        });

        countryCombo.setRenderer(renderer(value -> value instanceof Country c
                ? c.localizedName(i18n.getCurrentLanguageCode()) : ""));
        cityCombo.setRenderer(renderer(value -> value instanceof City c
                ? c.localizedName(i18n.getCurrentLanguageCode()) : ""));
        numeralCombo.setRenderer(renderer(value -> value == NumeralStyle.ARABIC_INDIC ? "\u0661\u0662\u0663"
                : value == NumeralStyle.PERSIAN ? "\u06F1\u06F2\u06F3" : "123"));
        themeCombo.setRenderer(renderer(value -> value instanceof ThemeType t ? t.getDisplayName() : ""));

        locationService.findAllCountries().forEach(countryCombo::addItem);
        countryCombo.setSelectedIndex(-1);
        countryCombo.addActionListener(e -> showCities());
        cityCombo.addActionListener(e -> showMosques());
        mosqueCombo.addActionListener(e -> {
            // La premiere entree conserve la mosquee actuelle.
            if (mosqueCombo.getSelectedIndex() > 0
                    && mosqueCombo.getSelectedItem() instanceof MosquePreset preset) {
                mosqueNameField.setText(preset.name());
            }
        });
        preselect(config);

        mosqueNameField.setText(config.mosqueName());
        themeCombo.setSelectedItem(config.theme());
        format12hBox.setSelected(configService.isFormat12h());
        darkModeBox.setSelected(configService.isDarkMode());
    }

    private void preselect(MosqueConfig config) {
        locationService.findCountryFor(config.city(), config.latitude(), config.longitude())
                .ifPresent(country -> {
                    for (int i = 0; i < countryCombo.getItemCount(); i++) {
                        if (countryCombo.getItemAt(i).code().equals(country.code())) {
                            countryCombo.setSelectedIndex(i);
                        }
                    }
                });
        cityCombo.setSelectedIndex(-1);
        String wanted = config.city().trim();
        for (int i = 0; i < cityCombo.getItemCount(); i++) {
            City city = cityCombo.getItemAt(i);
            if (wanted.equalsIgnoreCase(city.nameFr()) || wanted.equalsIgnoreCase(city.nameEn())
                    || wanted.equals(city.nameAr())) {
                cityCombo.setSelectedIndex(i);
                break;
            }
        }
        initialCity = (City) cityCombo.getSelectedItem();
    }

    private void showCities() {
        cityCombo.removeAllItems();
        if (countryCombo.getSelectedItem() instanceof Country country) {
            locationService.findCitiesByCountry(country.code()).forEach(cityCombo::addItem);
        }
    }

    private void showMosques() {
        mosqueCombo.removeAllItems();
        mosqueCombo.addItem(new MosquePreset(i18n.t("client.keep_mosque"), 0.0, 0.0));
        if (cityCombo.getSelectedItem() instanceof City city) {
            MosquePresets.forCity(city).forEach(mosqueCombo::addItem);
        }
    }

    private void build() {
        setBackground(palette.backgroundSecondary());
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 2, palette.accent()));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        darkModeBox.setText(i18n.t("admin.opt.dark"));
        for (JCheckBox box : new JCheckBox[] {darkModeBox, format12hBox}) {
            box.setOpaque(false);
            box.setForeground(palette.textPrimary());
        }
        mosqueNameField.setColumns(18);

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        JLabel title = label(i18n.t("client.title"), 22, palette.accent());
        g.insets = new Insets(0, 0, 10, 0);
        form.add(title, g);

        addField(form, g, "admin.opt.language", languageCombo);
        addField(form, g, "admin.opt.numerals", numeralCombo);
        addField(form, g, "admin.loc.country", countryCombo);
        addField(form, g, "admin.loc.city", cityCombo);
        addField(form, g, "admin.loc.preset", mosqueCombo);
        addField(form, g, "admin.loc.name", mosqueNameField);
        addField(form, g, "admin.opt.theme", themeCombo);
        g.insets = new Insets(12, 0, 0, 0);
        form.add(darkModeBox, g);
        g.insets = new Insets(4, 0, 0, 0);
        g.weighty = 1;
        g.anchor = GridBagConstraints.PAGE_START;
        form.add(format12hBox, g);

        JButton save = new JButton(i18n.t("client.save"));
        save.addActionListener(e -> saveAndClose());
        JButton cancel = new JButton(i18n.t("client.cancel"));
        cancel.addActionListener(e -> onClose.run());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 10, 12));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(save);

        JScrollPane scroll = new JScrollPane(form);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onClose.run();
            }
        });
    }

    private JLabel label(String text, int size, java.awt.Color color) {
        JLabel label = new JLabel(text);
        label.setFont(i18n.resolveFont(java.awt.Font.BOLD, size, text));
        label.setForeground(color);
        return label;
    }

    private void addField(JPanel form, GridBagConstraints g, String labelKey, Component field) {
        g.insets = new Insets(8, 0, 3, 0);
        form.add(label(i18n.t(labelKey), 13, palette.textSecondary()), g);
        g.insets = new Insets(0, 0, 0, 0);
        form.add(field, g);
    }

    private void saveAndClose() {
        try {
            save();
            onClose.run();
            onSaved.run();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, i18n.t("admin.input_error") + ex.getMessage(),
                    i18n.t("admin.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Enregistre les choix. Le lieu n'est reecrit que s'il a ete change. */
    void save() {
        MosqueConfig current = configService.loadConfig();
        City city = (City) cityCombo.getSelectedItem();
        boolean cityChanged = city != null && !city.equals(initialCity);
        MosquePreset preset = mosqueCombo.getSelectedIndex() > 0
                ? (MosquePreset) mosqueCombo.getSelectedItem() : null;

        String cityName = current.city();
        double latitude = current.latitude();
        double longitude = current.longitude();
        ZoneId zone = current.zoneId();
        CalculationMethod method = current.calculationMethod();
        double fajrAngle = current.customFajrAngle();
        double ishaAngle = current.customIshaAngle();

        if (cityChanged) {
            Country country = (Country) countryCombo.getSelectedItem();
            cityName = city.nameFr();
            latitude = city.latitude();
            longitude = city.longitude();
            if (city.timezone() != null) {
                zone = ZoneId.of(city.timezone());
            }
            boolean countryChanged = initialCity == null
                    || !initialCity.countryCode().equals(city.countryCode());
            // Memes regles par defaut que l'onglet Lieu de l'administration.
            if (countryChanged && "MA".equalsIgnoreCase(country.code())) {
                method = CalculationMethod.CUSTOM;
                fajrAngle = 19.0;
                ishaAngle = 17.0;
            } else if (countryChanged && country.defaultMethodCode() != null) {
                try {
                    method = CalculationMethod.valueOf(country.defaultMethodCode());
                } catch (IllegalArgumentException ignored) {
                    // Methode personnalisee en base : on garde la methode actuelle.
                }
            }
        }
        if (preset != null) {
            latitude = preset.lat();
            longitude = preset.lon();
        }

        configService.saveConfig(new MosqueConfig(
                mosqueNameField.getText(), cityName, latitude, longitude, zone, method,
                fajrAngle, ishaAngle, current.asrMethod(), current.offsets(),
                current.hijriAdjustmentDays(), current.preAdhanMinutes(), current.adhanDurationSeconds(),
                current.prayerDimMinutes(), current.adhanFile(), current.audioVolume(),
                current.preAdhanBeep(), current.iqamaBeep(), current.iqamaVolume(), current.orientation(),
                (ThemeType) themeCombo.getSelectedItem(), current.backgroundImage(),
                current.contentRotationSeconds(), current.schemaVersion()), ACTOR);

        Map<String, String> settings = new LinkedHashMap<>();
        if (languageCombo.getSelectedItem() instanceof LanguageInfo language) {
            settings.put("ui.language", language.code());
        }
        settings.put("ui.numeral_style", String.valueOf(numeralCombo.getSelectedItem()));
        settings.put("ui.time_format", format12hBox.isSelected() ? "12H" : "24H");
        settings.put("ui.dark_mode", Boolean.toString(darkModeBox.isSelected()));
        if (cityChanged || preset != null) {
            // La synchronisation precedente concernait l'ancien lieu.
            settings.put("sync.aladhan.last", "");
        }
        configService.saveSettings(settings, ACTOR);
    }

    private static DefaultListCellRenderer renderer(Function<Object, String> text) {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                return super.getListCellRendererComponent(list, text.apply(value), index, selected, focused);
            }
        };
    }
}
