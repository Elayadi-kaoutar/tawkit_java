package com.mosquee.ui.admin;

import java.awt.GridBagLayout;
import static com.mosquee.ui.admin.Forms.defaultGbc;

import com.mosquee.model.IqamaMode;
import com.mosquee.model.IqamaRule;
import com.mosquee.model.MosqueConfig;
import com.mosquee.model.PrayerName;
import com.mosquee.model.PrayerTimes;
import com.mosquee.service.ConfigService;
import com.mosquee.service.I18nService;
import com.mosquee.service.IqamaService;
import com.mosquee.service.PrayerTimeCalculator;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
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

/** Onglet des regles d'iqama. */
public final class IqamaTab extends JPanel {

    private final I18nService i18n;
    private final String actor;
    private final ConfigService configService;
    private final IqamaService iqamaService;
    private final PrayerTimeCalculator calculator;
    private final Runnable onAudit;
    private final Runnable onChanged;

    public IqamaTab(I18nService i18n, String actor, ConfigService configService, IqamaService iqamaService, PrayerTimeCalculator calculator, Runnable onAudit, Runnable onChanged) {
        super(new GridBagLayout());
        this.i18n = i18n;
        this.actor = actor;
        this.configService = configService;
        this.iqamaService = iqamaService;
        this.calculator = calculator;
        this.onAudit = onAudit;
        this.onChanged = onChanged;
        build();
    }

    private void build() {
        JPanel panel = this;
        panel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        GridBagConstraints g = defaultGbc();

        Map<PrayerName, IqamaRule> rules = iqamaService.loadAllRules();
        Map<PrayerName, JComboBox<IqamaMode>> modeBoxes = new EnumMap<>(PrayerName.class);
        Map<PrayerName, JSpinner> offsetBoxes = new EnumMap<>(PrayerName.class);
        Map<PrayerName, JTextField> fixedFields = new EnumMap<>(PrayerName.class);

        int row = 0;
        for (PrayerName p : new PrayerName[] {
                PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR,
                PrayerName.MAGHRIB, PrayerName.ISHA, PrayerName.JUMUAH }) {
            IqamaRule rule = rules.getOrDefault(p, new IqamaRule(p, IqamaMode.OFFSET, 10, null, null));

            JComboBox<IqamaMode> modeBox = new JComboBox<>(IqamaMode.values());
            modeBox.setSelectedItem(rule.mode());

            JSpinner offsetSpin = new JSpinner(new SpinnerNumberModel(Math.max(1, rule.offsetMinutes()), 1, 180, 1));
            JTextField fixedField = new JTextField(rule.fixedTime() != null ? rule.fixedTime().toString() : "13:30", 6);

            // Active/desactive dynamiquement Delai vs Heure fixe selon le mode choisi
            Runnable toggleFields = () -> {
                boolean isFixed = modeBox.getSelectedItem() == IqamaMode.FIXED;
                offsetSpin.setEnabled(!isFixed);
                fixedField.setEnabled(isFixed);
            };
            toggleFields.run();
            modeBox.addActionListener(e -> toggleFields.run());

            modeBoxes.put(p, modeBox);
            offsetBoxes.put(p, offsetSpin);
            fixedFields.put(p, fixedField);

            g.gridy = row++;
            g.gridx = 0;
            panel.add(new JLabel(p == PrayerName.JUMUAH ? i18n.t("admin.iqama.friday") : i18n.prayerName(p) + " :"), g);

            JPanel rowPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
            rowPanel.add(modeBox);
            rowPanel.add(new JLabel(i18n.t("admin.iqama.delay")));
            rowPanel.add(offsetSpin);
            rowPanel.add(new JLabel(i18n.t("admin.iqama.fixed")));
            rowPanel.add(fixedField);

            g.gridx = 1;
            panel.add(rowPanel, g);
        }

        JButton saveBtn = new JButton(i18n.t("admin.iqama.save"));
        saveBtn.addActionListener(e -> {
            try {
                MosqueConfig cfg = configService.loadConfig();
                PrayerTimes todayPrayers = calculator.calculate(LocalDate.now(cfg.zoneId()), cfg);
                for (PrayerName p : modeBoxes.keySet()) {
                    IqamaMode mode = (IqamaMode) modeBoxes.get(p).getSelectedItem();
                    int offset = (Integer) offsetBoxes.get(p).getValue();
                    LocalTime fixed = mode == IqamaMode.FIXED
                            ? LocalTime.parse(fixedFields.get(p).getText().trim())
                            : null;
                    IqamaRule rule = new IqamaRule(p, mode, offset, fixed, null);
                    iqamaService.saveRule(rule, todayPrayers, actor);
                }
                onAudit.run();
                onChanged.run();
                JOptionPane.showMessageDialog(this, i18n.t("admin.iqama.saved"));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, i18n.t("admin.iqama.error") + ex.getMessage(),
                        i18n.t("admin.validation"), JOptionPane.ERROR_MESSAGE);
            }
        });

        g.gridx = 0;
        g.gridy = row;
        g.gridwidth = 2;
        g.anchor = GridBagConstraints.EAST;
        panel.add(saveBtn, g);
    }
}
