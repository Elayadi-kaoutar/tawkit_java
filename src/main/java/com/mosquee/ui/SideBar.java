package com.mosquee.ui;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;

/** Barre laterale : bouton menu (trois traits) et drapeau de la Palestine. */
final class SideBar extends JPanel {

    static final int WIDTH = 56;

    private final JButton menuButton = new JButton() {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(lines);
            g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int y = 8; y <= 28; y += 10) {
                g2.drawLine(7, y, 37, y);
            }
            g2.dispose();
        }
    };
    private Color lines = Color.WHITE;

    SideBar(Runnable onMenu) {
        super(null);
        setOpaque(false);
        setPreferredSize(new Dimension(WIDTH, 100));
        menuButton.setBounds(6, 16, 44, 36);
        menuButton.setBorderPainted(false);
        menuButton.setContentAreaFilled(false);
        // Non focalisable : la touche Espace reste reservee a l'arret de l'alarme.
        menuButton.setFocusable(false);
        menuButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        menuButton.addActionListener(e -> onMenu.run());
        add(menuButton);
    }

    void applyTheme(ThemePalette palette, String tooltip) {
        lines = palette.accent();
        menuButton.setToolTipText(tooltip);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int x = 7, y = 68, d = 42;
        g2.clip(new Ellipse2D.Float(x, y, d, d));
        g2.setColor(Color.BLACK);
        g2.fillRect(x, y, d, d / 3);
        g2.setColor(Color.WHITE);
        g2.fillRect(x, y + d / 3, d, d / 3);
        g2.setColor(new Color(0, 151, 54));
        g2.fillRect(x, y + 2 * d / 3, d, d / 3);
        g2.setColor(new Color(238, 42, 53));
        g2.fillPolygon(new int[] {x, x + d / 2, x}, new int[] {y, y + d / 2, y + d}, 3);
        g2.dispose();
    }
}