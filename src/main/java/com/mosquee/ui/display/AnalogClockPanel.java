package com.mosquee.ui.display;

import com.mosquee.ui.ThemePalette;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.Supplier;
import javax.swing.JPanel;

public final class AnalogClockPanel extends JPanel {
    private final Supplier<ThemePalette> palette;

        private java.time.LocalTime currentTime = java.time.LocalTime.now();
        private int clockSize = 72;

    public AnalogClockPanel(Supplier<ThemePalette> palette) {
        this.palette = palette;
        setOpaque(false);
        }
        public void setClockSize(int size) {
        this.clockSize = size;
        revalidate();
        repaint();
        }

        public void setTime(java.time.LocalTime time) {
        this.currentTime = time;
        repaint();
        }

        @Override
        public Dimension getPreferredSize() {
        return new Dimension(clockSize, clockSize);
        }

        @Override
        public Dimension getMaximumSize() {
        return new Dimension(clockSize, clockSize);
        }


        @Override
        protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.min(getWidth(), getHeight());
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            int radius = (size / 2) - 4;

            Color gold = palette.get().accent();
            Color handsColor = palette.get().textPrimary();

            // 1. Les 12 tirets des heures (style minimaliste avec bouts arrondis)
            g2.setStroke(new java.awt.BasicStroke(2.2f, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 12; i++) {
                double angle = Math.toRadians(i * 30 - 90);
                boolean isCardinal = (i % 3 == 0);
                g2.setColor(isCardinal ? gold
                        : new Color(handsColor.getRed(), handsColor.getGreen(), handsColor.getBlue(), 180));
                int innerR = radius - (isCardinal ? 7 : 5);
                int x1 = cx + (int) Math.round(Math.cos(angle) * innerR);
                int y1 = cy + (int) Math.round(Math.sin(angle) * innerR);
                int x2 = cx + (int) Math.round(Math.cos(angle) * radius);
                int y2 = cy + (int) Math.round(Math.sin(angle) * radius);
                g2.drawLine(x1, y1, x2, y2);
            }

            int sec = currentTime.getSecond();
            int min = currentTime.getMinute();
            int hour = currentTime.getHour() % 12;

            // 2. Aiguille des heures (courte et epaisse)
            double hourAngle = Math.toRadians((hour + min / 60.0) * 30 - 90);
            g2.setColor(handsColor);
            g2.setStroke(new java.awt.BasicStroke(2.6f, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            g2.drawLine(cx, cy,
                    cx + (int) Math.round(Math.cos(hourAngle) * (radius * 0.52)),
                    cy + (int) Math.round(Math.sin(hourAngle) * (radius * 0.52)));

            // 3. Aiguille des minutes (longue et fine)
            double minAngle = Math.toRadians((min + sec / 60.0) * 6 - 90);
            g2.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            g2.drawLine(cx, cy,
                    cx + (int) Math.round(Math.cos(minAngle) * (radius * 0.76)),
                    cy + (int) Math.round(Math.sin(minAngle) * (radius * 0.76)));

            // 4. Trotteuse des secondes (tres fine en or)
            double secAngle = Math.toRadians(sec * 6 - 90);
            g2.setColor(gold);
            g2.setStroke(new java.awt.BasicStroke(1.1f, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            g2.drawLine(cx, cy,
                    cx + (int) Math.round(Math.cos(secAngle) * (radius * 0.82)),
                    cy + (int) Math.round(Math.sin(secAngle) * (radius * 0.82)));

            // 5. Point central dore
            g2.setColor(gold);
            g2.fillOval(cx - 3, cy - 3, 6, 6);
        } finally {
            g2.dispose();
        }
        }
    }
