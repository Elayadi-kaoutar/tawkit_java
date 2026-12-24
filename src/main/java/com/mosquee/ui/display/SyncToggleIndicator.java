package com.mosquee.ui.display;

import com.mosquee.service.I18nService;
import com.mosquee.ui.ThemePalette;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import javax.swing.JPanel;

public final class SyncToggleIndicator extends JPanel {
    private final Supplier<ThemePalette> palette;
    private final I18nService i18n;
    private final IntSupplier fontScale;

        private boolean isSynced = false;
        private String statusText = "";

    public SyncToggleIndicator(Supplier<ThemePalette> palette, I18nService i18n, IntSupplier fontScale) {
        this.palette = palette;
        this.i18n = i18n;
        this.fontScale = fontScale;
        setOpaque(false);
        }

        public void setSyncState(boolean synced, String text) {
        this.isSynced = synced;
        this.statusText = text;
        revalidate();
        repaint();
        }

        @Override
        public Dimension getPreferredSize() {
        return new Dimension(240, 22);
        }

         @Override
        public Dimension getMinimumSize() {
        return new Dimension(240, 22);
        }

        @Override
        protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int pillW = 44;
            int pillH = 18;
            int x = 0;
            int y = 2;

            // 1. Fond pilule sombre harmonise (Vert emeraude discret si ON, Gris ardoise sombre si OFF)
            Color bgPill = isSynced ? new Color(28, 110, 78) : new Color(45, 52, 60, 210);
            g2.setColor(bgPill);
            g2.fillRoundRect(x, y, pillW, pillH, pillH, pillH);

            // Bordure fine doree (ON) ou discrete (OFF)
            Color gold = palette.get().accent();
            g2.setColor(isSynced
                    ? new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 200)
                    : new Color(255, 255, 255, 70));
            g2.setStroke(new java.awt.BasicStroke(1.0f));
            g2.drawRoundRect(x, y, pillW, pillH, pillH, pillH);

            // 2. Texte ON / OFF discret
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
            g2.setColor(isSynced ? Color.WHITE : new Color(200, 205, 210));
            if (isSynced) {
                g2.drawString("ON", x + 7, y + 12);
            } else {
                g2.drawString("OFF", x + 19, y + 12);
            }

            // 3. Cercle mobile
            int knobSize = 12;
            int knobX = isSynced ? (x + pillW - knobSize - 3) : (x + 3);
            int knobY = y + 3;
            g2.setColor(isSynced ? gold : new Color(170, 178, 186));
            g2.fillOval(knobX, knobY, knobSize, knobSize);

            // 4. Libelle complet a droite du switch (plus d'espace)
            g2.setFont(ThemePalette.uiFont(i18n, Font.PLAIN, 11, fontScale.getAsInt(), statusText));
            g2.setColor(palette.get().textSecondary());
            g2.drawString(statusText, pillW + 8, y + 13);
        } finally {
            g2.dispose();
        }
        }
    }
