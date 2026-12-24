package com.mosquee.ui.display;

import com.mosquee.ui.ThemePalette;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.Supplier;
import javax.swing.JPanel;

public final class LocationPinIcon extends JPanel {
    private final Supplier<ThemePalette> palette;


    public LocationPinIcon(Supplier<ThemePalette> palette) {
        this.palette = palette;
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(24, 30);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color gold = palette.get().accent();
        g2.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 160));
        g2.setStroke(new java.awt.BasicStroke(1.4f));
        g2.drawOval(2, 21, 20, 6);
        g2.setColor(gold);
        g2.fillOval(4, 2, 16, 16);
        g2.fillPolygon(new int[] { 5, 19, 12 }, new int[] { 12, 12, 24 }, 3);
        g2.setColor(palette.get().background());
        g2.fillOval(8, 6, 8, 8);
        g2.dispose();
    }
}
