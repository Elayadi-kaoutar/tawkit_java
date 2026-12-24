package com.mosquee.ui.admin;

import static com.mosquee.ui.admin.Forms.defaultGbc;
import static com.mosquee.ui.admin.Forms.addRow;

import com.mosquee.model.ContentCategory;
import com.mosquee.model.ContentItem;
import com.mosquee.service.ContentService;
import com.mosquee.service.I18nService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/** Onglet des adhkar et versets. */
public final class ContentTab extends JPanel {

    private final I18nService i18n;
    private final String actor;
    private final ContentService contentService;
    private final Runnable onAudit;
    private final Runnable onChanged;
    private DefaultTableModel contentTableModel;
    private List<ContentItem> loadedContents;

    public ContentTab(I18nService i18n, String actor, ContentService contentService, Runnable onAudit, Runnable onChanged) {
        super(new BorderLayout(8, 8));
        this.i18n = i18n;
        this.actor = actor;
        this.contentService = contentService;
        this.onAudit = onAudit;
        this.onChanged = onChanged;
        build();
    }

    private void build() {
        JPanel panel = this;
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        contentTableModel = new DefaultTableModel(
                new Object[] { "ID", i18n.t("admin.col.category"), i18n.t("admin.col.arabic"), i18n.t("admin.col.french"), i18n.t("admin.col.source"), i18n.t("admin.col.active") }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(contentTableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        refresh();

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addBtn = new JButton(i18n.t("btn.add"));
        JButton editBtn = new JButton(i18n.t("btn.edit"));
        JButton deleteBtn = new JButton(i18n.t("btn.delete"));
        JButton importTanzilBtn = new JButton(i18n.t("admin.content.import_tanzil"));

        addBtn.addActionListener(e -> openContentEditor(null));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                openContentEditor(loadedContents.get(row));
            }
        });
        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                ContentItem item = loadedContents.get(row);
                contentService.deleteContent(item.id(), actor);
                refresh();
                onAudit.run();
                onChanged.run();
            }
        });
        importTanzilBtn.addActionListener(e -> onImportTanzil());

        toolbar.add(addBtn);
        toolbar.add(editBtn);
        toolbar.add(deleteBtn);
        toolbar.add(importTanzilBtn);

        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
    }
    private void openContentEditor(ContentItem existing) {
        JComboBox<ContentCategory> catBox = new JComboBox<>(ContentCategory.values());
        JTextArea arArea = new JTextArea(3, 30);
        JTextArea frArea = new JTextArea(3, 30);
        JTextField sourceField = new JTextField(25);
        JCheckBox activeBox = new JCheckBox(i18n.t("admin.col.active"), true);
        JSpinner orderSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 10000, 1));

        if (existing != null) {
            catBox.setSelectedItem(existing.category());
            arArea.setText(existing.arabicText());
            frArea.setText(existing.translationFr() != null ? existing.translationFr() : "");
            sourceField.setText(existing.sourceRef());
            activeBox.setSelected(existing.active());
            orderSpinner.setValue(existing.displayOrder());
        }

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = defaultGbc();
        int r = 0;
        addRow(form, g, r++, i18n.t("admin.content.category"), catBox);
        addRow(form, g, r++, i18n.t("admin.content.arabic"), new JScrollPane(arArea));
        addRow(form, g, r++, i18n.t("admin.content.french"), new JScrollPane(frArea));
        addRow(form, g, r++, i18n.t("admin.content.source"), sourceField);
        addRow(form, g, r++, i18n.t("admin.content.order"), orderSpinner);
        addRow(form, g, r, i18n.t("admin.status"), activeBox);

        int res = JOptionPane.showConfirmDialog(this, form,
                existing == null ? i18n.t("admin.content.add") : i18n.t("admin.content.edit"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                ContentItem item = new ContentItem(
                        existing != null ? existing.id() : 0L,
                        (ContentCategory) catBox.getSelectedItem(),
                        arArea.getText().trim(),
                        frArea.getText().trim(),
                        sourceField.getText().trim(),
                        activeBox.isSelected(),
                        (Integer) orderSpinner.getValue(),
                        existing != null ? existing.createdAt() : null);
                if (existing == null) {
                    contentService.addContent(item, actor);
                } else {
                    contentService.updateContent(item, actor);
                }
                refresh();
                onAudit.run();
                onChanged.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), i18n.t("admin.validation"), JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    private void onImportTanzil() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(i18n.t("admin.tanzil.choose"));
        chooser.setFileFilter(new FileNameExtensionFilter(i18n.t("admin.tanzil.filter"), "txt"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        String maxStr = JOptionPane.showInputDialog(this,
                i18n.t("admin.tanzil.max"), "20");
        if (maxStr == null) {
            return;
        }
        try (InputStream in = new FileInputStream(file)) {
            int max = Integer.parseInt(maxStr.trim());
            int count = contentService.importQuranFromTanzil(in, "Tanzil", max, actor);
            refresh();
            onAudit.run();
            onChanged.run();
            JOptionPane.showMessageDialog(this, i18n.t("admin.tanzil.done", count, file.getName()));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, i18n.t("admin.tanzil.error") + ex.getMessage(),
                    i18n.t("admin.error"), JOptionPane.ERROR_MESSAGE);
        }
    }
    public void refresh() {
        contentTableModel.setRowCount(0);
        loadedContents = contentService.findAllContent();
        for (ContentItem item : loadedContents) {
            contentTableModel.addRow(new Object[] {
                    item.id(),
                    item.category().getDisplayName(),
                    item.arabicText(),
                    item.translationFr(),
                    item.sourceRef(),
                    item.active() ? i18n.t("admin.yes") : i18n.t("admin.no")
            });
        }
    }
}
