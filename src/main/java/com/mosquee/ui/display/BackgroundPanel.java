package com.mosquee.ui.display;

import com.mosquee.ui.ThemePalette;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.function.Supplier;
import javax.swing.JPanel;

public final class BackgroundPanel extends JPanel {
    private final Supplier<ThemePalette> palette;
    private final Supplier<BufferedImage> image;


        public BackgroundPanel(Supplier<ThemePalette> palette, Supplier<BufferedImage> image) {
        this.palette = palette;
        this.image = image;
        }
        @Override
        protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (image.get() != null) {
                g2.drawImage(image.get(), 0, 0, w, h, null);
                Color c = palette.get().background();
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 185));
                g2.fillRect(0, 0, w, h);
            } else {
                GradientPaint gp = new GradientPaint(
                        0, 0, palette.get().background(),
                        0, h, palette.get().backgroundSecondary());
                g2.setPaint(gp);
                g2.fillRect(0, 0, w, h);
            }

            // Dessin des 4 coins geometriques dores (style Art Deco / Islamique)
            drawOrnamentalCorners(g2, w, h);
        } finally {
            g2.dispose();
        }
        }

        private void drawOrnamentalCorners(Graphics2D g2, int w, int h) {
        Color gold = palette.get().accent();
        g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 165));
        g2.setStroke(new java.awt.BasicStroke(1.2f)); // Trait plus fin et elegant

        int margin = 8;
        double[][] transforms = {
                { margin, margin, 1, 1 }, // Haut-Gauche
                { w - margin, margin, -1, 1 }, // Haut-Droite
                { margin, h - margin, 1, -1 }, // Bas-Gauche
                { w - margin, h - margin, -1, -1 } // Bas-Droite
        };

        for (double[] t : transforms) {
            java.awt.geom.AffineTransform old = g2.getTransform();
            g2.translate(t[0], t[1]);
            g2.scale(t[2], t[3]);

            // 1. Carre d'angle compact (12x12 au lieu de 24x24)
            g2.drawRect(0, 0, 12, 12);

            // 2. Trois lignes paralleles serrees (ecart de 6px) mais gardant la meme
            // longueur
            g2.drawLine(0, 0, 100, 0);
            g2.drawLine(6, 6, 110, 6);
            g2.drawLine(0, 12, 120, 12);

            g2.drawLine(0, 0, 0, 100);
            g2.drawLine(6, 6, 6, 110);
            g2.drawLine(12, 0, 12, 120);

            // 3. Arc de cercle fin entrelace
            g2.drawArc(-24, -24, 48, 48, 270, 90);

            g2.setTransform(old);
        }
        }

    }
