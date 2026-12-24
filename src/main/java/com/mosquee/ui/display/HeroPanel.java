package com.mosquee.ui.display;

import com.mosquee.ui.ThemePalette;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.Supplier;
import javax.swing.JPanel;

public final class HeroPanel extends JPanel {
    private final Supplier<ThemePalette> palette;


    public HeroPanel(Supplier<ThemePalette> palette) {
        this.palette = palette;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int boxW = Math.min(w - 20, 420);
            int boxH = h - 10;
            int x = (w - boxW) / 2;
            int y = 2;

            Color gold = palette.get().accent();
            Color bg = palette.get().background();

            // Fond translucide subtil pour la lisibilite sur image
            g2.setColor(new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), 115));
            g2.fillRoundRect(x, y, boxW, boxH, 22, 22);

            // Double bordure fine doree
            g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 130));
            g2.setStroke(new java.awt.BasicStroke(1.2f));
            g2.drawRoundRect(x, y, boxW, boxH, 22, 22);

            g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 55));
            g2.setStroke(new java.awt.BasicStroke(0.8f));
            g2.drawRoundRect(x + 4, y + 4, boxW - 8, boxH - 8, 16, 16);

            // Petits losanges et filets horizontaux sur les flancs gauche et droit
            // Pyramide de 3 losanges dores (2 pres du cadre + 1 pointe exterieure) de
            // chaque cote
            int midY = y + (boxH / 2);
            g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 180));

            // Cote Gauche : 2 losanges proches du cadre (haut/bas) + 1 losange pointe au
            // milieu
            drawDiamond(g2, x - 6, midY - 6, 4);
            drawDiamond(g2, x - 6, midY + 6, 4);
            drawDiamond(g2, x - 14, midY, 4);

            // Cote Droit : 2 losanges proches du cadre (haut/bas) + 1 losange pointe au
            // milieu
            drawDiamond(g2, x + boxW + 6, midY - 6, 4);
            drawDiamond(g2, x + boxW + 6, midY + 6, 4);
            drawDiamond(g2, x + boxW + 14, midY, 4);

        } finally {
            g2.dispose();
        }
    }

    private void drawDiamond(Graphics2D g2, int cx, int cy, int r) {
                g2.fillPolygon(
                        new int[]{cx, cx + r, cx, cx - r},
                        new int[]{cy - r, cy, cy + r, cy},
                        4
                );
    }
}
