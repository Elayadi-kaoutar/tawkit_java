package com.mosquee.ui.display;

import com.mosquee.service.I18nService;
import com.mosquee.ui.ThemePalette;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public final class DimmingOverlay extends JPanel {
        private final JLabel messageLabel = new JLabel("", SwingConstants.CENTER);
        private final JLabel timerMsg = new JLabel("", SwingConstants.CENTER);

        public DimmingOverlay() {
        setOpaque(false);
        setVisible(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        messageLabel.setForeground(new Color(235, 200, 110));
        messageLabel.setAlignmentX(CENTER_ALIGNMENT);

        timerMsg.setForeground(new Color(200, 210, 205));
        timerMsg.setAlignmentX(CENTER_ALIGNMENT);

        add(Box.createVerticalGlue());
        add(messageLabel);
        add(Box.createVerticalStrut(18));
        add(timerMsg);
        add(Box.createVerticalGlue());
        }

        public void setInfo(String message, String remaining, I18nService i18n, int fontScale) {
        messageLabel.setText(message);
        messageLabel.setFont(ThemePalette.uiFont(i18n, Font.BOLD, 34, fontScale, message));
        timerMsg.setText(remaining);
        timerMsg.setFont(ThemePalette.uiFont(i18n, Font.BOLD, 48, fontScale, remaining));
        repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setColor(new Color(4, 8, 7, 222));
            g2.fillRect(0, 0, getWidth(), getHeight());
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
        }
    }
