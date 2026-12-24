package com.mosquee.ui.admin;

import java.awt.GridBagConstraints;
import java.awt.Insets;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Mise en page commune des formulaires. */
final class Forms {

    private Forms() {
    }

    static GridBagConstraints defaultGbc() {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        return g;
    }

    static void addRow(JPanel panel, GridBagConstraints g, int row, String label, java.awt.Component comp) {
        g.gridx = 0;
        g.gridy = row;
        g.gridwidth = 1;
        g.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(label), g);
        g.gridx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        panel.add(comp, g);
    }
}
