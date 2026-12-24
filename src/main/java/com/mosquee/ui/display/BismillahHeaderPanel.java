package com.mosquee.ui.display;

import com.mosquee.ui.ThemePalette;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import javax.swing.JPanel;

public final class BismillahHeaderPanel extends JPanel {
    private final Supplier<ThemePalette> palette;
    private final IntSupplier fontScale;

        private static final String BISMILLAH_TEXT = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ";

    public BismillahHeaderPanel(Supplier<ThemePalette> palette, IntSupplier fontScale) {
        this.palette = palette;
        this.fontScale = fontScale;
        setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            if (w < 160) {
                return;
            }

            Color gold = palette.get().accent();
            int cx = w / 2;
            int cy = 24; // Positionne plus haut dans le header

            // 1. Police calligraphique plus fine et compacte
            int fontSize = Math.max(19, Math.round(23 * (fontScale.getAsInt() / 100.0f)));
            Font calliFont = ThemePalette.arabicFont(Font.BOLD, fontSize);
            g2.setFont(calliFont);
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int textW = fm.stringWidth(BISMILLAH_TEXT);

            // Dimensions plus etroites et elegantes
            int pillW = Math.min(w - 20, textW + 52);
            int pillH = fm.getHeight() + 6;
            int pillX = cx - (pillW / 2);
            int pillY = cy - (pillH / 2);

            // 2. Rosace geometrique islamique (etoile a 12 branches) en filigrane derriere
            // le texte
            drawIslamicRosette(g2, cx, cy, pillH + 14, gold);

            // 3. Fond translucide leger pour garder une lisibilite parfaite sur toute image
            Color bg = palette.get().background();
            g2.setColor(new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), 135));
            g2.fillRoundRect(pillX, pillY, pillW, pillH, pillH, pillH);

            // 4. Double filet dore etroit + courbes entrelacees inspirees des coins
            g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 170));
            g2.setStroke(new java.awt.BasicStroke(1.2f));
            g2.drawRoundRect(pillX, pillY, pillW, pillH, pillH, pillH);

            g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 75));
            g2.setStroke(new java.awt.BasicStroke(0.8f));
            g2.drawRoundRect(pillX + 4, pillY + 3, pillW - 8, pillH - 6, pillH - 6, pillH - 6);

            // Courbes et doubles traits prolonges a gauche et a droite (rappel des angles)
            g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 145));
            g2.setStroke(new java.awt.BasicStroke(1.0f));
            int wingLen = Math.min(28, (w - pillW) / 2 - 4);
            if (wingLen > 6) {
                // Aile gauche
                g2.drawLine(pillX - wingLen, cy - 3, pillX - 4, cy - 3);
                g2.drawLine(pillX - wingLen + 6, cy + 3, pillX - 4, cy + 3);
                g2.drawArc(pillX - 14, cy - 10, 20, 20, 90, 180);
                // Aile droite
                g2.drawLine(pillX + pillW + 4, cy - 3, pillX + pillW + wingLen, cy - 3);
                g2.drawLine(pillX + pillW + 4, cy + 3, pillX + pillW + wingLen - 6, cy + 3);
                g2.drawArc(pillX + pillW - 6, cy - 10, 20, 20, 270, 180);
            }

            // 5. Calligraphie doree parfaitement centree
            g2.setColor(gold);
            int textX = cx - (textW / 2);
            int textY = cy + ((fm.getAscent() - fm.getDescent()) / 2);
            g2.drawString(BISMILLAH_TEXT, textX, textY);

        } finally {
            g2.dispose();
        }
        }

        /**
         * Dessine une rosace geometrique islamique (3 carres entrelaces a 30 degres)
         * tres fine.
         */
        private void drawIslamicRosette(Graphics2D g2, int cx, int cy, int diameter, Color gold) {
        java.awt.geom.AffineTransform old = g2.getTransform();
        g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 55));
        g2.setStroke(new java.awt.BasicStroke(0.9f));
        int side = (int) (diameter * 0.72);
        for (int i = 0; i < 3; i++) {
            g2.translate(cx, cy);
            g2.rotate(Math.toRadians(i * 30));
            g2.drawRect(-side / 2, -side / 2, side, side);
            g2.setTransform(old);
        }
        }
    }
