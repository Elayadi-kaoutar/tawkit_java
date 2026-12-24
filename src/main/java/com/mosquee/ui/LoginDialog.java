package com.mosquee.ui;

import com.mosquee.service.AuthService;
import com.mosquee.service.I18nService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

/**
 * Fenetre de connexion de l'administrateur unique (ouverte via Ctrl+Alt+A).
 */
public class LoginDialog extends JDialog {

    private final AuthService authService;
    private final I18nService i18n;
    private final JTextField usernameField = new JTextField("admin", 18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel statusLabel = new JLabel(" ");
    private boolean authenticated = false;

    public LoginDialog(JFrame owner, AuthService authService, I18nService i18n) {
        super(owner, i18n.t("login.title"), true);
        this.authService = authService;
        this.i18n = i18n;
        authService.getAdmin().ifPresent(a -> usernameField.setText(a.username()));
        buildUi();
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    private void buildUi() {
        setLayout(new BorderLayout(8, 8));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        form.setComponentOrientation(i18n.getComponentOrientation());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.LINE_START;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel(i18n.t("login.username") + " :"), gbc);
        gbc.gridx = 1;
        form.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(new JLabel(i18n.t("login.password") + " :"), gbc);
        gbc.gridx = 1;
        form.add(passwordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        statusLabel.setForeground(new Color(180, 40, 40));
        form.add(statusLabel, gbc);

        JPanel buttons = new JPanel();
        buttons.setComponentOrientation(i18n.getComponentOrientation());
        JButton loginBtn = new JButton(i18n.t("login.submit"));
        JButton cancelBtn = new JButton(i18n.t("login.cancel"));
        loginBtn.addActionListener(e -> onLogin());
        cancelBtn.addActionListener(e -> dispose());
        buttons.add(loginBtn);
        buttons.add(cancelBtn);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        applyComponentOrientation(i18n.getComponentOrientation());
        getRootPane().setDefaultButton(loginBtn);
        pack();
        setResizable(false);
        setLocationRelativeTo(getOwner());
    }

    private void onLogin() {
        char[] pass = passwordField.getPassword();
        try {
            AuthService.AuthResult result = authService.authenticate(usernameField.getText(), pass);
            if (result.success()) {
                authenticated = true;
                dispose();
            } else {
                statusLabel.setText(result.message());
                passwordField.setText("");
                pack();
            }
        } finally {
            Arrays.fill(pass, '\0');
        }
    }
}
