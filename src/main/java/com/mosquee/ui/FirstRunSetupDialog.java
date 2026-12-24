package com.mosquee.ui;

import com.mosquee.service.AuthService;
import com.mosquee.service.I18nService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

/**
 * Boite de dialogue affichee au premier lancement pour creer le compte administrateur unique.
 */
public class FirstRunSetupDialog extends JDialog {

    private final AuthService authService;
    private final I18nService i18n;
    private final JTextField usernameField = new JTextField("admin", 18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JPasswordField confirmField = new JPasswordField(18);
    private boolean completed = false;

    public FirstRunSetupDialog(JFrame owner, AuthService authService, I18nService i18n) {
        super(owner, i18n.t("setup.title"), true);
        this.authService = authService;
        this.i18n = i18n;
        buildUi();
    }

    public boolean isCompleted() {
        return completed;
    }

    private void buildUi() {
        setLayout(new BorderLayout(10, 10));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 10, 18));
        form.setComponentOrientation(i18n.getComponentOrientation());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.LINE_START;

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        form.add(new JLabel("<html><b>" + i18n.t("setup.welcome") + "</b></html>"), gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        form.add(new JLabel(i18n.t("login.username") + " :"), gbc);
        gbc.gridx = 1;
        form.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel(i18n.t("login.password") + " :"), gbc);
        gbc.gridx = 1;
        form.add(passwordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        form.add(new JLabel(i18n.t("setup.confirm") + " :"), gbc);
        gbc.gridx = 1;
        form.add(confirmField, gbc);

        JPanel buttons = new JPanel();
        JButton saveBtn = new JButton(i18n.t("setup.submit"));
        saveBtn.addActionListener(e -> onSave());
        buttons.add(saveBtn);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        applyComponentOrientation(i18n.getComponentOrientation());
        getRootPane().setDefaultButton(saveBtn);
        pack();
        setResizable(false);
        setLocationRelativeTo(getOwner());
    }

    private void onSave() {
        char[] pass = passwordField.getPassword();
        char[] confirm = confirmField.getPassword();
        try {
            if (!Arrays.equals(pass, confirm)) {
                JOptionPane.showMessageDialog(this, i18n.t("setup.mismatch"),
                        i18n.t("admin.error"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            authService.setupInitialAdmin(usernameField.getText(), pass);
            completed = true;
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), i18n.t("admin.error"), JOptionPane.ERROR_MESSAGE);
        } finally {
            Arrays.fill(pass, '\0');
            Arrays.fill(confirm, '\0');
        }
    }
}
