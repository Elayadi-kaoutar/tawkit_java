package com.mosquee.ui.admin;

import static com.mosquee.ui.admin.Forms.defaultGbc;
import static com.mosquee.ui.admin.Forms.addRow;

import com.mosquee.model.AuditLog;
import com.mosquee.service.AuditService;
import com.mosquee.service.AuthService;
import com.mosquee.service.ConfigExportService;
import com.mosquee.service.I18nService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.File;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/** Onglet securite, sauvegarde et journal d'audit. */
public final class SecurityTab extends JPanel {

    private final I18nService i18n;
    private final String actor;
    private final AuthService authService;
    private final ConfigExportService exportService;
    private final AuditService auditService;
    private final Runnable onImported;
    private final Runnable onChanged;
    private DefaultTableModel auditTableModel;

    public SecurityTab(I18nService i18n, String actor, AuthService authService, ConfigExportService exportService, AuditService auditService, Runnable onImported, Runnable onChanged) {
        super(new BorderLayout(10, 10));
        this.i18n = i18n;
        this.actor = actor;
        this.authService = authService;
        this.exportService = exportService;
        this.auditService = auditService;
        this.onImported = onImported;
        this.onChanged = onChanged;
        build();
    }

    private void build() {
        JPanel panel = this;
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        JButton changePassBtn = new JButton(i18n.t("admin.sec.change_password"));
        JButton exportBtn = new JButton(i18n.t("admin.sec.export"));
        JButton importBtn = new JButton(i18n.t("admin.sec.import"));
        JButton refreshAuditBtn = new JButton(i18n.t("admin.sec.refresh"));

        changePassBtn.addActionListener(e -> onChangePassword());
        exportBtn.addActionListener(e -> onExportConfig());
        importBtn.addActionListener(e -> onImportConfig());
        refreshAuditBtn.addActionListener(e -> refresh());

        topActions.add(changePassBtn);
        topActions.add(exportBtn);
        topActions.add(importBtn);
        topActions.add(refreshAuditBtn);

        auditTableModel = new DefaultTableModel(
                new Object[] { i18n.t("admin.col.date"), i18n.t("admin.col.actor"), i18n.t("admin.col.action"), i18n.t("admin.col.type"), i18n.t("admin.col.target"), i18n.t("admin.col.before"), i18n.t("admin.col.after") }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable auditTable = new JTable(auditTableModel);
        refresh();

        panel.add(topActions, BorderLayout.NORTH);
        panel.add(new JScrollPane(auditTable), BorderLayout.CENTER);
    }
    private void onChangePassword() {
        JPasswordField currentField = new JPasswordField(16);
        JPasswordField newField = new JPasswordField(16);
        JPasswordField confirmField = new JPasswordField(16);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = defaultGbc();
        addRow(form, g, 0, i18n.t("admin.sec.current"), currentField);
        addRow(form, g, 1, i18n.t("admin.sec.new"), newField);
        addRow(form, g, 2, i18n.t("admin.sec.confirm"), confirmField);

        int res = JOptionPane.showConfirmDialog(this, form, i18n.t("admin.sec.change_title"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            char[] cur = currentField.getPassword();
            char[] next = newField.getPassword();
            char[] conf = confirmField.getPassword();
            try {
                if (!Arrays.equals(next, conf)) {
                    JOptionPane.showMessageDialog(this, i18n.t("admin.sec.mismatch"),
                            i18n.t("admin.error"), JOptionPane.WARNING_MESSAGE);
                    return;
                }
                authService.changePassword(cur, next);
                refresh();
                JOptionPane.showMessageDialog(this, i18n.t("admin.sec.changed"));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), i18n.t("admin.error"), JOptionPane.ERROR_MESSAGE);
            } finally {
                Arrays.fill(cur, '\0');
                Arrays.fill(next, '\0');
                Arrays.fill(conf, '\0');
            }
        }
    }
    private void onExportConfig() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("mosquee-config-v1.json"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                exportService.exportToFile(chooser.getSelectedFile().toPath(), actor);
                refresh();
                JOptionPane.showMessageDialog(this, i18n.t("admin.sec.exported"));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, i18n.t("admin.sec.export_error") + ex.getMessage(),
                        i18n.t("admin.error"), JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    private void onImportConfig() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(i18n.t("admin.sec.json"), "json"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                exportService.importFromFile(chooser.getSelectedFile().toPath(), actor);
                onImported.run();
                refresh();
                onChanged.run();
                JOptionPane.showMessageDialog(this,
                        i18n.t("admin.sec.imported"));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, i18n.t("admin.sec.import_error") + ex.getMessage(),
                        i18n.t("admin.error"), JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    public void refresh() {
        if (auditTableModel == null) {
            return;
        }
        auditTableModel.setRowCount(0);
        for (AuditLog log : auditService.findRecent(100)) {
            auditTableModel.addRow(new Object[] {
                    log.createdAt(),
                    log.actor(),
                    log.action(),
                    log.entityType(),
                    log.entityId(),
                    log.oldValue(),
                    log.newValue()
            });
        }
    }
}
