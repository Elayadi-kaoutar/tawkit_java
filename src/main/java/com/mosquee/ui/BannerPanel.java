package com.mosquee.ui;

import com.mosquee.service.ContentService;
import com.mosquee.service.I18nService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.SwingConstants;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BasicStroke;
import java.awt.ComponentOrientation;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Bandeau inferieur affichant les versets, invocations, adhkar et annonces prioritaires.
 * Les textes longs s'adaptent automatiquement et respectent la langue/orientation active.
 */
public class BannerPanel extends JPanel {

    private final JLabel badgeLabel;
    private final JTextPane arabicPane;
    private final JTextPane translatedPane;
    private final JLabel sourceLabel;

    private ThemePalette palette;
    private boolean isAnnouncement;

    public BannerPanel(ThemePalette initialPalette) {
        this.palette = initialPalette;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(12, 28, 12, 28));

        badgeLabel = new JLabel("", SwingConstants.CENTER);
        badgeLabel.setAlignmentX(CENTER_ALIGNMENT);
        badgeLabel.setFont(ThemePalette.latinFont(Font.BOLD, 14));

        arabicPane = createCenteredTextPane(ThemePalette.arabicFont(Font.BOLD, 24), true);
        translatedPane = createCenteredTextPane(ThemePalette.latinFont(Font.PLAIN, 18), false);

        sourceLabel = new JLabel("", SwingConstants.CENTER);
        sourceLabel.setAlignmentX(CENTER_ALIGNMENT);
        sourceLabel.setFont(ThemePalette.latinFont(Font.ITALIC, 13));

        add(badgeLabel);
        add(Box.createVerticalStrut(4));
        add(arabicPane);
        add(Box.createVerticalStrut(4));
        add(translatedPane);
        add(Box.createVerticalStrut(4));
        add(sourceLabel);

        applyTheme(initialPalette);
    }

    public void display(ContentService.BannerDisplay item, I18nService i18n, int fontScale) {
        this.isAnnouncement = item.announcement();
        String badgeText = item.badge() == null ? "" : item.badge();
        badgeLabel.setText(badgeText);
        badgeLabel.setFont(ThemePalette.uiFont(i18n, Font.BOLD, 14, fontScale, badgeText));

        String ar = item.arabicText() == null ? "" : item.arabicText().trim();
        arabicPane.setVisible(!ar.isEmpty());
        if (!ar.isEmpty()) {
            int arSize = ar.length() > 180 ? 18 : (ar.length() > 100 ? 21 : 25);
            arabicPane.setFont(ThemePalette.arabicFont(Font.BOLD, scaled(arSize, fontScale)));
            arabicPane.setText(ar);
        } else {
            arabicPane.setText("");
        }

        String tr = item.frenchText() == null ? "" : item.frenchText().trim();
        translatedPane.setVisible(!tr.isEmpty());
        if (!tr.isEmpty()) {
            int trSize = tr.length() > 220 ? 15 : (tr.length() > 130 ? 17 : 19);
            translatedPane.setComponentOrientation(i18n != null
                    ? i18n.getComponentOrientation()
                    : ComponentOrientation.LEFT_TO_RIGHT);
            translatedPane.setFont(ThemePalette.uiFont(i18n, Font.PLAIN, trSize, fontScale, tr));
            translatedPane.setText(tr);
        } else {
            translatedPane.setText("");
        }

        String src = item.sourceOrDates() == null ? "" : item.sourceOrDates();
        String formattedSrc = i18n != null ? i18n.formatDigits(src) : src;
        sourceLabel.setText(formattedSrc);
        sourceLabel.setFont(ThemePalette.uiFont(i18n, Font.ITALIC, 13, fontScale, formattedSrc));

        applyColors();
        revalidate();
        repaint();
    }

    public void applyTheme(ThemePalette palette) {
        this.palette = palette;
        applyColors();
        repaint();
    }

    private int scaled(int base, int fontScale) {
        return Math.max(10, Math.round(base * (fontScale / 100.0f)));
    }

    private void applyColors() {
        badgeLabel.setForeground(isAnnouncement ? palette.announcementAccent() : palette.accent());
        arabicPane.setForeground(palette.textPrimary());
        translatedPane.setForeground(palette.textPrimary());
        sourceLabel.setForeground(palette.textSecondary());
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(palette.bannerBackground());
            g2.fillRoundRect(6, 2, w - 12, h - 4, 20, 20);

            g2.setColor(isAnnouncement ? palette.announcementAccent() : palette.cardBorder());
            g2.setStroke(new BasicStroke(isAnnouncement ? 2.5f : 1.2f));
            g2.drawRoundRect(6, 2, w - 13, h - 5, 20, 20);
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    private JTextPane createCenteredTextPane(Font font, boolean rtl) {
        JTextPane pane = new JTextPane();
        pane.setEditable(false);
        pane.setFocusable(false);
        pane.setOpaque(false);
        pane.setFont(font);
        if (rtl) {
            pane.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        }
        StyledDocument doc = pane.getStyledDocument();
        SimpleAttributeSet center = new SimpleAttributeSet();
        StyleConstants.setAlignment(center, StyleConstants.ALIGN_CENTER);
        doc.setParagraphAttributes(0, doc.getLength(), center, false);
        return pane;
    }
}
