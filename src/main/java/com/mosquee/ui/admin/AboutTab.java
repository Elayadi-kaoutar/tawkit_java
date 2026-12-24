package com.mosquee.ui.admin;

import com.mosquee.service.I18nService;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTextArea;

/** Onglet a propos. */
public final class AboutTab extends JPanel {


    public AboutTab(I18nService i18n) {
        super(new BorderLayout());
        build(i18n);
    }

    private void build(I18nService i18n) {
        JPanel panel = this;
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JTextArea info = new JTextArea(i18n.t("admin.about.text"));
        info.setEditable(false);
        info.setOpaque(false);
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
        panel.add(info, BorderLayout.CENTER);
    }
}
