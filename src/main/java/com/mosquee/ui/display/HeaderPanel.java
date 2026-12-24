package com.mosquee.ui.display;

import com.mosquee.service.I18nService;
import com.mosquee.ui.ThemePalette;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalTime;
import java.util.Locale;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** En-tete de l'ecran : localisation, basmala, dates et horloge. */
public final class HeaderPanel extends JPanel {

    private final I18nService i18n;
    private final Supplier<ThemePalette> palette;
    private final IntSupplier fontScale;

    private final JLabel locationLabel = new JLabel("", SwingConstants.LEADING);
    private final JLabel mosqueLabel = new JLabel("", SwingConstants.LEADING);
    private final JLabel gpsLabel = new JLabel("", SwingConstants.LEADING);
    private final JLabel gregorianLabel = new JLabel("", SwingConstants.TRAILING);
    private final JLabel hijriLabel = new JLabel("", SwingConstants.TRAILING);
    private final SyncToggleIndicator syncIndicator;
    private final AnalogClockPanel clock;
    private final BismillahHeaderPanel bismillah;
    private final LocationPinIcon pin;

    public HeaderPanel(I18nService i18n, Supplier<ThemePalette> palette, IntSupplier fontScale,
            Runnable onMosqueNameDoubleClick) {
        this.i18n = i18n;
        this.palette = palette;
        this.fontScale = fontScale;
        this.syncIndicator = new SyncToggleIndicator(palette, i18n, fontScale);
        this.clock = new AnalogClockPanel(palette);
        this.bismillah = new BismillahHeaderPanel(palette, fontScale);
        this.pin = new LocationPinIcon(palette);
        setOpaque(false);
        // Ecran noir comme Tawkit : double-clic sur le nom, clic pour revenir
        mosqueLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    onMosqueNameDoubleClick.run();
                }
            }
        });
        arrange(true, false);
    }

    /** Reorganise l'en-tete selon la largeur disponible. */
    public void arrange(boolean fullDesktop, boolean narrow) {
        removeAll();
        JPanel left = new JPanel(new GridBagLayout());
        left.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.FIRST_LINE_START;
        g.weightx = 1.0;
        g.weighty = 1.0;
        left.add(buildLocationBox(), g);

        JPanel dates = column();
        dates.add(hijriLabel);
        dates.add(Box.createVerticalStrut(2));
        dates.add(gregorianLabel);
        JPanel rightBox = column();
        rightBox.add(dates);
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.add(rightBox, BorderLayout.LINE_END);

        bismillah.setVisible(fullDesktop);
        if (fullDesktop) {
            clock.setClockSize(72);
            clock.setAlignmentX(Component.CENTER_ALIGNMENT);
            rightBox.add(Box.createVerticalStrut(6));
            rightBox.add(clock);
            setLayout(new GridLayout(1, 3, 12, 0)); // 3 colonnes egales : basmala centree
            setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 12));
            add(left);
            add(bismillah);
            add(right);
        } else {
            clock.setClockSize(narrow ? 50 : 60);
            setLayout(new BorderLayout(8, 0));
            setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
            add(left, BorderLayout.LINE_START);
            add(clock, BorderLayout.CENTER);
            add(right, BorderLayout.LINE_END);
        }
        applyComponentOrientation(i18n.getComponentOrientation());
        revalidate();
        repaint();
    }

    private static JPanel column() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    private JPanel buildLocationBox() {
        JPanel box = new JPanel(new GridBagLayout());
        box.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.LINE_START;
        g.gridx = 0;
        g.gridy = 0;
        g.gridheight = 4;
        g.insets = new Insets(0, 0, 0, 10);
        box.add(pin, g);
        g.gridx = 1;
        g.gridheight = 1;
        g.insets = new Insets(0, 0, 2, 0);
        box.add(locationLabel, g);
        g.gridy = 1;
        box.add(mosqueLabel, g);
        g.gridy = 2;
        g.insets = new Insets(0, 0, 0, 0);
        box.add(gpsLabel, g);
        g.gridy = 3;
        g.insets = new Insets(5, 0, 0, 0);
        box.add(syncIndicator, g);
        return box;
    }

    static String hemisphere(double value, String positive, String negative) {
        return String.format(Locale.US, "%.4f° %s", Math.abs(value), value < 0 ? negative : positive);
    }

    public static String formatCoordinates(double latitude, double longitude) {
        return hemisphere(latitude, "N", "S") + ", " + hemisphere(longitude, "E", "W");
    }

    public void showLocation(String location, String mosqueName, String coordinates) {
        locationLabel.setText(location);
        locationLabel.setFont(font(Font.BOLD, 18, location));
        mosqueLabel.setText(mosqueName);
        mosqueLabel.setFont(font(Font.PLAIN, 14, mosqueName));
        gpsLabel.setText(coordinates);
        gpsLabel.setFont(font(Font.PLAIN, 11, coordinates));
    }

    public void showSyncState(boolean synced, String text) {
        syncIndicator.setSyncState(synced, text);
    }

    public void setMosqueFontSize(int size, int scale) {
        mosqueLabel.setFont(ThemePalette.uiFont(i18n, Font.PLAIN, size, scale, mosqueLabel.getText()));
    }

    public void setDatesVisible(boolean gregorian, boolean hijri) {
        gregorianLabel.setVisible(gregorian);
        hijriLabel.setVisible(hijri);
    }

    public void showHijriDate(String text) {
        hijriLabel.setText(text);
        hijriLabel.setFont(font(Font.BOLD, 18, text));
    }

    public void showGregorianDate(String text) {
        gregorianLabel.setText(text);
        gregorianLabel.setFont(font(Font.PLAIN, 14, text));
    }

    public void setTime(LocalTime time) {
        clock.setTime(time);
    }

    public void applyTheme() {
        ThemePalette colors = palette.get();
        locationLabel.setForeground(colors.accent());
        mosqueLabel.setForeground(colors.textPrimary());
        gpsLabel.setForeground(colors.textSecondary());
        gregorianLabel.setForeground(colors.textSecondary());
        hijriLabel.setForeground(colors.accent());
        repaint();
    }

    private Font font(int style, int size, String sample) {
        return ThemePalette.uiFont(i18n, style, size, fontScale.getAsInt(), sample);
    }
}
