package com.mosquee.ui;

import com.mosquee.model.PrayerName;
import com.mosquee.service.I18nService;
import com.mosquee.util.TimeFormatUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
//import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalTime;

/**
 * Carte visuelle responsive representant une priere :
 * - Mode vertical (carte) sur ecran large/moyen
 * - Mode ligne horizontale epuree sur fenetre etroite (aucune troncature)
 */
public class PrayerCardPanel extends JPanel {

    private final PrayerName prayerName;
    private final JLabel arabicLabel;
    private final JLabel titleLabel;
    private final JLabel adhanLabel;
    private final JLabel iqamaLabel;

    private ThemePalette palette;
    private boolean highlighted;
    private boolean compactRowMode = false;
    //private boolean compactRowMode = false;
    private boolean gridTwoColMode = false;
    public PrayerCardPanel(PrayerName prayerName, ThemePalette initialPalette) {
        this.prayerName = prayerName;
        this.palette = initialPalette;
        setOpaque(false);

        arabicLabel = createLabel(prayerName.getLabelAr(), ThemePalette.arabicFont(Font.BOLD, 20), SwingConstants.CENTER);
        arabicLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        titleLabel = createLabel(prayerName.getLabelFr(), ThemePalette.latinFont(Font.BOLD, 17), SwingConstants.CENTER);
        adhanLabel = createLabel("--:--", ThemePalette.latinFont(Font.BOLD, 28), SwingConstants.CENTER);
        iqamaLabel = createLabel("", ThemePalette.latinFont(Font.PLAIN, 13), SwingConstants.CENTER);

        rebuildLayout();
        applyTheme(initialPalette);
    }

    // public void setCompactRowMode(boolean compact) {
    //     if (this.compactRowMode != compact) {
    //         this.compactRowMode = compact;
    //         rebuildLayout(compact);
    //     }
    // }

    public void setLayoutMode(boolean compactRow, boolean gridTwoCol) {
        if (this.compactRowMode != compactRow || this.gridTwoColMode != gridTwoCol) {
            this.compactRowMode = compactRow;
            this.gridTwoColMode = gridTwoCol;
            rebuildLayout();
        }
    }

        private void rebuildLayout() {
        removeAll();
        if (compactRowMode) {
            // 1. Petit ecran (< 720px) : 1 seule ligne horizontale
            setLayout(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(2, 14, 2, 14));

            JPanel leftNames = new JPanel();
            leftNames.setOpaque(false);
            leftNames.setLayout(new BoxLayout(leftNames, BoxLayout.X_AXIS));
            titleLabel.setHorizontalAlignment(SwingConstants.LEADING);
            arabicLabel.setHorizontalAlignment(SwingConstants.LEADING);
            leftNames.add(titleLabel);
            leftNames.add(Box.createHorizontalStrut(8));
            leftNames.add(arabicLabel);

            JPanel rightTimes = new JPanel();
            rightTimes.setOpaque(false);
            rightTimes.setLayout(new BoxLayout(rightTimes, BoxLayout.X_AXIS));
            adhanLabel.setHorizontalAlignment(SwingConstants.TRAILING);
            iqamaLabel.setHorizontalAlignment(SwingConstants.TRAILING);
            rightTimes.add(iqamaLabel);
            rightTimes.add(Box.createHorizontalStrut(12));
            rightTimes.add(adhanLabel);

            add(leftNames, BorderLayout.LINE_START);
            add(rightTimes, BorderLayout.LINE_END);

        } else if (gridTwoColMode) {
            // 2. Ecran moyen (720px - 1080px, grille 3x2) : Noms a gauche, Horaires a droite
            setLayout(new BorderLayout(12, 0));
            setBorder(BorderFactory.createEmptyBorder(2, 16, 6, 16));

            JPanel leftBox = new JPanel(new java.awt.GridBagLayout());
            leftBox.setOpaque(false);
            java.awt.GridBagConstraints gl = new java.awt.GridBagConstraints();
            gl.gridx = 0;
            gl.anchor = java.awt.GridBagConstraints.LINE_START;
            titleLabel.setHorizontalAlignment(SwingConstants.LEADING);
            arabicLabel.setHorizontalAlignment(SwingConstants.LEADING);
            gl.gridy = 0;
            leftBox.add(titleLabel, gl);
            gl.gridy = 1;
            gl.insets = new java.awt.Insets(0, 0, 3, 0);
            leftBox.add(arabicLabel, gl);

            JPanel rightBox = new JPanel(new java.awt.GridBagLayout());
            rightBox.setOpaque(false);
            java.awt.GridBagConstraints gr = new java.awt.GridBagConstraints();
            gr.gridx = 0;
            gr.anchor = java.awt.GridBagConstraints.LINE_END;
            adhanLabel.setHorizontalAlignment(SwingConstants.TRAILING);
            iqamaLabel.setHorizontalAlignment(SwingConstants.TRAILING);
            gr.gridy = 0;
            rightBox.add(adhanLabel, gr);
            gr.gridy = 1;
            rightBox.add(iqamaLabel, gr);

            add(leftBox, BorderLayout.LINE_START);
            add(rightBox, BorderLayout.LINE_END);

        } else {
            // 3. Grand ecran (>= 1080px, 6 colonnes) : Carte verticale centree
            setLayout(new java.awt.GridBagLayout());
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

            java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
            gbc.gridx = 0;
            gbc.weightx = 1.0;
            gbc.fill = java.awt.GridBagConstraints.HORIZONTAL;
            gbc.anchor = java.awt.GridBagConstraints.CENTER;

            arabicLabel.setHorizontalAlignment(SwingConstants.CENTER);
            titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
            adhanLabel.setHorizontalAlignment(SwingConstants.CENTER);
            iqamaLabel.setHorizontalAlignment(SwingConstants.CENTER);

            gbc.gridy = 0; gbc.insets = new java.awt.Insets(0, 0, 2, 0); add(arabicLabel, gbc);
            gbc.gridy = 1; gbc.insets = new java.awt.Insets(0, 0, 6, 0); add(titleLabel, gbc);
            gbc.gridy = 2; gbc.insets = new java.awt.Insets(0, 0, 4, 0); add(adhanLabel, gbc);
            gbc.gridy = 3; gbc.insets = new java.awt.Insets(0, 0, 0, 0); add(iqamaLabel, gbc);
        }
        revalidate();
        repaint();
    }


    public void updateData(
            LocalTime adhanTime,
            LocalTime iqamaTime,
            boolean highlighted,
            boolean isFridayDhuhr,
            I18nService i18n,
            boolean format12h,
            int fontScale
    ) {
        this.highlighted = highlighted;

        PrayerName effective = (prayerName == PrayerName.DHUHR && isFridayDhuhr) ? PrayerName.JUMUAH : prayerName;
        boolean isArabicLang = i18n != null && "ar".equals(i18n.getCurrentLanguageCode());

        arabicLabel.setVisible(!isArabicLang);
        arabicLabel.setText(effective.getLabelAr());
        arabicLabel.setFont(ThemePalette.arabicFont(Font.BOLD, scaled(compactRowMode ? 17 : 20, fontScale)));

        String localizedName = i18n != null ? i18n.prayerName(effective) : effective.getLabelFr();
        titleLabel.setText(localizedName);
        titleLabel.setFont(ThemePalette.uiFont(i18n, Font.BOLD, isArabicLang ? 22 : (compactRowMode ? 14 : 17), fontScale, localizedName));

        String adhanText = TimeFormatUtil.formatTimeHm(adhanTime, format12h, i18n);
        adhanLabel.setText(adhanText);
        adhanLabel.setFont(ThemePalette.uiFont(i18n, Font.BOLD, compactRowMode ? 16 : 26, fontScale, adhanText));

        String iqamaText;
        if (prayerName.hasIqama() && iqamaTime != null) {
            String iqPrefix = i18n != null ? i18n.t("ui.iqama") : "Iqama";
            iqamaText = iqPrefix + " " + TimeFormatUtil.formatTimeHm(iqamaTime, format12h, i18n);
        } else {
            iqamaText = i18n != null ? i18n.t("ui.sunrise") : "Lever du soleil";
        }
        iqamaLabel.setText(iqamaText);
        iqamaLabel.setFont(ThemePalette.uiFont(i18n, Font.PLAIN, compactRowMode ? 12 : 14, fontScale, iqamaText));

        applyColors();
        repaint();
    }

    public void applyTheme(ThemePalette palette) {
        this.palette = palette;
        applyColors();
        repaint();
    }

    private void applyColors() {
        arabicLabel.setForeground(highlighted ? palette.accent() : palette.textSecondary());
        titleLabel.setForeground(highlighted ? palette.accent() : palette.textPrimary());
        adhanLabel.setForeground(palette.textPrimary());
        iqamaLabel.setForeground(highlighted ? palette.accent() : palette.textSecondary());
    }

    private int scaled(int base, int fontScale) {
        return Math.max(10, Math.round(base * (fontScale / 100.0f)));
    }

        @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int radius = compactRowMode ? 12 : 16;

            Color fill = highlighted ? palette.cardHighlight() : palette.cardBackground();
            g2.setColor(fill);
            g2.fillRoundRect(1, 1, w - 2, h - 2, radius, radius);

            Color borderCol = highlighted ? palette.accent() : palette.cardBorder();
            g2.setColor(borderCol);
            g2.setStroke(new BasicStroke(highlighted ? 1.8f : 1.0f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, radius, radius);

            // Micro-coins geometriques dores uniquement en mode grand ecran (6 colonnes)
            if (!compactRowMode && !gridTwoColMode && w > 120 && h > 110) {
                drawCardCorners(g2, w, h);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    private void drawCardCorners(Graphics2D g2, int w, int h) {
        Color gold = palette.accent();
        int alpha = highlighted ? 185 : 85;
        g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), alpha));
        g2.setStroke(new BasicStroke(1.0f));

        int m = 6;
        double[][] corners = {
            {m, m, 1, 1},
            {w - m, m, -1, 1},
            {m, h - m, 1, -1},
            {w - m, h - m, -1, -1}
        };

        for (double[] c : corners) {
            java.awt.geom.AffineTransform old = g2.getTransform();
            g2.translate(c[0], c[1]);
            g2.scale(c[2], c[3]);

            // Petit carre d'angle fin (6x6) et branches courtes (18px)
            g2.drawRect(0, 0, 6, 6);
            g2.drawLine(0, 0, 18, 0);
            g2.drawLine(0, 6, 22, 6);
            g2.drawLine(0, 0, 0, 18);
            g2.drawLine(6, 0, 6, 22);

            g2.setTransform(old);
        }
    }


    private JLabel createLabel(String text, Font font, int align) {
        JLabel label = new JLabel(text, align);
        label.setFont(font);
        return label;
    }
}
